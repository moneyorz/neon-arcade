package com.moneyorz.neonarcade.games

import com.moneyorz.neonarcade.data.AgeGroup
import com.moneyorz.neonarcade.data.MemoryBenchmark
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

    @Test
    fun strictBenchmarksEvaluatePassFailAndPercentileAccurately() {
        // 20-29 strict digit span pass is 7; 6 should fail
        val failNum = MemoryBenchmark.evaluateNumberDigits(AgeGroup.AGE_20_29, 6)
        assertFalse(failNum.passed)

        val avgNum = MemoryBenchmark.evaluateNumberDigits(AgeGroup.AGE_20_29, 8)
        assertTrue(avgNum.passed)
        assertTrue(avgNum.percentile in 35..55)

        val eliteNum = MemoryBenchmark.evaluateNumberDigits(AgeGroup.AGE_20_29, 11)
        assertTrue(eliteNum.passed)
        assertTrue(eliteNum.percentile >= 95)
        assertTrue(eliteNum.topPercent <= 5)

        // Strict Grid Pattern: 20-29 Lv.6 fails (pass is Lv.7), Lv.8 passes near average
        assertFalse(MemoryBenchmark.evaluatePatternLevels(AgeGroup.AGE_20_29, 6).passed)
        val avgPattern = MemoryBenchmark.evaluatePatternLevels(AgeGroup.AGE_20_29, 8)
        assertTrue(avgPattern.passed)
        assertTrue(avgPattern.percentile in 45..60)

        // Flip card 4x4 (8 pairs): 30-39 pass is <= 16 moves
        val fastFlip = MemoryBenchmark.evaluateFlipMatch(AgeGroup.AGE_30_39, pairs = 8, moves = 11, seconds = 24)
        val slowFlip = MemoryBenchmark.evaluateFlipMatch(AgeGroup.AGE_30_39, pairs = 8, moves = 18, seconds = 50)
        assertTrue(fastFlip.passed)
        assertFalse(slowFlip.passed)
        assertTrue(fastFlip.percentile > slowFlip.percentile)
    }
}
