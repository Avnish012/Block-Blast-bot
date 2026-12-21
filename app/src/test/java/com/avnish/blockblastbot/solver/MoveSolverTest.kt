package com.avnish.blockblastbot.solver

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class MoveSolverTest {
    @Test
    fun placesSingleCellOnEmptyBoard() {
        val result = MoveSolver().solve(
            Board(),
            listOf(Piece(listOf(Cell(0, 0))))
        )

        assertEquals(1, result.piecesPlaced)
        assertEquals(63, result.finalBoard.emptyCellCount())
    }

    @Test
    fun rejectsPlacementOutsideBoard() {
        val board = Board()
        val piece = Piece(listOf(Cell(0, 0), Cell(0, 1)))

        assertEquals(false, board.canPlace(piece, 7, 7))
    }

    @Test
    fun clearsCompletedRow() {
        val occupied = (0 until 7).map { Cell(0, it) }.toSet()
        val result = Board(occupied = occupied).placeAndClear(
            Piece(listOf(Cell(0, 0))), 0, 7
        )

        assertNotNull(result)
        assertEquals(64, result!!.emptyCellCount())
    }
}
