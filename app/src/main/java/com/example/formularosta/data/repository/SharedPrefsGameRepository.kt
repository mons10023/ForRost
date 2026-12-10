package com.example.formularosta.data.repository

import com.example.formularosta.data.local.GamePreferences
import com.example.formularosta.domain.board.HexBoard
import com.example.formularosta.domain.economy.multipliersPerSecond
import com.example.formularosta.domain.economy.passiveIncomePerSecond
import com.example.formularosta.domain.model.GameState
import com.example.formularosta.domain.model.OfflineProductionResult
import com.example.formularosta.domain.repository.GameRepository
import com.example.formularosta.domain.repository.SettingsRepository
import java.math.BigDecimal

/** Единая точка загрузки, сохранения и сброса игрового прогресса.
 * Реализация поверх SharedPreferences. */
class SharedPrefsGameRepository(
    private val gamePreferences: GamePreferences,
    private val settingsRepository: SettingsRepository
) : GameRepository {

    private val prefs = gamePreferences.preferences

    override fun load(): GameState {
        return GameState(
            energy = gamePreferences.readDecimal(GamePreferences.KEY_ENERGY),
            powerLevel = prefs.getInt(GamePreferences.KEY_POWER_LEVEL, 0).coerceAtLeast(0),
            autoLevel = prefs.getInt(GamePreferences.KEY_AUTO_LEVEL, 0).coerceAtLeast(0),
            bestFormula = prefs.getString(GamePreferences.KEY_BEST_FORMULA, "—") ?: "—",
            bestReward = prefs.getLong(GamePreferences.KEY_BEST_REWARD, 0L).coerceAtLeast(0L),
            formulaCount = prefs.getLong(GamePreferences.KEY_FORMULA_COUNT, 0L).coerceAtLeast(0L),
            totalEnergyEarned = gamePreferences.readDecimal(GamePreferences.KEY_TOTAL_ENERGY),
            maxUnlockedDigit = prefs.getInt(GamePreferences.KEY_MAX_DIGIT, 1).coerceIn(1, 9),
            maxNumberDigits = prefs.getInt(GamePreferences.KEY_MAX_NUMBER_DIGITS, 2).coerceIn(1, 9),
            multiplicationUnlocked = prefs.getBoolean(GamePreferences.KEY_MULTIPLICATION, false),
            // Эти направления временно отключены до отдельного обновления контента.
            divisionUnlocked = false,
            parenthesesUnlocked = prefs.getBoolean(GamePreferences.KEY_PARENTHESES, false),
            generatorBoostLevel = prefs.getInt(GamePreferences.KEY_GENERATOR_BOOST, 0).coerceAtLeast(0),
            operationBonusLevel = prefs.getInt(GamePreferences.KEY_OPERATION_BONUS, 0).coerceAtLeast(0),
            negativeResultsDisabled = prefs.getBoolean(GamePreferences.KEY_NEGATIVE_DISABLED, false),
            multipliers = gamePreferences.readDecimal(GamePreferences.KEY_MULTIPLIERS),
            multiplicationPrestiges = prefs.getLong(GamePreferences.KEY_MULTIPLICATION_PRESTIGES, 0L).coerceAtLeast(0L),
            multiplicationLabUnlocked = prefs.getBoolean(
                GamePreferences.KEY_MULTIPLICATION_LAB,
                prefs.getBoolean(GamePreferences.KEY_MULTIPLICATION, false)
            ),
            divisionLabUnlocked = false,
            keepProgressAfterPrestige = prefs.getBoolean(GamePreferences.KEY_KEEP_PROGRESS, false),
            divisionAutomationUnlocked = false,
            highestRunEnergy = gamePreferences.readDecimal(GamePreferences.KEY_HIGHEST_RUN_ENERGY),
            bestPrestigeEnergy = gamePreferences.readDecimal(GamePreferences.KEY_BEST_PRESTIGE_ENERGY),
            energyCoreLevel = prefs.getInt(GamePreferences.KEY_ENERGY_CORE_LEVEL, 0).coerceIn(0, 10),
            formulaResonanceLevel = prefs.getInt(GamePreferences.KEY_FORMULA_RESONANCE_LEVEL, 0).coerceIn(0, 10),
            generatorEfficiencyLevel = prefs.getInt(GamePreferences.KEY_GENERATOR_EFFICIENCY_LEVEL, 0).coerceIn(0, 10),
            cellSynergyLevel = prefs.getInt(GamePreferences.KEY_CELL_SYNERGY_LEVEL, 0).coerceIn(0, 5),
            formulaFocusLevel = prefs.getInt(GamePreferences.KEY_FORMULA_FOCUS_LEVEL, 0).coerceIn(0, 10),
            generatorReserveLevel = prefs.getInt(GamePreferences.KEY_GENERATOR_RESERVE_LEVEL, 0).coerceIn(0, 10),
            growthDiscountLevel = prefs.getInt(GamePreferences.KEY_GROWTH_DISCOUNT_LEVEL, 0).coerceIn(0, 5),
            prestigeYieldLevel = prefs.getInt(GamePreferences.KEY_PRESTIGE_YIELD_LEVEL, 0).coerceIn(0, 20),
            multiplierPowerLevel = prefs.getInt(GamePreferences.KEY_MULTIPLIER_POWER_LEVEL, 0).coerceIn(0, 20),
            multiplierResonanceLevel = prefs.getInt(GamePreferences.KEY_MULTIPLIER_RESONANCE_LEVEL, 0).coerceIn(0, 10),
            automationEfficiencyLevel = prefs.getInt(GamePreferences.KEY_AUTOMATION_EFFICIENCY_LEVEL, 0).coerceIn(0, 20),
            additionUnlocked = prefs.getBoolean(GamePreferences.KEY_ADDITION_UNLOCKED, false),
            powersUnlocked = false,
            rootsUnlocked = false,
            fieldRadius = prefs.getInt(GamePreferences.KEY_FIELD_RADIUS, HexBoard.MIN_RADIUS)
                .coerceIn(HexBoard.MIN_RADIUS, HexBoard.MAX_RADIUS),
            hexCells = HexBoard.decode(prefs.getString(GamePreferences.KEY_HEX_CELLS, null)).ifEmpty {
                HexBoard.createNew(
                    prefs.getInt(GamePreferences.KEY_FIELD_RADIUS, HexBoard.MIN_RADIUS),
                    prefs.getInt(GamePreferences.KEY_MAX_DIGIT, 1)
                )
            },
            tasksCompleted = prefs.getInt(GamePreferences.KEY_TASKS_COMPLETED, 0).coerceAtLeast(0),
            researchTokens = gamePreferences.readDecimal(GamePreferences.KEY_RESEARCH_TOKENS),
            taskTokenUpgradeLevel = prefs.getInt(GamePreferences.KEY_TASK_TOKEN_LEVEL, 0).coerceIn(0, 5),
            trialTokenUpgradeLevel = prefs.getInt(GamePreferences.KEY_TRIAL_TOKEN_LEVEL, 0).coerceIn(0, 5),
            trialTimeUpgradeLevel = prefs.getInt(GamePreferences.KEY_TRIAL_TIME_LEVEL, 0).coerceIn(0, 3),
            tokenEfficiencyUpgradeLevel = prefs.getInt(GamePreferences.KEY_TOKEN_EFFICIENCY_LEVEL, 0).coerceIn(0, 5),
            completedMultiplicationTrialsMask = prefs.getInt(GamePreferences.KEY_MULTIPLICATION_TRIAL_MASK, 0) and 0x3F,
            unlockedAchievementIds = gamePreferences.readAchievements().toSet()
        ).also { it.ensureHexBoard() }
    }

    override fun save(game: GameState) {
        prefs.edit()
            .putString(GamePreferences.KEY_ENERGY, game.energy.toString())
            .putInt(GamePreferences.KEY_POWER_LEVEL, game.powerLevel)
            .putInt(GamePreferences.KEY_AUTO_LEVEL, game.autoLevel)
            .putString(GamePreferences.KEY_BEST_FORMULA, game.bestFormula)
            .putLong(GamePreferences.KEY_BEST_REWARD, game.bestReward)
            .putLong(GamePreferences.KEY_FORMULA_COUNT, game.formulaCount)
            .putString(GamePreferences.KEY_TOTAL_ENERGY, game.totalEnergyEarned.toString())
            .putInt(GamePreferences.KEY_MAX_DIGIT, game.maxUnlockedDigit)
            .putInt(GamePreferences.KEY_MAX_NUMBER_DIGITS, game.maxNumberDigits)
            .putBoolean(GamePreferences.KEY_MULTIPLICATION, game.multiplicationUnlocked)
            .putBoolean(GamePreferences.KEY_DIVISION, game.divisionUnlocked)
            .putBoolean(GamePreferences.KEY_PARENTHESES, game.parenthesesUnlocked)
            .putInt(GamePreferences.KEY_GENERATOR_BOOST, game.generatorBoostLevel)
            .putInt(GamePreferences.KEY_OPERATION_BONUS, game.operationBonusLevel)
            .putBoolean(GamePreferences.KEY_NEGATIVE_DISABLED, game.negativeResultsDisabled)
            .putString(GamePreferences.KEY_MULTIPLIERS, game.multipliers.toString())
            .putLong(GamePreferences.KEY_MULTIPLICATION_PRESTIGES, game.multiplicationPrestiges)
            .putBoolean(GamePreferences.KEY_MULTIPLICATION_LAB, game.multiplicationLabUnlocked)
            .putBoolean(GamePreferences.KEY_DIVISION_LAB, game.divisionLabUnlocked)
            .putBoolean(GamePreferences.KEY_KEEP_PROGRESS, game.keepProgressAfterPrestige)
            .putBoolean(GamePreferences.KEY_DIVISION_AUTOMATION, game.divisionAutomationUnlocked)
            .putString(GamePreferences.KEY_HIGHEST_RUN_ENERGY, game.highestRunEnergy.toString())
            .putString(GamePreferences.KEY_BEST_PRESTIGE_ENERGY, game.bestPrestigeEnergy.toString())
            .putInt(GamePreferences.KEY_ENERGY_CORE_LEVEL, game.energyCoreLevel)
            .putInt(GamePreferences.KEY_FORMULA_RESONANCE_LEVEL, game.formulaResonanceLevel)
            .putInt(GamePreferences.KEY_GENERATOR_EFFICIENCY_LEVEL, game.generatorEfficiencyLevel)
            .putInt(GamePreferences.KEY_CELL_SYNERGY_LEVEL, game.cellSynergyLevel)
            .putInt(GamePreferences.KEY_FORMULA_FOCUS_LEVEL, game.formulaFocusLevel)
            .putInt(GamePreferences.KEY_GENERATOR_RESERVE_LEVEL, game.generatorReserveLevel)
            .putInt(GamePreferences.KEY_GROWTH_DISCOUNT_LEVEL, game.growthDiscountLevel)
            .putInt(GamePreferences.KEY_PRESTIGE_YIELD_LEVEL, game.prestigeYieldLevel)
            .putInt(GamePreferences.KEY_MULTIPLIER_POWER_LEVEL, game.multiplierPowerLevel)
            .putInt(GamePreferences.KEY_MULTIPLIER_RESONANCE_LEVEL, game.multiplierResonanceLevel)
            .putInt(GamePreferences.KEY_AUTOMATION_EFFICIENCY_LEVEL, game.automationEfficiencyLevel)
            .putBoolean(GamePreferences.KEY_ADDITION_UNLOCKED, game.additionUnlocked)
            .putBoolean(GamePreferences.KEY_POWERS_UNLOCKED, game.powersUnlocked)
            .putBoolean(GamePreferences.KEY_ROOTS_UNLOCKED, game.rootsUnlocked)
            .putInt(GamePreferences.KEY_FIELD_RADIUS, game.fieldRadius)
            .putString(GamePreferences.KEY_HEX_CELLS, HexBoard.encode(game.hexCells))
            .putInt(GamePreferences.KEY_TASKS_COMPLETED, game.tasksCompleted)
            .putString(GamePreferences.KEY_RESEARCH_TOKENS, game.researchTokens.toString())
            .putInt(GamePreferences.KEY_TASK_TOKEN_LEVEL, game.taskTokenUpgradeLevel)
            .putInt(GamePreferences.KEY_TRIAL_TOKEN_LEVEL, game.trialTokenUpgradeLevel)
            .putInt(GamePreferences.KEY_TRIAL_TIME_LEVEL, game.trialTimeUpgradeLevel)
            .putInt(GamePreferences.KEY_TOKEN_EFFICIENCY_LEVEL, game.tokenEfficiencyUpgradeLevel)
            .putInt(GamePreferences.KEY_MULTIPLICATION_TRIAL_MASK, game.completedMultiplicationTrialsMask)
            .putLong(GamePreferences.KEY_LAST_SAVE, System.currentTimeMillis())
            .apply()
    }

    override fun reset() {
        gamePreferences.clear()
        settingsRepository.setGameMode("free")
        settingsRepository.clearActiveMultiplicationTrial()
        // Полное обнуление сохранения должно повторно показать вводное обучение.
        settingsRepository.setTutorialSeen(false)
    }

    /**
     * Начисляет пассивное производство за всё время с последнего сохранения.
     * Ограничения в 8 часов нет: расчёт выполняется через BigDecimal, поэтому
     * длительный офлайн-период не переполняет Long.
     *
     * Вызывать сразу после load() при возврате на игровой экран.
     */
    @Synchronized
    override fun applyOfflineProgress(game: GameState): OfflineProductionResult {
        val now = System.currentTimeMillis()
        val previousSave = gamePreferences.readLastSave()

        if (previousSave <= 0L || now <= previousSave) {
            save(game)
            return OfflineProductionResult()
        }

        val elapsedSeconds = ((now - previousSave) / 1_000L).coerceAtLeast(0L)
        if (elapsedSeconds == 0L) {
            save(game)
            return OfflineProductionResult()
        }

        val seconds = BigDecimal.valueOf(elapsedSeconds)
        val passiveRate = if (settingsRepository.activeMultiplicationTrialId() == 1) {
            0L
        } else {
            game.passiveIncomePerSecond
        }
        val energyGain = BigDecimal.valueOf(passiveRate).multiply(seconds)
        val multiplierGain = game.multipliersPerSecond.multiply(seconds)

        if (energyGain > BigDecimal.ZERO) game.addEnergy(energyGain)
        if (multiplierGain > BigDecimal.ZERO) game.addMultipliers(multiplierGain)

        // Фиксируем новый временной ориентир, даже если генераторы пока не открыты.
        // Иначе покупка генератора позже могла бы начислить доход за период,
        // когда производство ещё не работало.
        save(game)

        return OfflineProductionResult(
            elapsedSeconds = elapsedSeconds,
            energyGained = energyGain,
            multipliersGained = multiplierGain
        )
    }
}
