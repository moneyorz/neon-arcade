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
    fun ageBenchmarksEvaluatePassFailAndPercentileAccurately() {
        // 20-29 digit span pass is 6
        val failNum = MemoryBenchmark.evaluateNumberDigits(AgeGroup.AGE_20_29, 5)
        assertFalse(failNum.passed)

        val passNum = MemoryBenchmark.evaluateNumberDigits(AgeGroup.AGE_20_29, 7)
        assertTrue(passNum.passed)
        assertTrue(passNum.percentile in 45..60)

        val eliteNum = MemoryBenchmark.evaluateNumberDigits(AgeGroup.AGE_20_29, 10)
        assertTrue(eliteNum.passed)
        assertTrue(eliteNum.percentile >= 95)
        assertTrue(eliteNum.topPercent <= 5)

        // Same 5 digits is PASS for 60+ age group (higher percentile than 20-29)
        val seniorPass = MemoryBenchmark.evaluateNumberDigits(AgeGroup.OVER_60, 5)
        assertTrue(seniorPass.passed)
        assertTrue(seniorPass.percentile > failNum.percentile)

        // Flip card fewer moves yields higher percentile
        val fastFlip = MemoryBenchmark.evaluateFlipMatch(AgeGroup.AGE_30_39, pairs = 8, moves = 12, seconds = 28)
        val slowFlip = MemoryBenchmark.evaluateFlipMatch(AgeGroup.AGE_30_39, pairs = 8, moves = 26, seconds = 75)
        assertTrue(fastFlip.passed)
        assertFalse(slowFlip.passed)
        assertTrue(fastFlip.percentile > slowFlip.percentile)
    }
}
