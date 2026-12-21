package com.avnish.blockblastbot.vision

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.RectF
import com.avnish.blockblastbot.solver.Board
import com.avnish.blockblastbot.solver.Cell
import com.avnish.blockblastbot.solver.Piece
import kotlin.math.roundToInt

/**
 * Pixel-based first-pass recognizer for a calibrated Block Blast screen.
 *
 * All rectangles are normalized (0..1) screen coordinates. The board rectangle
 * must tightly enclose the outer grid. Each piece rectangle must tightly enclose
 * one tray slot. Calibration is deliberately explicit: guessing screen positions
 * can cause incorrect moves on different phones or game layouts.
 */
class BoardVisionAnalyzer(
    private val boardRegion: RectF,
    private val pieceRegions: List<RectF>,
    private val boardSize: Int = 8,
    private val pieceGridSize: Int = 5,
    private val pieceCellScale: Float = 0.47f,
    private val saturationThreshold: Float = 0.20f,
    private val brightnessThreshold: Float = 0.34f
) {
    init {
        require(boardSize > 0)
        require(pieceGridSize > 0)
        require(pieceCellScale in 0.30f..0.80f)
        require(pieceRegions.size == 3) { "Exactly three piece tray regions are required." }
        require(valid(boardRegion) && pieceRegions.all(::valid)) {
            "Calibration rectangles must be normalized and non-empty."
        }
    }

    fun analyze(bitmap: Bitmap): DetectedGameState {
        val boardRect = pixels(boardRegion, bitmap.width, bitmap.height)
        val cellWidth = boardRect.width().toFloat() / boardSize
        val cellHeight = boardRect.height().toFloat() / boardSize
        val occupied = buildSet {
            for (row in 0 until boardSize) for (col in 0 until boardSize) {
                val x = (boardRect.left + (col + 0.5f) * cellWidth).roundToInt()
                val y = (boardRect.top + (row + 0.5f) * cellHeight).roundToInt()
                if (isBrightTile(bitmap, x, y, cellWidth, cellHeight)) add(Cell(row, col))
            }
        }

        val pieces = pieceRegions.map { region ->
            val rect = pixels(region, bitmap.width, bitmap.height)
            // Tray blocks are smaller than board cells in the real game.
            val pitchX = cellWidth * pieceCellScale
            val pitchY = cellHeight * pieceCellScale
            val gridWidth = (rect.width() / pitchX).roundToInt().coerceIn(1, pieceGridSize)
            val gridHeight = (rect.height() / pitchY).roundToInt().coerceIn(1, pieceGridSize)
            val originX = rect.exactCenterX() - (gridWidth * pitchX / 2f)
            val originY = rect.exactCenterY() - (gridHeight * pitchY / 2f)
            val cells = buildList {
                for (row in 0 until gridHeight) for (col in 0 until gridWidth) {
                    val x = (originX + (col + 0.5f) * pitchX).roundToInt()
                    val y = (originY + (row + 0.5f) * pitchY).roundToInt()
                    if (isBrightTile(bitmap, x, y, pitchX, pitchY)) add(Cell(row, col))
                }
            }
            if (cells.isEmpty()) null else normalize(cells)
        }

        return DetectedGameState(
            board = Board(boardSize, boardSize, occupied),
            pieces = pieces,
            screenWidth = bitmap.width,
            screenHeight = bitmap.height
        )
    }

    private fun isBrightTile(bitmap: Bitmap, centerX: Int, centerY: Int, cellW: Float, cellH: Float): Boolean {
        val x = centerX.coerceIn(0, bitmap.width - 1)
        val y = centerY.coerceIn(0, bitmap.height - 1)
        val color = bitmap.getPixel(x, y)
        val hsv = FloatArray(3)
        Color.colorToHSV(color, hsv)
        if (hsv[1] >= saturationThreshold && hsv[2] >= brightnessThreshold) return true

        // Some game themes use pale/white blocks with low saturation.
        val marginX = (cellW * 0.22f).roundToInt().coerceAtLeast(1)
        val marginY = (cellH * 0.22f).roundToInt().coerceAtLeast(1)
        var brightSamples = 0
        var samples = 0
        for (dy in -marginY..marginY step marginY.coerceAtLeast(1)) {
            for (dx in -marginX..marginX step marginX.coerceAtLeast(1)) {
                val sx = (x + dx).coerceIn(0, bitmap.width - 1)
                val sy = (y + dy).coerceIn(0, bitmap.height - 1)
                val sample = FloatArray(3)
                Color.colorToHSV(bitmap.getPixel(sx, sy), sample)
                if (sample[2] >= 0.72f && (sample[1] <= 0.18f || sample[1] >= saturationThreshold)) brightSamples++
                samples++
            }
        }
        return samples > 0 && brightSamples >= (samples * 0.6f).roundToInt()
    }

    private fun normalize(cells: List<Cell>): Piece {
        require(cells.isNotEmpty()) { "No piece blocks detected in a calibrated tray slot." }
        val minRow = cells.minOf { it.row }
        val minCol = cells.minOf { it.col }
        return Piece(cells.map { Cell(it.row - minRow, it.col - minCol) })
    }

    private fun pixels(rect: RectF, width: Int, height: Int) = android.graphics.Rect(
        (rect.left * width).roundToInt().coerceIn(0, width - 1),
        (rect.top * height).roundToInt().coerceIn(0, height - 1),
        (rect.right * width).roundToInt().coerceIn(1, width),
        (rect.bottom * height).roundToInt().coerceIn(1, height)
    )

    private fun valid(rect: RectF) =
        rect.left >= 0f && rect.top >= 0f && rect.right <= 1f && rect.bottom <= 1f &&
            rect.width() > 0f && rect.height() > 0f

    companion object {
        /** Example only; must be calibrated for the actual game layout and device. */
        fun exampleCalibration() = BoardVisionAnalyzer(
            boardRegion = RectF(0.05f, 0.22f, 0.95f, 0.70f),
            pieceRegions = listOf(
                RectF(0.02f, 0.76f, 0.32f, 0.96f),
                RectF(0.35f, 0.76f, 0.65f, 0.96f),
                RectF(0.68f, 0.76f, 0.98f, 0.96f)
            )
        )
    }
}

data class DetectedGameState(
    val board: Board,
    val pieces: List<Piece?>,
    val screenWidth: Int,
    val screenHeight: Int
)
