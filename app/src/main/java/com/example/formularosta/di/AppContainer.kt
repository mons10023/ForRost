package com.example.formularosta.di

import android.content.Context
import com.example.formularosta.core.format.NumberFormatSettings
import com.example.formularosta.data.local.AppSettingsPreferences
import com.example.formularosta.data.local.GamePreferences
import com.example.formularosta.data.repository.SharedPrefsAchievementsRepository
import com.example.formularosta.data.repository.SharedPrefsGameRepository
import com.example.formularosta.data.repository.SharedPrefsSettingsRepository
import com.example.formularosta.domain.repository.AchievementsRepository
import com.example.formularosta.domain.repository.GameRepository
import com.example.formularosta.domain.repository.SettingsRepository

/** Ручной контейнер зависимостей. Создаётся один раз в Application. */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    private val gamePreferences = GamePreferences(appContext)
    private val appSettingsPreferences = AppSettingsPreferences(appContext)

    val settingsRepository: SettingsRepository =
        SharedPrefsSettingsRepository(appSettingsPreferences)

    val achievementsRepository: AchievementsRepository =
        SharedPrefsAchievementsRepository(gamePreferences)

    val gameRepository: GameRepository =
        SharedPrefsGameRepository(gamePreferences, settingsRepository)

    /** Текущий режим записи чисел (настройка хранится отдельно от прогресса). */
    fun numberFormatMode() = NumberFormatSettings.get(appContext)
}
