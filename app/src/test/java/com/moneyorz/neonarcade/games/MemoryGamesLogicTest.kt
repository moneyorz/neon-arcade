package com.moneyorz.neonarcade.games

import com.moneyorz.neonarcade.games.number.NumberMemoryLogic
import com.moneyorz.neonarcade.games.pattern.PatternMemoryLogic
import org.junit.Assert.*
import org.junit.Test

class MemoryGamesLogicTest {
    @Test
    fun numberGeneratorProducesExactDigitsWithoutLeadingZero() {
        for (len in 3..10) {
            val num = NumberMemoryLogic.generateNumber(len)
            assertEquals(len, num.length)
            assertTrue(num.all { it.isDigit() })
            assertNotEquals('0', num.first())
        }
    }

    @Test
    fun patternLevelScalesGridAndTargetsSafely() {
        val lv1 = PatternMemoryLogic.configForLevel(1)
        assertEquals(3, lv1.gridSize)
        assertEquals(3, lv1.tileCount)

        val lv4 = PatternMemoryLogic.configForLevel(4)
        assertEquals(4, lv4.gridSize)

        val lv12 = PatternMemoryLogic.configForLevel(12)
        assertEquals(6, lv12.gridSize)
        val targets = PatternMemoryLogic.generateTargets(lv12.gridSize, lv12.tileCount)
        assertEquals(lv12.tileCount, targets.size)
        assertTrue(targets.all { it in 0 until (lv12.gridSize * lv12.gridSize) })
    }
}
