package com.moneyorz.neonarcade.games.game2048

import org.junit.Assert.*
import org.junit.Test

class Game2048LogicTest {
    @Test
    fun initialGridHasTwoTiles() {
        val grid = Game2048Logic.createInitialGrid()
        val nonZero = grid.flatten().count { it > 0 }
        assertEquals(2, nonZero)
        assertTrue(Game2048Logic.hasMovesAvailable(grid))
    }

    @Test
    fun mergeLeftCombinesMatchingPairsOnce() {
        val board = listOf(
            listOf(2, 2, 2, 2),
            listOf(0, 0, 0, 0),
            listOf(0, 0, 0, 0),
            listOf(0, 0, 0, 0)
        )
        val outcome = Game2048Logic.move(board, MoveDir.LEFT)
        assertTrue(outcome.moved)
        assertEquals(8, outcome.gainedScore)
        assertEquals(4, outcome.grid[0][0])
        assertEquals(4, outcome.grid[0][1])
    }

    @Test
    fun fullGridWithNoAdjacentMatchesHasNoMoves() {
        val board = listOf(
            listOf(2, 4, 2, 4),
            listOf(4, 2, 4, 2),
            listOf(2, 4, 2, 4),
            listOf(4, 2, 4, 2)
        )
        assertFalse(Game2048Logic.hasMovesAvailable(board))
    }
}
