package com.example.formularosta

import android.content.Context

enum class NumberFormatMode(
    val title: String,
    val key: String
) {
    STANDARD("Стандартная", "standard"),
    SCIENTIFIC("Научная", "scientific"),
    ENGINEERING("Инженерная", "engineering")
}

object NumberFormatSettings {

    private const val PREFS_NAME = "formula_growth_app_settings"
    private const val LEGACY_PREFS_NAME = "formularosta_settings"
    private const val KEY_NUMBER_FORMAT = "number_display_format"

    fun get(context: Context): NumberFormatMode {
        val preferences = context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

        var savedKey = preferences.getString(KEY_NUMBER_FORMAT, null)

        // Переносим настройку из предыдущей версии, если она там уже была выбрана.
        if (savedKey == null) {
            savedKey = context.getSharedPreferences(
                LEGACY_PREFS_NAME,
                Context.MODE_PRIVATE
            ).getString(KEY_NUMBER_FORMAT, null)

            if (savedKey != null) {
                preferences.edit()
                    .putString(KEY_NUMBER_FORMAT, savedKey)
                    .apply()
            }
        }

        return NumberFormatMode.values().firstOrNull {
            it.key == savedKey
        } ?: NumberFormatMode.STANDARD
    }

    fun set(
        context: Context,
        mode: NumberFormatMode
    ) {
        context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        ).edit()
            .putString(KEY_NUMBER_FORMAT, mode.key)
            .apply()
    }
}
