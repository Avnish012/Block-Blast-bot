package com.avnish.blockblastbot.solver

data class Move(val pieceIndex: Int, val row: Int, val col: Int, val linesCleared: Int, val resultingEmptyCells: Int)

data class SolveResult(val moves: List<Move>, val finalBoard: Board, val piecesPlaced: Int)

/**
 * Searches all legal placements for the currently visible pieces.
 * The score prioritizes clearing lines, then preserving open space and flexibility.
 */
class MoveSolver {
    fun solve(board: Board, pieces: List<Piece>): SolveResult {
        var bestMoves = emptyList<Move>()
        var bestBoard = board
        var bestScore = Long.MIN_VALUE

        fun search(current: Board, remaining: List<Int>, path: List<Move>) {
            if (remaining.isEmpty()) {
                val score = evaluate(current, path)
                if (score > bestScore) {
                    bestScore = score
                    bestMoves = path
                    bestBoard = current
                }
                return
            }

            var hadLegalMove = false
            for (pieceIndex in remaining) {
                val piece = pieces[pieceIndex]
                for (row in 0..(current.rows - piece.height)) {
                    for (col in 0..(current.cols - piece.width)) {
                        if (!current.canPlace(piece, row, col)) continue
                        hadLegalMove = true
                        val next = current.placeAndClear(piece, row, col) ?: continue
                        val cleared = current.occupied.size + piece.cells.size - next.occupied.size
                        val move = Move(pieceIndex, row, col, cleared, next.emptyCellCount())
                        search(next, remaining - pieceIndex, path + move)
                    }
                }
            }

            if (!hadLegalMove) {
                val score = evaluate(current, path) - 1_000_000L
                if (score > bestScore) {
                    bestScore = score
                    bestMoves = path
                    bestBoard = current
                }
            }
        }

        search(board, pieces.indices.toList(), emptyList())
        return SolveResult(bestMoves, bestBoard, bestMoves.size)
    }

    private fun evaluate(board: Board, moves: List<Move>): Long {
        val cleared = moves.sumOf { it.linesCleared }
        val empties = board.emptyCellCount()
        val roughness = (0 until board.cols).sumOf { col ->
            val heights = (0 until board.rows).filter { row -> Cell(row, col) in board.occupied }
            if (heights.isEmpty()) 0 else heights.max() - heights.min()
        }
        return cleared * 100_000L + empties * 100L - roughness * 10L + moves.size * 1_000L
    }
}
