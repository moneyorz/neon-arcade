package com.moneyorz.neonarcade.data

import android.content.Context
import android.content.SharedPreferences

class ArcadeStorage(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("neon_arcade_prefs", Context.MODE_PRIVATE)

    var soundEnabled: Boolean
        get() = prefs.getBoolean(KEY_SOUND, true)
        set(value) = prefs.edit().putBoolean(KEY_SOUND, value).apply()

    var hapticsEnabled: Boolean
        get() = prefs.getBoolean(KEY_HAPTICS, true)
        set(value) = prefs.edit().putBoolean(KEY_HAPTICS, value).apply()

    var ageGroup: AgeGroup
        get() = AgeGroup.fromKey(prefs.getString(KEY_AGE_GROUP, null))
        set(value) = prefs.edit().putString(KEY_AGE_GROUP, value.key).apply()

    var hasChosenAge: Boolean
        get() = prefs.getBoolean(KEY_AGE_CHOSEN, false)
        set(value) = prefs.edit().putBoolean(KEY_AGE_CHOSEN, value).apply()

    // 1. Flip Card Memory Match (per difficulty key: easy / normal / hard)
    fun getBestMemoryMoves(diffKey: String): Int = prefs.getInt("memory_moves_$diffKey", 0)
    fun getBestMemoryTime(diffKey: String): Int = prefs.getInt("memory_time_$diffKey", 0)
    fun getBestMemoryScore(): Int = prefs.getInt(KEY_MEMORY_SCORE, 0)
    fun getBestMemoryEvalPairs(): Int = prefs.getInt(KEY_MEMORY_BEST_PAIRS, 8)
    fun getBestMemoryEvalMoves(): Int = prefs.getInt(KEY_MEMORY_BEST_EVAL_MOVES, 0)
    fun getBestMemoryEvalSeconds(): Int = prefs.getInt(KEY_MEMORY_BEST_EVAL_SEC, 0)

    fun saveMemoryRecord(
        diffKey: String,
        pairs: Int,
        moves: Int,
        seconds: Int,
        score: Int
    ): Boolean {
        val prevMoves = getBestMemoryMoves(diffKey)
        val prevTime = getBestMemoryTime(diffKey)
        val prevScore = getBestMemoryScore()
        val isNewBest = prevMoves == 0 || moves < prevMoves || (moves == prevMoves && seconds < prevTime)

        val editor = prefs.edit()
        if (prevMoves == 0 || moves < prevMoves) {
            editor.putInt("memory_moves_$diffKey", moves)
        }
        if (prevTime == 0 || seconds < prevTime) {
            editor.putInt("memory_time_$diffKey", seconds)
        }
        if (score >= prevScore) {
            editor.putInt(KEY_MEMORY_SCORE, score)
            editor.putInt(KEY_MEMORY_BEST_PAIRS, pairs)
            editor.putInt(KEY_MEMORY_BEST_EVAL_MOVES, moves)
            editor.putInt(KEY_MEMORY_BEST_EVAL_SEC, seconds)
        }
        editor.apply()
        return isNewBest
    }

    // 2. Simon Says Sequence Memory
    fun getBestSimonRound(): Int = prefs.getInt(KEY_SIMON_BEST_ROUND, 0)

    fun saveSimonRound(round: Int): Boolean {
        val isNewBest = round > getBestSimonRound()
        if (isNewBest) {
            prefs.edit().putInt(KEY_SIMON_BEST_ROUND, round).apply()
        }
        return isNewBest
    }

    // 3. Number Flash Memory
    fun getBestNumberDigits(): Int = prefs.getInt(KEY_NUMBER_BEST_DIGITS, 0)

    fun saveNumberDigits(digits: Int): Boolean {
        val isNewBest = digits > getBestNumberDigits()
        if (isNewBest) {
            prefs.edit().putInt(KEY_NUMBER_BEST_DIGITS, digits).apply()
        }
        return isNewBest
    }

    // 4. Grid Pattern Spatial Memory
    fun getBestPatternLevel(): Int = prefs.getInt(KEY_PATTERN_BEST_LEVEL, 0)

    fun savePatternLevel(level: Int): Boolean {
        val isNewBest = level > getBestPatternLevel()
        if (isNewBest) {
            prefs.edit().putInt(KEY_PATTERN_BEST_LEVEL, level).apply()
        }
        return isNewBest
    }

    companion object {
        private const val KEY_SOUND = "sound_enabled"
        private const val KEY_HAPTICS = "haptics_enabled"
        private const val KEY_AGE_GROUP = "user_age_group"
        private const val KEY_AGE_CHOSEN = "user_age_chosen"
        private const val KEY_MEMORY_SCORE = "best_memory_score"
        private const val KEY_MEMORY_BEST_PAIRS = "best_memory_eval_pairs"
        private const val KEY_MEMORY_BEST_EVAL_MOVES = "best_memory_eval_moves"
        private const val KEY_MEMORY_BEST_EVAL_SEC = "best_memory_eval_sec"
        private const val KEY_SIMON_BEST_ROUND = "best_simon_round"
        private const val KEY_NUMBER_BEST_DIGITS = "best_number_digits"
        private const val KEY_PATTERN_BEST_LEVEL = "best_pattern_level"
    }
}
