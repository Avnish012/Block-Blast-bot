package com.avnish.blockblastbot.automation

import android.content.Context
import android.graphics.Bitmap
import android.graphics.RectF
import com.avnish.blockblastbot.solver.MoveSolver
import com.avnish.blockblastbot.vision.BoardVisionAnalyzer
import com.avnish.blockblastbot.vision.DetectedGameState

/**
 * Executes at most one move for each stable, newly observed board state.
 * It is deliberately disabled until the user saves a screen-specific calibration.
 */
class GameAutomationEngine(context: Context) {
    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val solver = MoveSolver()

    @Volatile private var running = false
    @Volatile private var gestureInFlight = false
    private var previousFingerprint: Int? = null
    private var stableFingerprint: Int? = null
    private var stableFrames = 0

    fun start(): Boolean {
        if (!preferences.getBoolean(KEY_CALIBRATED, false)) return false
        running = true
        previousFingerprint = null
        stableFingerprint = null
        stableFrames = 0
        return true
    }

    fun pause() { running = false }
    fun isRunning() = running

    fun processFrame(bitmap: Bitmap) {
        if (!running || gestureInFlight) return
        val calibration = CalibrationConfig.fromPreferences(preferences) ?: return
        val analyzer = try {
            BoardVisionAnalyzer(calibration.board, calibration.pieces)
        } catch (_: IllegalArgumentException) {
            running = false
            return
        }
        val state = try {
            analyzer.analyze(bitmap)
        } catch (_: Exception) {
            return
        }
        val fingerprint = fingerprint(state)
        if (fingerprint == stableFingerprint) stableFrames++ else {
            stableFingerprint = fingerprint
            stableFrames = 1
        }
        if (stableFrames < REQUIRED_STABLE_FRAMES || fingerprint == previousFingerprint) return

        val available = state.pieces.mapIndexedNotNull { originalIndex, piece ->
            piece?.let { originalIndex to it }
        }
        if (available.isEmpty()) return
        val result = solver.solve(state.board, available.map { it.second })
        val move = result.moves.firstOrNull() ?: run {
            running = false
            broadcastStatus("Aucun placement légal détecté. Partie terminée ou reconnaissance à vérifier.")
            return
        }
        val originalPieceIndex = available[move.pieceIndex].first
        val source = calibration.pieces[originalPieceIndex]
        val board = calibration.board
        val cellW = board.width() * bitmap.width / state.board.cols
        val cellH = board.height() * bitmap.height / state.board.rows
        // Tray blocks are initially estimated at 47% of board-cell pitch.
        val pieceCellW = cellW * 0.47f
        val pieceCellH = cellH * 0.47f
        val selectedPiece = available[move.pieceIndex].second
        // Anchor on an occupied block so hollow shapes do not start from an empty cell.
        val anchor = selectedPiece.cells.first()
        val sourceLeft = source.centerX() * bitmap.width - selectedPiece.width * pieceCellW / 2f
        val sourceTop = source.centerY() * bitmap.height - selectedPiece.height * pieceCellH / 2f
        val startX = sourceLeft + (anchor.col + 0.5f) * pieceCellW
        val startY = sourceTop + (anchor.row + 0.5f) * pieceCellH
        val endX = (board.left * bitmap.width) + (move.col + anchor.col + 0.5f) * cellW
        val endY = (board.top * bitmap.height) + (move.row + anchor.row + 0.5f) * cellH

        val service = GameAccessibilityService.instance
        if (service == null) {
            running = false
            broadcastStatus("Active d'abord le service de gestes Android.")
            return
        }
        gestureInFlight = true
        service.drag(startX, startY, endX, endY, 420L) { success ->
            gestureInFlight = false
            if (success) {
                previousFingerprint = fingerprint
                broadcastStatus("Coup envoyé. Analyse du plateau après le déplacement…")
            } else {
                broadcastStatus("Geste refusé par Android. Vérifie l'autorisation d'accessibilité.")
                running = false
            }
        }
    }

    private fun fingerprint(state: DetectedGameState): Int {
        var result = state.board.occupied.hashCode()
        state.pieces.forEach { result = 31 * result + (it?.cells?.hashCode() ?: -1) }
        return result
    }

    private fun broadcastStatus(message: String) {
        appContext.sendBroadcast(android.content.Intent(ACTION_STATUS).setPackage(appContext.packageName).putExtra(EXTRA_STATUS, message))
    }

    companion object {
        const val ACTION_STATUS = "com.avnish.blockblastbot.AUTOMATION_STATUS"
        const val EXTRA_STATUS = "automation_status"
        private const val PREFS = "block_blast_automation"
        private const val KEY_CALIBRATED = "calibrated"
        private const val REQUIRED_STABLE_FRAMES = 3
    }
}

/** Normalized screen rectangles: board first, then the three tray-piece slots. */
data class CalibrationConfig(val board: RectF, val pieces: List<RectF>) {
    fun encode(): String = (listOf(board) + pieces).flatMap {
        listOf(it.left, it.top, it.right, it.bottom)
    }.joinToString(",")

    companion object {
        fun parse(value: String): CalibrationConfig? {
            val tokens = value.split(",")
            if (tokens.size != 16) return null
            val numbers = tokens.map { it.trim().toFloatOrNull() ?: return null }
            if (numbers.any { !it.isFinite() }) return null
            val rects = numbers.chunked(4).map { RectF(it[0], it[1], it[2], it[3]) }
            if (rects.any {
                    it.left < 0f || it.top < 0f || it.right > 1f || it.bottom > 1f ||
                        it.width() <= 0f || it.height() <= 0f
                }) return null
            return CalibrationConfig(rects.first(), rects.drop(1))
        }

        fun fromPreferences(preferences: android.content.SharedPreferences): CalibrationConfig? =
            parse(preferences.getString(KEY_RECTANGLES, "") ?: "")

        const val KEY_RECTANGLES = "normalized_rectangles"
        const val PREFS = "block_blast_automation"
    }
}
