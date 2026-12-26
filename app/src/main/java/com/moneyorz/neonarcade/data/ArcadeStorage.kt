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

    // 2048
    fun getBest2048Score(): Int = prefs.getInt(KEY_2048_BEST, 0)
    fun getBest2048Tile(): Int = prefs.getInt(KEY_2048_TILE, 0)

    fun save2048Record(score: Int, maxTile: Int): Boolean {
        val isNewBest = score > getBest2048Score()
        val editor = prefs.edit()
        if (isNewBest) editor.putInt(KEY_2048_BEST, score)
        if (maxTile > getBest2048Tile()) editor.putInt(KEY_2048_TILE, maxTile)
        editor.apply()
        return isNewBest
    }

    // Snake
    fun getBestSnakeScore(): Int = prefs.getInt(KEY_SNAKE_BEST, 0)

    fun saveSnakeScore(score: Int): Boolean {
        val isNewBest = score > getBestSnakeScore()
        if (isNewBest) {
            prefs.edit().putInt(KEY_SNAKE_BEST, score).apply()
        }
        return isNewBest
    }

    // Tetris
    fun getBestTetrisScore(): Int = prefs.getInt(KEY_TETRIS_BEST, 0)
    fun getBestTetrisLines(): Int = prefs.getInt(KEY_TETRIS_LINES, 0)

    fun saveTetrisRecord(score: Int, lines: Int): Boolean {
        val isNewBest = score > getBestTetrisScore()
        val editor = prefs.edit()
        if (isNewBest) editor.putInt(KEY_TETRIS_BEST, score)
        if (lines > getBestTetrisLines()) editor.putInt(KEY_TETRIS_LINES, lines)
        editor.apply()
        return isNewBest
    }

    // Memory Match (per difficulty key: easy / normal / hard)
    fun getBestMemoryMoves(diffKey: String): Int = prefs.getInt("memory_moves_$diffKey", 0)
    fun getBestMemoryTime(diffKey: String): Int = prefs.getInt("memory_time_$diffKey", 0)
    fun getBestMemoryScore(): Int = prefs.getInt(KEY_MEMORY_SCORE, 0)

    fun saveMemoryRecord(diffKey: String, moves: Int, seconds: Int, score: Int): Boolean {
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
        if (score > prevScore) {
            editor.putInt(KEY_MEMORY_SCORE, score)
        }
        editor.apply()
        return isNewBest
    }

    companion object {
        private const val KEY_SOUND = "sound_enabled"
        private const val KEY_HAPTICS = "haptics_enabled"
        private const val KEY_2048_BEST = "best_2048_score"
        private const val KEY_2048_TILE = "best_2048_tile"
        private const val KEY_SNAKE_BEST = "best_snake_score"
        private const val KEY_TETRIS_BEST = "best_tetris_score"
        private const val KEY_TETRIS_LINES = "best_tetris_lines"
        private const val KEY_MEMORY_SCORE = "best_memory_score"
    }
}
