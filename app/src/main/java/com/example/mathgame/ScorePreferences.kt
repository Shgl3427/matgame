package com.example.mathgame

import android.content.Context
import android.content.SharedPreferences

class ScorePreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("math_game_scores", Context.MODE_PRIVATE)

    fun saveScores(correct: Int, wrong: Int) {
        prefs.edit()
            .putInt(KEY_CORRECT, correct)
            .putInt(KEY_WRONG, wrong)
            .apply()
    }

    fun loadScores(): Pair<Int, Int> {
        val correct = prefs.getInt(KEY_CORRECT, 0)
        val wrong = prefs.getInt(KEY_WRONG, 0)
        return Pair(correct, wrong)
    }

    companion object {
        private const val KEY_CORRECT = "key_correct"
        private const val KEY_WRONG = "key_wrong"
    }
}
