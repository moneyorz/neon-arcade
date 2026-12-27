package com.moneyorz.neonarcade.data

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class AgeGroup(
    val key: String,
    val label: String,
    val shortLabel: String
) {
    UNDER_12("u12", "12 歲以下", "≤12歲"),
    AGE_13_19("13_19", "13–19 歲", "13–19歲"),
    AGE_20_29("20_29", "20–29 歲", "20–29歲"),
    AGE_30_39("30_39", "30–39 歲", "30–39歲"),
    AGE_40_49("40_49", "40–49 歲", "40–49歲"),
    AGE_50_59("50_59", "50–59 歲", "50–59歲"),
    OVER_60("60_plus", "60 歲以上", "60歲+");

    companion object {
        fun fromKey(key: String?): AgeGroup =
            entries.firstOrNull { it.key == key } ?: AGE_20_29
    }
}

data class MemoryEvaluation(
    val passed: Boolean,
    val percentile: Int,        // 1..99: percentage of same-age peers outperformed
    val topPercent: Int,        // 1..99: "前 X%"
    val grade: String,          // S+, S, A, B, C
    val title: String,          // e.g. 記憶王者 / 記憶達人 / 優秀水準 / 穩定及格 / 尚待加強
    val passTargetText: String, // e.g. "及格標準：6 位數"
    val ageGroupLabel: String
)

object MemoryBenchmark {

    // --- 1. Number Flash (Digit Span) ---
    fun numberPassDigits(age: AgeGroup): Int = when (age) {
        AgeGroup.UNDER_12 -> 4
        AgeGroup.AGE_13_19 -> 6
        AgeGroup.AGE_20_29 -> 6
        AgeGroup.AGE_30_39 -> 6
        AgeGroup.AGE_40_49 -> 5
        AgeGroup.AGE_50_59 -> 5
        AgeGroup.OVER_60 -> 4
    }

    fun evaluateNumberDigits(age: AgeGroup, maxDigitsCleared: Int): MemoryEvaluation {
        val pass = numberPassDigits(age)
        val (mean, std) = when (age) {
            AgeGroup.UNDER_12 -> 4.6 to 1.2
            AgeGroup.AGE_13_19 -> 6.6 to 1.3
            AgeGroup.AGE_20_29 -> 6.9 to 1.3
            AgeGroup.AGE_30_39 -> 6.5 to 1.3
            AgeGroup.AGE_40_49 -> 6.0 to 1.3
            AgeGroup.AGE_50_59 -> 5.5 to 1.3
            AgeGroup.OVER_60 -> 4.9 to 1.3
        }
        val pct = if (maxDigitsCleared <= 0) 5 else zToPercentile((maxDigitsCleared - mean) / std)
        return buildEval(
            passed = maxDigitsCleared >= pass,
            percentile = pct,
            passTargetText = "同齡及格線：$pass 位數",
            age = age
        )
    }

    // --- 2. Simon Says (Sequence Length) ---
    fun simonPassRounds(age: AgeGroup): Int = when (age) {
        AgeGroup.UNDER_12 -> 4
        AgeGroup.AGE_13_19 -> 6
        AgeGroup.AGE_20_29 -> 6
        AgeGroup.AGE_30_39 -> 5
        AgeGroup.AGE_40_49 -> 5
        AgeGroup.AGE_50_59 -> 4
        AgeGroup.OVER_60 -> 4
    }

    fun evaluateSimonRounds(age: AgeGroup, clearedRounds: Int): MemoryEvaluation {
        val pass = simonPassRounds(age)
        val (mean, std) = when (age) {
            AgeGroup.UNDER_12 -> 4.7 to 1.5
            AgeGroup.AGE_13_19 -> 6.7 to 1.8
            AgeGroup.AGE_20_29 -> 7.1 to 1.8
            AgeGroup.AGE_30_39 -> 6.4 to 1.7
            AgeGroup.AGE_40_49 -> 5.8 to 1.7
            AgeGroup.AGE_50_59 -> 5.2 to 1.6
            AgeGroup.OVER_60 -> 4.5 to 1.5
        }
        val pct = if (clearedRounds <= 0) 5 else zToPercentile((clearedRounds - mean) / std)
        return buildEval(
            passed = clearedRounds >= pass,
            percentile = pct,
            passTargetText = "同齡及格線：$pass 關",
            age = age
        )
    }

    // --- 3. Grid Pattern (Spatial Matrix / Corsi Block-Tapping Span) ---
    // Note: Level 1 = 3 tiles, Level 2 = 4 tiles, Level 3 = 5 tiles, Level 4 = 6 tiles, Level 5 = 7 tiles
    // Kessels et al. (2000): healthy young adult Corsi span mean ~5.8 tiles (Lv.3.8), older adults ~4.6 tiles (Lv.2.6)
    fun patternPassLevels(age: AgeGroup): Int = when (age) {
        AgeGroup.UNDER_12 -> 2   // 4 tiles
        AgeGroup.AGE_13_19 -> 3  // 5 tiles
        AgeGroup.AGE_20_29 -> 4  // 6 tiles
        AgeGroup.AGE_30_39 -> 3  // 5 tiles
        AgeGroup.AGE_40_49 -> 3  // 5 tiles
        AgeGroup.AGE_50_59 -> 3  // 5 tiles
        AgeGroup.OVER_60 -> 2    // 4 tiles
    }

    fun evaluatePatternLevels(age: AgeGroup, clearedLevels: Int): MemoryEvaluation {
        val pass = patternPassLevels(age)
        val (mean, std) = when (age) {
            AgeGroup.UNDER_12 -> 2.4 to 1.1
            AgeGroup.AGE_13_19 -> 3.7 to 1.2
            AgeGroup.AGE_20_29 -> 4.0 to 1.2
            AgeGroup.AGE_30_39 -> 3.6 to 1.2
            AgeGroup.AGE_40_49 -> 3.3 to 1.2
            AgeGroup.AGE_50_59 -> 3.0 to 1.1
            AgeGroup.OVER_60 -> 2.6 to 1.1
        }
        val pct = if (clearedLevels <= 0) 5 else zToPercentile((clearedLevels - mean) / std)
        return buildEval(
            passed = clearedLevels >= pass,
            percentile = pct,
            passTargetText = "同齡及格線：Lv.$pass（${pass + 2} 塊）",
            age = age
        )
    }

    // --- 4. Flip Card Memory Match ---
    // Fewer moves = better performance!
    fun flipPassMoves(age: AgeGroup, pairs: Int): Int {
        val multiplier = when (age) {
            AgeGroup.UNDER_12 -> 2.75
            AgeGroup.AGE_13_19 -> 2.25
            AgeGroup.AGE_20_29 -> 2.25
            AgeGroup.AGE_30_39 -> 2.38
            AgeGroup.AGE_40_49 -> 2.50
            AgeGroup.AGE_50_59 -> 2.65
            AgeGroup.OVER_60 -> 2.85
        }
        return (pairs * multiplier).roundToInt()
    }

    fun evaluateFlipMatch(age: AgeGroup, pairs: Int, moves: Int, seconds: Int): MemoryEvaluation {
        val passMoves = flipPassMoves(age, pairs)
        val meanMoves = passMoves * 0.92
        val stdMoves = (pairs * 0.42).coerceAtLeast(2.2)
        // Lower moves is higher z-score; small bonus/penalty for speed
        val expectedSec = pairs * 5.0
        val timeBonusZ = ((expectedSec - seconds) / (pairs * 4.0)).coerceIn(-0.4, 0.5)
        val z = ((meanMoves - moves) / stdMoves) + timeBonusZ
        val pct = zToPercentile(z)
        return buildEval(
            passed = moves <= passMoves,
            percentile = pct,
            passTargetText = "同齡及格線：$passMoves 步內",
            age = age
        )
    }

    // Standard normal CDF using Abramowitz & Stegun erf approximation
    private fun zToPercentile(z: Double): Int {
        val x = z / sqrt(2.0)
        val t = 1.0 / (1.0 + 0.3275911 * abs(x))
        val poly = t * (0.254829592 +
            t * (-0.284496736 +
                t * (1.421413741 +
                    t * (-1.453152027 +
                        t * 1.061405429))))
        val erfAbs = 1.0 - poly * exp(-x * x)
        val erf = if (x >= 0) erfAbs else -erfAbs
        val cdf = 0.5 * (1.0 + erf)
        return (cdf * 100.0).roundToInt().coerceIn(1, 99)
    }

    private fun buildEval(
        passed: Boolean,
        percentile: Int,
        passTargetText: String,
        age: AgeGroup
    ): MemoryEvaluation {
        val topPct = (100 - percentile).coerceIn(1, 99)
        val (grade, title) = when {
            passed && percentile >= 92 -> "S+" to "同齡記憶王者"
            passed && percentile >= 78 -> "S" to "同齡記憶達人"
            passed && percentile >= 58 -> "A" to "優秀水準"
            passed -> "B" to "穩定及格"
            else -> "C" to "尚待加強"
        }
        return MemoryEvaluation(
            passed = passed,
            percentile = percentile,
            topPercent = topPct,
            grade = grade,
            title = title,
            passTargetText = passTargetText,
            ageGroupLabel = age.label
        )
    }
}
