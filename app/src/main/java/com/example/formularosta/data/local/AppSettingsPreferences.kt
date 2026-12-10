package com.example.formularosta.data.local

import android.content.Context

/** Язык приложения и состояние испытаний хранятся отдельно от игрового прогресса. */
class AppSettingsPreferences(context: Context) {

    private val preferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun hasSeenTutorial(): Boolean = preferences.getBoolean(KEY_TUTORIAL_SEEN, false)

    fun setTutorialSeen(seen: Boolean) {
        preferences.edit().putBoolean(KEY_TUTORIAL_SEEN, seen).apply()
    }

    fun gameMode(): String = preferences.getString(KEY_GAME_MODE, "free") ?: "free"

    fun setGameMode(mode: String) {
        val safeMode = if (mode in setOf("free", "tasks", "challenges")) mode else "free"
        preferences.edit().putString(KEY_GAME_MODE, safeMode).apply()
    }

    /** Активное испытание хранится отдельно от общего прогресса, чтобы его дебаффы
     * продолжали действовать при переходе между экранами и после пересоздания Activity. */
    fun activeMultiplicationTrialId(): Int = preferences.getInt(KEY_ACTIVE_TRIAL_ID, -1)

    fun activeMultiplicationTrialSeconds(): Int =
        preferences.getInt(KEY_ACTIVE_TRIAL_SECONDS, 0).coerceAtLeast(0)

    fun activeMultiplicationTrialFormulas(): Int =
        preferences.getInt(KEY_ACTIVE_TRIAL_FORMULAS, 0).coerceAtLeast(0)

    fun saveActiveMultiplicationTrial(trialId: Int, secondsLeft: Int, completedFormulas: Int) {
        preferences.edit()
            .putInt(KEY_ACTIVE_TRIAL_ID, trialId)
            .putInt(KEY_ACTIVE_TRIAL_SECONDS, secondsLeft.coerceAtLeast(0))
            .putInt(KEY_ACTIVE_TRIAL_FORMULAS, completedFormulas.coerceAtLeast(0))
            .apply()
    }

    fun clearActiveMultiplicationTrial() {
        preferences.edit()
            .putInt(KEY_ACTIVE_TRIAL_ID, -1)
            .putInt(KEY_ACTIVE_TRIAL_SECONDS, 0)
            .putInt(KEY_ACTIVE_TRIAL_FORMULAS, 0)
            .apply()
    }

    fun language(): String = preferences.getString(KEY_LANGUAGE, "ru") ?: "ru"

    fun isEnglish(): Boolean = language() == "en"

    fun setLanguage(language: String) {
        preferences.edit().putString(KEY_LANGUAGE, if (language == "en") "en" else "ru").apply()
    }

    companion object {
        private const val PREFS_NAME = "formula_growth_app_settings"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_GAME_MODE = "game_mode"
        private const val KEY_TUTORIAL_SEEN = "tutorial_seen"
        private const val KEY_ACTIVE_TRIAL_ID = "active_multiplication_trial_id"
        private const val KEY_ACTIVE_TRIAL_SECONDS = "active_multiplication_trial_seconds"
        private const val KEY_ACTIVE_TRIAL_FORMULAS = "active_multiplication_trial_formulas"
    }
}
