package com.avnish.blockblastbot.solver

data class Cell(val row: Int, val col: Int)

data class Piece(val cells: List<Cell>) {
    init {
        require(cells.isNotEmpty()) { "A piece must contain at least one cell." }
        require(cells.all { it.row >= 0 && it.col >= 0 }) { "Piece coordinates must be non-negative." }
    }

    val height: Int get() = (cells.maxOf { it.row } + 1)
    val width: Int get() = (cells.maxOf { it.col } + 1)
}

data class Board(val rows: Int = 8, val cols: Int = 8, val occupied: Set<Cell> = emptySet()) {
    init {
        require(rows > 0 && cols > 0)
        require(occupied.all { it.row in 0 until rows && it.col in 0 until cols })
    }

    fun canPlace(piece: Piece, top: Int, left: Int): Boolean =
        piece.cells.all { offset ->
            val row = top + offset.row
            val col = left + offset.col
            row in 0 until rows && col in 0 until cols && Cell(row, col) !in occupied
        }

    fun placeAndClear(piece: Piece, top: Int, left: Int): Board? {
        if (!canPlace(piece, top, left)) return null
        val next = occupied + piece.cells.map { Cell(top + it.row, left + it.col) }
        val fullRows = (0 until rows).filter { row ->
            (0 until cols).all { col -> Cell(row, col) in next }
        }.toSet()
        val fullCols = (0 until cols).filter { col ->
            (0 until rows).all { row -> Cell(row, col) in next }
        }.toSet()
        val remaining = next.filterNot { it.row in fullRows || it.col in fullCols }.toSet()
        return copy(occupied = remaining)
    }

    fun emptyCellCount(): Int = rows * cols - occupied.size
}
