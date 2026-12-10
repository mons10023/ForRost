package com.example.formularosta.data.local

import android.content.Context
import android.content.SharedPreferences
import java.math.BigDecimal

/** Низкоуровневый доступ к файлу сохранения игры. */
class GamePreferences(context: Context) {

    val preferences: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun readDecimal(key: String, default: BigDecimal = BigDecimal.ZERO): BigDecimal {
        return try {
            when (val value = preferences.all[key]) {
                is String -> value.toBigDecimalOrNull() ?: default
                is Long -> BigDecimal.valueOf(value)
                is Int -> BigDecimal.valueOf(value.toLong())
                is Float -> BigDecimal.valueOf(value.toDouble())
                is Double -> BigDecimal.valueOf(value)
                else -> default
            }
        } catch (_: Exception) {
            default
        }
    }

    fun readLastSave(): Long = preferences.getLong(KEY_LAST_SAVE, 0L)

    fun readAchievements(): MutableSet<String> =
        preferences.getStringSet(KEY_ACHIEVEMENTS, emptySet())?.toMutableSet() ?: mutableSetOf()

    fun writeAchievements(ids: Set<String>) {
        preferences.edit().putStringSet(KEY_ACHIEVEMENTS, ids.toSet()).apply()
    }

    fun clear() {
        preferences.edit().clear().apply()
    }

    companion object {
        const val PREFS_NAME = "formula_growth_save"
        const val KEY_ENERGY = "energy"
        const val KEY_POWER_LEVEL = "power_level"
        const val KEY_AUTO_LEVEL = "auto_level"
        const val KEY_BEST_FORMULA = "best_formula"
        const val KEY_BEST_REWARD = "best_reward"
        const val KEY_FORMULA_COUNT = "formula_count"
        const val KEY_TOTAL_ENERGY = "total_energy_earned"
        const val KEY_MAX_DIGIT = "max_unlocked_digit"
        const val KEY_MAX_NUMBER_DIGITS = "max_number_digits"
        const val KEY_MULTIPLICATION = "multiplication_unlocked"
        const val KEY_DIVISION = "division_unlocked"
        const val KEY_PARENTHESES = "parentheses_unlocked"
        const val KEY_GENERATOR_BOOST = "generator_boost_level"
        const val KEY_OPERATION_BONUS = "operation_bonus_level"
        const val KEY_NEGATIVE_DISABLED = "negative_results_disabled"
        const val KEY_MULTIPLIERS = "lab_multipliers"
        const val KEY_MULTIPLICATION_PRESTIGES = "multiplication_prestiges"
        const val KEY_MULTIPLICATION_LAB = "multiplication_lab_unlocked"
        const val KEY_DIVISION_LAB = "division_lab_unlocked"
        const val KEY_KEEP_PROGRESS = "keep_progress_after_prestige"
        const val KEY_DIVISION_AUTOMATION = "division_automation_unlocked"
        const val KEY_HIGHEST_RUN_ENERGY = "highest_run_energy"
        const val KEY_BEST_PRESTIGE_ENERGY = "best_prestige_energy"
        const val KEY_ENERGY_CORE_LEVEL = "energy_core_level"
        const val KEY_FORMULA_RESONANCE_LEVEL = "formula_resonance_level"
        const val KEY_GENERATOR_EFFICIENCY_LEVEL = "generator_efficiency_level"
        const val KEY_CELL_SYNERGY_LEVEL = "first_cell_synergy_level"
        const val KEY_FORMULA_FOCUS_LEVEL = "first_formula_focus_level"
        const val KEY_GENERATOR_RESERVE_LEVEL = "first_generator_reserve_level"
        const val KEY_GROWTH_DISCOUNT_LEVEL = "first_growth_discount_level"
        const val KEY_PRESTIGE_YIELD_LEVEL = "prestige_yield_level"
        const val KEY_MULTIPLIER_POWER_LEVEL = "multiplier_power_level"
        const val KEY_MULTIPLIER_RESONANCE_LEVEL = "multiplier_resonance_level"
        const val KEY_AUTOMATION_EFFICIENCY_LEVEL = "automation_efficiency_level"
        const val KEY_ADDITION_UNLOCKED = "hex_addition_unlocked"
        const val KEY_POWERS_UNLOCKED = "hex_powers_unlocked"
        const val KEY_ROOTS_UNLOCKED = "hex_roots_unlocked"
        const val KEY_FIELD_RADIUS = "hex_field_radius"
        const val KEY_HEX_CELLS = "hex_field_cells"
        const val KEY_TASKS_COMPLETED = "hex_tasks_completed"
        const val KEY_RESEARCH_TOKENS = "research_tokens"
        const val KEY_TASK_TOKEN_LEVEL = "task_token_upgrade_level"
        const val KEY_TRIAL_TOKEN_LEVEL = "trial_token_upgrade_level"
        const val KEY_TRIAL_TIME_LEVEL = "trial_time_upgrade_level"
        const val KEY_TOKEN_EFFICIENCY_LEVEL = "token_efficiency_upgrade_level"
        const val KEY_MULTIPLICATION_TRIAL_MASK = "multiplication_trial_mask"
        const val KEY_LAST_SAVE = "last_save_time"
        const val KEY_ACHIEVEMENTS = "unlocked_achievements"
    }
}
