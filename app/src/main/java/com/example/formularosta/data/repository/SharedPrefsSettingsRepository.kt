package com.example.formularosta.data.repository

import com.example.formularosta.data.local.AppSettingsPreferences
import com.example.formularosta.domain.repository.SettingsRepository

class SharedPrefsSettingsRepository(
    private val preferences: AppSettingsPreferences
) : SettingsRepository {

    override fun hasSeenTutorial(): Boolean = preferences.hasSeenTutorial()

    override fun setTutorialSeen(seen: Boolean) = preferences.setTutorialSeen(seen)

    override fun gameMode(): String = preferences.gameMode()

    override fun setGameMode(mode: String) = preferences.setGameMode(mode)

    override fun activeMultiplicationTrialId(): Int = preferences.activeMultiplicationTrialId()

    override fun activeMultiplicationTrialSeconds(): Int = preferences.activeMultiplicationTrialSeconds()

    override fun activeMultiplicationTrialFormulas(): Int = preferences.activeMultiplicationTrialFormulas()

    override fun saveActiveMultiplicationTrial(trialId: Int, secondsLeft: Int, completedFormulas: Int) =
        preferences.saveActiveMultiplicationTrial(trialId, secondsLeft, completedFormulas)

    override fun clearActiveMultiplicationTrial() = preferences.clearActiveMultiplicationTrial()

    override fun language(): String = preferences.language()

    override fun isEnglish(): Boolean = preferences.isEnglish()

    override fun setLanguage(language: String) = preferences.setLanguage(language)
}
