package com.example.formularosta.domain.repository

/** Настройки приложения, отделённые от игрового прогресса. */
interface SettingsRepository {
    fun hasSeenTutorial(): Boolean
    fun setTutorialSeen(seen: Boolean)
    fun gameMode(): String
    fun setGameMode(mode: String)
    fun activeMultiplicationTrialId(): Int
    fun activeMultiplicationTrialSeconds(): Int
    fun activeMultiplicationTrialFormulas(): Int
    fun saveActiveMultiplicationTrial(trialId: Int, secondsLeft: Int, completedFormulas: Int)
    fun clearActiveMultiplicationTrial()
    fun language(): String
    fun isEnglish(): Boolean
    fun setLanguage(language: String)
}
