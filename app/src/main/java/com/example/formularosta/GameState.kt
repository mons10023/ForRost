package com.example.formularosta

import android.content.Context
import android.content.SharedPreferences
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.pow
import kotlin.random.Random

/** Координаты и значение одной клетки шестиугольного поля. */
data class HexCell(val q: Int, val r: Int, val value: Int)

/** Модель аксиальной шестиугольной сетки и сохранение её текущих значений. */
object HexBoardData {
    const val MIN_RADIUS = 1
    const val MAX_RADIUS = 3

    fun positions(radius: Int): List<Pair<Int, Int>> {
        val safeRadius = radius.coerceIn(MIN_RADIUS, MAX_RADIUS)
        val result = mutableListOf<Pair<Int, Int>>()
        for (q in -safeRadius..safeRadius) {
            for (r in -safeRadius..safeRadius) {
                if (maxOf(kotlin.math.abs(q), kotlin.math.abs(r), kotlin.math.abs(q + r)) <= safeRadius) {
                    result += q to r
                }
            }
        }
        return result.sortedWith(compareBy<Pair<Int, Int>> { it.second }.thenBy { it.first })
    }

    fun createNew(radius: Int, maxDigit: Int): MutableList<HexCell> {
        val safeRadius = radius.coerceIn(MIN_RADIUS, MAX_RADIUS)
        val safeMaxDigit = maxDigit.coerceIn(1, 9)
        val result = positions(safeRadius).map { (q, r) ->
            HexCell(q, r, Random.nextInt(0, safeMaxDigit + 1))
        }.toMutableList()

        // Стартовый маршрут из трёх соседних клеток: 1 -> 0 -> 1.
        // Игрок сразу может собрать 1-0=1 или 1-0-1=0.
        if (safeRadius == MIN_RADIUS && safeMaxDigit == 1) {
            result.indices.forEach { index ->
                val cell = result[index]
                when (cell.q to cell.r) {
                    (-1 to 0) -> result[index] = cell.copy(value = 1)
                    (0 to 0) -> result[index] = cell.copy(value = 0)
                    (1 to 0) -> result[index] = cell.copy(value = 1)
                }
            }
        }
        return result
    }

    fun mergeWithBoard(
        radius: Int,
        maxDigit: Int,
        existing: List<HexCell>
    ): MutableList<HexCell> {
        val oldByPosition = existing.associateBy { it.q to it.r }
        return positions(radius).map { (q, r) ->
            oldByPosition[q to r]?.let { old ->
                old.copy(value = old.value.coerceIn(0, maxDigit.coerceIn(1, 9)))
            } ?: HexCell(q, r, Random.nextInt(0, maxDigit.coerceIn(1, 9) + 1))
        }.toMutableList()
    }

    fun areAdjacent(first: HexCell, second: HexCell): Boolean {
        val dq = first.q - second.q
        val dr = first.r - second.r
        return maxOf(kotlin.math.abs(dq), kotlin.math.abs(dr), kotlin.math.abs(dq + dr)) == 1
    }

    fun encode(cells: List<HexCell>): String = cells.joinToString(";") {
        "${it.q},${it.r},${it.value}"
    }

    fun decode(encoded: String?): MutableList<HexCell> {
        if (encoded.isNullOrBlank()) return mutableListOf()
        return encoded.split(';').mapNotNull { item ->
            val parts = item.split(',')
            if (parts.size != 3) return@mapNotNull null
            val q = parts[0].toIntOrNull() ?: return@mapNotNull null
            val r = parts[1].toIntOrNull() ?: return@mapNotNull null
            val value = parts[2].toIntOrNull() ?: return@mapNotNull null
            if (value !in 0..9) return@mapNotNull null
            HexCell(q, r, value)
        }.toMutableList()
    }
}

/** Состояние игры. Энергия и лабораторные ресурсы хранятся как BigDecimal,
 * чтобы поддерживать научную запись и значения выше Long.MAX_VALUE. */
data class GameState(
    var energy: BigDecimal = BigDecimal.ZERO,
    var powerLevel: Int = 0,
    var autoLevel: Int = 0,
    var bestFormula: String = "—",
    var bestReward: Long = 0L,
    var formulaCount: Long = 0L,
    var totalEnergyEarned: BigDecimal = BigDecimal.ZERO,
    var maxUnlockedDigit: Int = 1,
    var maxNumberDigits: Int = 2,
    var multiplicationUnlocked: Boolean = false,
    var divisionUnlocked: Boolean = false,
    var parenthesesUnlocked: Boolean = false,
    var generatorBoostLevel: Int = 0,
    var operationBonusLevel: Int = 0,
    var negativeResultsDisabled: Boolean = false,
    var multipliers: BigDecimal = BigDecimal.ZERO,
    var multiplicationPrestiges: Long = 0L,
    var multiplicationLabUnlocked: Boolean = false,
    var divisionLabUnlocked: Boolean = false,
    var keepProgressAfterPrestige: Boolean = false,
    var divisionAutomationUnlocked: Boolean = false,
    var highestRunEnergy: BigDecimal = BigDecimal.ZERO,
    var bestPrestigeEnergy: BigDecimal = BigDecimal.ZERO,
    // Дополнительные улучшения первого этапа.
    var energyCoreLevel: Int = 0,
    var formulaResonanceLevel: Int = 0,
    var generatorEfficiencyLevel: Int = 0,
    // Четыре дополнительных улучшения первого этапа (всего 15 узлов развития).
    var cellSynergyLevel: Int = 0,
    var formulaFocusLevel: Int = 0,
    var generatorReserveLevel: Int = 0,
    var growthDiscountLevel: Int = 0,
    // Постоянные исследования лабораторий.
    var prestigeYieldLevel: Int = 0,
    var multiplierPowerLevel: Int = 0,
    var multiplierResonanceLevel: Int = 0,
    var automationEfficiencyLevel: Int = 0,
    // Операции конструктора открываются покупкой узлов в соответствующих ветвях дерева.
    var additionUnlocked: Boolean = false,
    var powersUnlocked: Boolean = false,
    var rootsUnlocked: Boolean = false,
    // Поле радиуса 1 содержит 7 клеток; радиус 2 — 19; радиус 3 — 37.
    var fieldRadius: Int = HexBoardData.MIN_RADIUS,
    var hexCells: MutableList<HexCell> = HexBoardData.createNew(HexBoardData.MIN_RADIUS, 1),
    var tasksCompleted: Int = 0,
    // Отдельная валюта заданий и испытаний — не заменяет и не добавляет энергию.
    var researchTokens: BigDecimal = BigDecimal.ZERO,
    var taskTokenUpgradeLevel: Int = 0,
    var trialTokenUpgradeLevel: Int = 0,
    var trialTimeUpgradeLevel: Int = 0,
    var tokenEfficiencyUpgradeLevel: Int = 0,
    // Шесть битов соответствуют шести одноразовым испытаниям умножения.
    var completedMultiplicationTrialsMask: Int = 0,
    // ID уже полученных достижений; набор хранится в SharedPreferences отдельно от числового прогресса.
    var unlockedAchievementIds: Set<String> = emptySet()
) {
    /** Общий множитель энергии от старых и новых исследований. */
    val multiplier: Long
        get() = 1L + powerLevel.toLong() + multiplierPowerLevel.toLong() * 2L

    /** Процентный бонус к награде за формулу. */
    val formulaRewardPercent: Long
        get() = 100L + energyCoreLevel.toLong() * 20L + formulaFocusLevel.toLong() * 12L +
            if (hasCompletedMultiplicationTrial(0)) 20L else 0L

    val operationTrialBonusPercent: Long
        get() = if (hasCompletedMultiplicationTrial(2)) 20L else 0L

    val longFormulaTrialBonusPercent: Long
        get() = if (hasCompletedMultiplicationTrial(3)) 20L else 0L

    val prestigeTrialBonusPercent: Long
        get() = if (hasCompletedMultiplicationTrial(4)) 20L else 0L

    val researchTokenTrialBonusPercent: Long
        get() = if (hasCompletedMultiplicationTrial(5)) 25L else 0L

    val completedMultiplicationTrialsCount: Int
        get() = Integer.bitCount(completedMultiplicationTrialsMask and 0x3F)

    fun hasCompletedMultiplicationTrial(id: Int): Boolean =
        id in 0..5 && (completedMultiplicationTrialsMask and (1 shl id)) != 0

    fun markMultiplicationTrialCompleted(id: Int): Boolean {
        if (id !in 0..5 || hasCompletedMultiplicationTrial(id)) return false
        completedMultiplicationTrialsMask = completedMultiplicationTrialsMask or (1 shl id)
        return true
    }

    fun addResearchTokens(amount: BigDecimal) {
        if (amount > BigDecimal.ZERO) researchTokens = researchTokens.add(amount)
    }

    private fun applyResearchTokenBonuses(base: Long): BigDecimal {
        val percent = BigDecimal.valueOf(
            100L + tokenEfficiencyUpgradeLevel.coerceAtLeast(0) * 10L + researchTokenTrialBonusPercent
        )
        return BigDecimal.valueOf(base)
            .multiply(percent)
            .divide(BigDecimal.valueOf(100L), 2, RoundingMode.HALF_UP)
            .stripTrailingZeros()
    }

    fun taskTokenReward(): BigDecimal =
        applyResearchTokenBonuses(1L + taskTokenUpgradeLevel.coerceAtLeast(0))

    fun trialTokenReward(): BigDecimal =
        applyResearchTokenBonuses(5L + trialTokenUpgradeLevel.coerceAtLeast(0))

    fun trialDuration(baseSeconds: Int): Int =
        (baseSeconds + trialTimeUpgradeLevel.coerceAtLeast(0) * 5).coerceAtMost(240)

    fun taskTokenUpgradeCost(): BigDecimal =
        BigDecimal("3").multiply(BigDecimal("1.8").pow(taskTokenUpgradeLevel.coerceAtLeast(0)))

    fun trialTokenUpgradeCost(): BigDecimal =
        BigDecimal("5").multiply(BigDecimal("1.8").pow(trialTokenUpgradeLevel.coerceAtLeast(0)))

    fun trialTimeUpgradeCost(): BigDecimal =
        BigDecimal("12").multiply(BigDecimal("1.9").pow(trialTimeUpgradeLevel.coerceAtLeast(0)))

    fun tokenEfficiencyUpgradeCost(): BigDecimal =
        BigDecimal("15").multiply(BigDecimal("2").pow(tokenEfficiencyUpgradeLevel.coerceAtLeast(0)))

    val passiveIncomePerSecond: Long
        get() {
            val base = safeMultiply(autoLevel.toLong() * 5L, 1L + generatorBoostLevel.toLong())
            val percent = 100L + generatorEfficiencyLevel.toLong() * 20L +
                generatorReserveLevel.toLong() * 15L +
                (if (hasCompletedMultiplicationTrial(1)) 25L else 0L) +
                AchievementCatalog.totalBonus(unlockedAchievementIds, AchievementBuffType.PASSIVE_ENERGY)
            val result = BigDecimal.valueOf(base)
                .multiply(BigDecimal.valueOf(percent))
                .divide(BigDecimal.valueOf(100L), 0, RoundingMode.DOWN)
            return result.min(BigDecimal.valueOf(Long.MAX_VALUE)).toLong()
        }

    /** Базовая награда: один множитель за каждый полный порог энергии.
     * Исследования повышают награду, не меняя сам порог. */
    fun prestigeReward(forEnergy: BigDecimal = energy): BigDecimal {
        if (forEnergy < PRESTIGE_ENERGY_COST) return BigDecimal.ZERO
        val base = forEnergy.divideToIntegralValue(PRESTIGE_ENERGY_COST)
        val yieldPercent = BigDecimal.valueOf(
            100L + prestigeYieldLevel.toLong() * 15L + prestigeTrialBonusPercent +
                AchievementCatalog.totalBonus(unlockedAchievementIds, AchievementBuffType.PRESTIGE_REWARD)
        )
        val resonancePercent = BigDecimal.valueOf(
            100L + multiplierResonanceLevel.toLong() * multiplicationPrestiges.coerceAtMost(50L) * 2L
        )
        return base.multiply(yieldPercent)
            .multiply(resonancePercent)
            .divide(BigDecimal.valueOf(10_000L), 4, RoundingMode.HALF_UP)
            .stripTrailingZeros()
    }

    /** Пассивное производство множителей не ограничено сверху.
     * Лабораторная эффективность умножает текущую скорость производства. */
    val multipliersPerSecond: BigDecimal
        get() = if (divisionAutomationUnlocked) {
            val referenceEnergy = bestPrestigeEnergy.max(highestRunEnergy).max(energy)
            val base = prestigeReward(referenceEnergy)
            val percent = BigDecimal.valueOf(
                100L + automationEfficiencyLevel.toLong() * 15L +
                    AchievementCatalog.totalBonus(unlockedAchievementIds, AchievementBuffType.MULTIPLIER_AUTOMATION)
            )
            base.multiply(percent)
                .divide(BigDecimal.valueOf(100L), 4, RoundingMode.HALF_UP)
                .stripTrailingZeros()
        } else BigDecimal.ZERO

    fun addEnergy(amount: Long) = addEnergy(BigDecimal.valueOf(amount))

    fun addEnergy(amount: BigDecimal) {
        if (amount <= BigDecimal.ZERO) return
        energy = energy.add(amount)
        if (energy > highestRunEnergy) highestRunEnergy = energy
    }

    fun addEarnedEnergy(amount: Long) {
        if (amount <= 0L) return
        addEarnedEnergy(BigDecimal.valueOf(amount))
    }

    fun addEarnedEnergy(amount: BigDecimal) {
        if (amount <= BigDecimal.ZERO) return
        totalEnergyEarned = totalEnergyEarned.add(amount)
        addEnergy(amount)
    }

    /** Добавляет недостающие клетки, сохраняя уже существующие значения. */
    fun ensureHexBoard() {
        fieldRadius = fieldRadius.coerceIn(HexBoardData.MIN_RADIUS, HexBoardData.MAX_RADIUS)
        hexCells = HexBoardData.mergeWithBoard(fieldRadius, maxUnlockedDigit, hexCells)
    }

    /** Обновляет только те клетки, которые были использованы в успешной формуле. */
    fun refillHexCells(indices: Set<Int>) {
        indices.forEach { index ->
            if (index in hexCells.indices) {
                val old = hexCells[index]
                hexCells[index] = old.copy(
                    value = Random.nextInt(0, maxUnlockedDigit.coerceIn(1, 9) + 1)
                )
            }
        }
    }

    fun additionUpgradeCost(): Long = 120L

    fun fieldExpansionCost(): Long = cost(350.0, (fieldRadius - 1).coerceAtLeast(0), 3.0)

    fun expandHexField(): Boolean {
        if (fieldRadius >= HexBoardData.MAX_RADIUS) return false
        fieldRadius++
        ensureHexBoard()
        return true
    }

    fun addMultipliers(amount: BigDecimal) {
        if (amount > BigDecimal.ZERO) multipliers = multipliers.add(amount)
    }

    fun digitUpgradeCost(): Long = cost(35.0, (maxUnlockedDigit - 1).coerceAtLeast(0), 1.75)
    fun numberLengthUpgradeCost(): Long = cost(65.0, (maxNumberDigits - 2).coerceAtLeast(0), 1.9)
    fun multiplicationUpgradeCost(): Long = 100L
    fun divisionUpgradeCost(): Long = 180L
    fun parenthesesUpgradeCost(): Long = 260L
    fun powerUpgradeCost(): Long = cost(25.0, powerLevel, 1.65)
    fun autoUpgradeCost(): Long = cost(80.0, autoLevel, 1.85)
    fun generatorBoostUpgradeCost(): Long = cost(250.0, generatorBoostLevel, 2.0)
    fun operationBonusUpgradeCost(): Long = cost(120.0, operationBonusLevel, 1.9)
    fun energyCoreUpgradeCost(): Long = cost(450.0, energyCoreLevel, 1.9)
    fun formulaResonanceUpgradeCost(): Long = cost(800.0, formulaResonanceLevel, 2.0)
    fun generatorEfficiencyUpgradeCost(): Long = cost(2_500.0, generatorEfficiencyLevel, 2.1)
    fun cellSynergyUpgradeCost(): Long = cost(400.0, cellSynergyLevel, 1.8)
    fun formulaFocusUpgradeCost(): Long = cost(650.0, formulaFocusLevel, 1.85)
    fun generatorReserveUpgradeCost(): Long = cost(900.0, generatorReserveLevel, 1.9)
    fun growthDiscountUpgradeCost(): Long = cost(250.0, growthDiscountLevel, 1.85)

    fun prestigeYieldUpgradeCost(): BigDecimal =
        bigCost("250", prestigeYieldLevel, "2.0")

    fun multiplierPowerUpgradeCost(): BigDecimal =
        bigCost("100", multiplierPowerLevel, "1.85")

    fun multiplierResonanceUpgradeCost(): BigDecimal =
        bigCost("1000", multiplierResonanceLevel, "2.2")

    fun automationEfficiencyUpgradeCost(): BigDecimal =
        bigCost("20000", automationEfficiencyLevel, "2.0")

    private fun bigCost(base: String, level: Int, factor: String): BigDecimal {
        return BigDecimal(base).multiply(BigDecimal(factor).pow(level.coerceAtLeast(0)))
    }

    /** Престиж всегда расходует накопленную энергию. Уникальная технология
     * сохраняет остальные улучшения и параметры обычного прогресса. */
    fun completeMultiplicationPrestige(reward: BigDecimal) {
        addMultipliers(reward)
        multiplicationPrestiges++
        multiplicationLabUnlocked = true
        // Деление остаётся закрытым в текущей версии; ветка будет включена отдельно.
        divisionLabUnlocked = false
        divisionUnlocked = false
        divisionAutomationUnlocked = false
        powersUnlocked = false
        rootsUnlocked = false
        bestPrestigeEnergy = bestPrestigeEnergy.max(energy).max(highestRunEnergy)
        energy = BigDecimal.ZERO
        highestRunEnergy = BigDecimal.ZERO

        if (!keepProgressAfterPrestige) {
            powerLevel = 0
            autoLevel = 0
            bestFormula = "—"
            bestReward = 0L
            formulaCount = 0L
            maxUnlockedDigit = 1
            maxNumberDigits = 2
            // Операции, купленные в лабораторных ветвях дерева, не сбрасываются.
            parenthesesUnlocked = false
            generatorBoostLevel = 0
            operationBonusLevel = 0
            energyCoreLevel = 0
            formulaResonanceLevel = 0
            generatorEfficiencyLevel = 0
            cellSynergyLevel = 0
            formulaFocusLevel = 0
            generatorReserveLevel = 0
            growthDiscountLevel = 0
            additionUnlocked = false
            fieldRadius = HexBoardData.MIN_RADIUS
            hexCells = HexBoardData.createNew(fieldRadius, 1)
            negativeResultsDisabled = false
            // Лабораторные операции остаются отдельными технологиями своих ветвей.
        }
    }

    private fun cost(base: Double, level: Int, factor: Double): Long {
        val raw = base * factor.pow(level.toDouble())
        return if (!raw.isFinite() || raw >= MAX_UPGRADE_COST.toDouble()) {
            MAX_UPGRADE_COST
        } else raw.toLong().coerceAtLeast(base.toLong())
    }

    private fun safeMultiply(a: Long, b: Long): Long = when {
        a <= 0L || b <= 0L -> 0L
        a > Long.MAX_VALUE / b -> Long.MAX_VALUE
        else -> a * b
    }

    companion object {
        val PRESTIGE_ENERGY_COST: BigDecimal = BigDecimal("256.00e308")
        const val PRESTIGE_ENERGY_LABEL = "256.00e308"
        const val KEEP_PROGRESS_COST = 1_000L
        const val DIVISION_AUTOMATION_COST = 1_000_000L
        const val MAX_UPGRADE_COST = 1_000_000_000_000_000L
    }
}

/** Результат начисления ресурсов за время, когда экран игры не был активен. */
data class OfflineProductionResult(
    val elapsedSeconds: Long = 0L,
    val energyGained: BigDecimal = BigDecimal.ZERO,
    val multipliersGained: BigDecimal = BigDecimal.ZERO
)

/** Единая точка загрузки, сохранения и сброса игрового прогресса. */
object GameStorage {
    const val PREFS_NAME = "formula_growth_save"
    private const val KEY_ENERGY = "energy"
    private const val KEY_POWER_LEVEL = "power_level"
    private const val KEY_AUTO_LEVEL = "auto_level"
    private const val KEY_BEST_FORMULA = "best_formula"
    private const val KEY_BEST_REWARD = "best_reward"
    private const val KEY_FORMULA_COUNT = "formula_count"
    private const val KEY_TOTAL_ENERGY = "total_energy_earned"
    private const val KEY_MAX_DIGIT = "max_unlocked_digit"
    private const val KEY_MAX_NUMBER_DIGITS = "max_number_digits"
    private const val KEY_MULTIPLICATION = "multiplication_unlocked"
    private const val KEY_DIVISION = "division_unlocked"
    private const val KEY_PARENTHESES = "parentheses_unlocked"
    private const val KEY_GENERATOR_BOOST = "generator_boost_level"
    private const val KEY_OPERATION_BONUS = "operation_bonus_level"
    private const val KEY_NEGATIVE_DISABLED = "negative_results_disabled"
    private const val KEY_MULTIPLIERS = "lab_multipliers"
    private const val KEY_MULTIPLICATION_PRESTIGES = "multiplication_prestiges"
    private const val KEY_MULTIPLICATION_LAB = "multiplication_lab_unlocked"
    private const val KEY_DIVISION_LAB = "division_lab_unlocked"
    private const val KEY_KEEP_PROGRESS = "keep_progress_after_prestige"
    private const val KEY_DIVISION_AUTOMATION = "division_automation_unlocked"
    private const val KEY_HIGHEST_RUN_ENERGY = "highest_run_energy"
    private const val KEY_BEST_PRESTIGE_ENERGY = "best_prestige_energy"
    private const val KEY_ENERGY_CORE_LEVEL = "energy_core_level"
    private const val KEY_FORMULA_RESONANCE_LEVEL = "formula_resonance_level"
    private const val KEY_GENERATOR_EFFICIENCY_LEVEL = "generator_efficiency_level"
    private const val KEY_CELL_SYNERGY_LEVEL = "first_cell_synergy_level"
    private const val KEY_FORMULA_FOCUS_LEVEL = "first_formula_focus_level"
    private const val KEY_GENERATOR_RESERVE_LEVEL = "first_generator_reserve_level"
    private const val KEY_GROWTH_DISCOUNT_LEVEL = "first_growth_discount_level"
    private const val KEY_PRESTIGE_YIELD_LEVEL = "prestige_yield_level"
    private const val KEY_MULTIPLIER_POWER_LEVEL = "multiplier_power_level"
    private const val KEY_MULTIPLIER_RESONANCE_LEVEL = "multiplier_resonance_level"
    private const val KEY_AUTOMATION_EFFICIENCY_LEVEL = "automation_efficiency_level"
    private const val KEY_ADDITION_UNLOCKED = "hex_addition_unlocked"
    private const val KEY_POWERS_UNLOCKED = "hex_powers_unlocked"
    private const val KEY_ROOTS_UNLOCKED = "hex_roots_unlocked"
    private const val KEY_FIELD_RADIUS = "hex_field_radius"
    private const val KEY_HEX_CELLS = "hex_field_cells"
    private const val KEY_TASKS_COMPLETED = "hex_tasks_completed"
    private const val KEY_RESEARCH_TOKENS = "research_tokens"
    private const val KEY_TASK_TOKEN_LEVEL = "task_token_upgrade_level"
    private const val KEY_TRIAL_TOKEN_LEVEL = "trial_token_upgrade_level"
    private const val KEY_TRIAL_TIME_LEVEL = "trial_time_upgrade_level"
    private const val KEY_TOKEN_EFFICIENCY_LEVEL = "token_efficiency_upgrade_level"
    private const val KEY_MULTIPLICATION_TRIAL_MASK = "multiplication_trial_mask"
    const val KEY_LAST_SAVE = "last_save_time"
    const val KEY_ACHIEVEMENTS = "unlocked_achievements"

    fun preferences(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /**
     * Начисляет пассивное производство за всё время с последнего сохранения.
     * Ограничения в 8 часов нет: расчёт выполняется через BigDecimal, поэтому
     * длительный офлайн-период не переполняет Long.
     *
     * Вызывать сразу после GameStorage.load() при возврате на игровой экран.
     */
    @Synchronized
    fun applyOfflineProgress(context: Context, game: GameState): OfflineProductionResult {
        val now = System.currentTimeMillis()
        val previousSave = preferences(context).getLong(KEY_LAST_SAVE, 0L)

        if (previousSave <= 0L || now <= previousSave) {
            save(context, game)
            return OfflineProductionResult()
        }

        val elapsedSeconds = ((now - previousSave) / 1_000L).coerceAtLeast(0L)
        if (elapsedSeconds == 0L) {
            save(context, game)
            return OfflineProductionResult()
        }

        val seconds = BigDecimal.valueOf(elapsedSeconds)
        val passiveRate = if (AppSettings.activeMultiplicationTrialId(context) == 1) {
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
        save(context, game)

        return OfflineProductionResult(
            elapsedSeconds = elapsedSeconds,
            energyGained = energyGain,
            multipliersGained = multiplierGain
        )
    }

    private fun readDecimal(p: SharedPreferences, key: String, default: BigDecimal = BigDecimal.ZERO): BigDecimal {
        return try {
            when (val value = p.all[key]) {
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

    fun load(context: Context): GameState {
        val p = preferences(context)
        return GameState(
            energy = readDecimal(p, KEY_ENERGY),
            powerLevel = p.getInt(KEY_POWER_LEVEL, 0).coerceAtLeast(0),
            autoLevel = p.getInt(KEY_AUTO_LEVEL, 0).coerceAtLeast(0),
            bestFormula = p.getString(KEY_BEST_FORMULA, "—") ?: "—",
            bestReward = p.getLong(KEY_BEST_REWARD, 0L).coerceAtLeast(0L),
            formulaCount = p.getLong(KEY_FORMULA_COUNT, 0L).coerceAtLeast(0L),
            totalEnergyEarned = readDecimal(p, KEY_TOTAL_ENERGY),
            maxUnlockedDigit = p.getInt(KEY_MAX_DIGIT, 1).coerceIn(1, 9),
            maxNumberDigits = p.getInt(KEY_MAX_NUMBER_DIGITS, 2).coerceIn(1, 9),
            multiplicationUnlocked = p.getBoolean(KEY_MULTIPLICATION, false),
            // Эти направления временно отключены до отдельного обновления контента.
            divisionUnlocked = false,
            parenthesesUnlocked = p.getBoolean(KEY_PARENTHESES, false),
            generatorBoostLevel = p.getInt(KEY_GENERATOR_BOOST, 0).coerceAtLeast(0),
            operationBonusLevel = p.getInt(KEY_OPERATION_BONUS, 0).coerceAtLeast(0),
            negativeResultsDisabled = p.getBoolean(KEY_NEGATIVE_DISABLED, false),
            multipliers = readDecimal(p, KEY_MULTIPLIERS),
            multiplicationPrestiges = p.getLong(KEY_MULTIPLICATION_PRESTIGES, 0L).coerceAtLeast(0L),
            multiplicationLabUnlocked = p.getBoolean(KEY_MULTIPLICATION_LAB, p.getBoolean(KEY_MULTIPLICATION, false)),
            divisionLabUnlocked = false,
            keepProgressAfterPrestige = p.getBoolean(KEY_KEEP_PROGRESS, false),
            divisionAutomationUnlocked = false,
            highestRunEnergy = readDecimal(p, KEY_HIGHEST_RUN_ENERGY),
            bestPrestigeEnergy = readDecimal(p, KEY_BEST_PRESTIGE_ENERGY),
            energyCoreLevel = p.getInt(KEY_ENERGY_CORE_LEVEL, 0).coerceIn(0, 10),
            formulaResonanceLevel = p.getInt(KEY_FORMULA_RESONANCE_LEVEL, 0).coerceIn(0, 10),
            generatorEfficiencyLevel = p.getInt(KEY_GENERATOR_EFFICIENCY_LEVEL, 0).coerceIn(0, 10),
            cellSynergyLevel = p.getInt(KEY_CELL_SYNERGY_LEVEL, 0).coerceIn(0, 5),
            formulaFocusLevel = p.getInt(KEY_FORMULA_FOCUS_LEVEL, 0).coerceIn(0, 10),
            generatorReserveLevel = p.getInt(KEY_GENERATOR_RESERVE_LEVEL, 0).coerceIn(0, 10),
            growthDiscountLevel = p.getInt(KEY_GROWTH_DISCOUNT_LEVEL, 0).coerceIn(0, 5),
            prestigeYieldLevel = p.getInt(KEY_PRESTIGE_YIELD_LEVEL, 0).coerceIn(0, 20),
            multiplierPowerLevel = p.getInt(KEY_MULTIPLIER_POWER_LEVEL, 0).coerceIn(0, 20),
            multiplierResonanceLevel = p.getInt(KEY_MULTIPLIER_RESONANCE_LEVEL, 0).coerceIn(0, 10),
            automationEfficiencyLevel = p.getInt(KEY_AUTOMATION_EFFICIENCY_LEVEL, 0).coerceIn(0, 20),
            additionUnlocked = p.getBoolean(KEY_ADDITION_UNLOCKED, false),
            powersUnlocked = false,
            rootsUnlocked = false,
            fieldRadius = p.getInt(KEY_FIELD_RADIUS, HexBoardData.MIN_RADIUS).coerceIn(HexBoardData.MIN_RADIUS, HexBoardData.MAX_RADIUS),
            hexCells = HexBoardData.decode(p.getString(KEY_HEX_CELLS, null)).ifEmpty {
                HexBoardData.createNew(p.getInt(KEY_FIELD_RADIUS, HexBoardData.MIN_RADIUS), p.getInt(KEY_MAX_DIGIT, 1))
            },
            tasksCompleted = p.getInt(KEY_TASKS_COMPLETED, 0).coerceAtLeast(0),
            researchTokens = readDecimal(p, KEY_RESEARCH_TOKENS),
            taskTokenUpgradeLevel = p.getInt(KEY_TASK_TOKEN_LEVEL, 0).coerceIn(0, 5),
            trialTokenUpgradeLevel = p.getInt(KEY_TRIAL_TOKEN_LEVEL, 0).coerceIn(0, 5),
            trialTimeUpgradeLevel = p.getInt(KEY_TRIAL_TIME_LEVEL, 0).coerceIn(0, 3),
            tokenEfficiencyUpgradeLevel = p.getInt(KEY_TOKEN_EFFICIENCY_LEVEL, 0).coerceIn(0, 5),
            completedMultiplicationTrialsMask = p.getInt(KEY_MULTIPLICATION_TRIAL_MASK, 0) and 0x3F,
            unlockedAchievementIds = p.getStringSet(KEY_ACHIEVEMENTS, emptySet())?.toSet() ?: emptySet()
        ).also { it.ensureHexBoard() }
    }

    fun save(context: Context, game: GameState) {
        preferences(context).edit()
            .putString(KEY_ENERGY, game.energy.toString())
            .putInt(KEY_POWER_LEVEL, game.powerLevel)
            .putInt(KEY_AUTO_LEVEL, game.autoLevel)
            .putString(KEY_BEST_FORMULA, game.bestFormula)
            .putLong(KEY_BEST_REWARD, game.bestReward)
            .putLong(KEY_FORMULA_COUNT, game.formulaCount)
            .putString(KEY_TOTAL_ENERGY, game.totalEnergyEarned.toString())
            .putInt(KEY_MAX_DIGIT, game.maxUnlockedDigit)
            .putInt(KEY_MAX_NUMBER_DIGITS, game.maxNumberDigits)
            .putBoolean(KEY_MULTIPLICATION, game.multiplicationUnlocked)
            .putBoolean(KEY_DIVISION, game.divisionUnlocked)
            .putBoolean(KEY_PARENTHESES, game.parenthesesUnlocked)
            .putInt(KEY_GENERATOR_BOOST, game.generatorBoostLevel)
            .putInt(KEY_OPERATION_BONUS, game.operationBonusLevel)
            .putBoolean(KEY_NEGATIVE_DISABLED, game.negativeResultsDisabled)
            .putString(KEY_MULTIPLIERS, game.multipliers.toString())
            .putLong(KEY_MULTIPLICATION_PRESTIGES, game.multiplicationPrestiges)
            .putBoolean(KEY_MULTIPLICATION_LAB, game.multiplicationLabUnlocked)
            .putBoolean(KEY_DIVISION_LAB, game.divisionLabUnlocked)
            .putBoolean(KEY_KEEP_PROGRESS, game.keepProgressAfterPrestige)
            .putBoolean(KEY_DIVISION_AUTOMATION, game.divisionAutomationUnlocked)
            .putString(KEY_HIGHEST_RUN_ENERGY, game.highestRunEnergy.toString())
            .putString(KEY_BEST_PRESTIGE_ENERGY, game.bestPrestigeEnergy.toString())
            .putInt(KEY_ENERGY_CORE_LEVEL, game.energyCoreLevel)
            .putInt(KEY_FORMULA_RESONANCE_LEVEL, game.formulaResonanceLevel)
            .putInt(KEY_GENERATOR_EFFICIENCY_LEVEL, game.generatorEfficiencyLevel)
            .putInt(KEY_CELL_SYNERGY_LEVEL, game.cellSynergyLevel)
            .putInt(KEY_FORMULA_FOCUS_LEVEL, game.formulaFocusLevel)
            .putInt(KEY_GENERATOR_RESERVE_LEVEL, game.generatorReserveLevel)
            .putInt(KEY_GROWTH_DISCOUNT_LEVEL, game.growthDiscountLevel)
            .putInt(KEY_PRESTIGE_YIELD_LEVEL, game.prestigeYieldLevel)
            .putInt(KEY_MULTIPLIER_POWER_LEVEL, game.multiplierPowerLevel)
            .putInt(KEY_MULTIPLIER_RESONANCE_LEVEL, game.multiplierResonanceLevel)
            .putInt(KEY_AUTOMATION_EFFICIENCY_LEVEL, game.automationEfficiencyLevel)
            .putBoolean(KEY_ADDITION_UNLOCKED, game.additionUnlocked)
            .putBoolean(KEY_POWERS_UNLOCKED, game.powersUnlocked)
            .putBoolean(KEY_ROOTS_UNLOCKED, game.rootsUnlocked)
            .putInt(KEY_FIELD_RADIUS, game.fieldRadius)
            .putString(KEY_HEX_CELLS, HexBoardData.encode(game.hexCells))
            .putInt(KEY_TASKS_COMPLETED, game.tasksCompleted)
            .putString(KEY_RESEARCH_TOKENS, game.researchTokens.toString())
            .putInt(KEY_TASK_TOKEN_LEVEL, game.taskTokenUpgradeLevel)
            .putInt(KEY_TRIAL_TOKEN_LEVEL, game.trialTokenUpgradeLevel)
            .putInt(KEY_TRIAL_TIME_LEVEL, game.trialTimeUpgradeLevel)
            .putInt(KEY_TOKEN_EFFICIENCY_LEVEL, game.tokenEfficiencyUpgradeLevel)
            .putInt(KEY_MULTIPLICATION_TRIAL_MASK, game.completedMultiplicationTrialsMask)
            .putLong(KEY_LAST_SAVE, System.currentTimeMillis())
            .apply()
    }

    fun reset(context: Context) {
        preferences(context).edit().clear().apply()
        AppSettings.setGameMode(context, "free")
        AppSettings.clearActiveMultiplicationTrial(context)
        // Полное обнуление сохранения должно повторно показать вводное обучение.
        AppSettings.setTutorialSeen(context, false)
    }

    fun unlockedAchievements(context: Context): MutableSet<String> =
        preferences(context).getStringSet(KEY_ACHIEVEMENTS, emptySet())?.toMutableSet() ?: mutableSetOf()

    fun saveAchievements(context: Context, ids: Set<String>) {
        preferences(context).edit().putStringSet(KEY_ACHIEVEMENTS, ids.toSet()).apply()
    }

    fun unlockAchievement(context: Context, id: String): Boolean {
        val ids = unlockedAchievements(context)
        if (!ids.add(id)) return false
        saveAchievements(context, ids)
        return true
    }
}

/** Язык приложения хранится отдельно, поэтому сброс игрового прогресса его не меняет. */
object AppSettings {
    private const val PREFS_NAME = "formula_growth_app_settings"
    private const val KEY_LANGUAGE = "language"
    private const val KEY_GAME_MODE = "game_mode"
    private const val KEY_TUTORIAL_SEEN = "tutorial_seen"
    private const val KEY_ACTIVE_TRIAL_ID = "active_multiplication_trial_id"
    private const val KEY_ACTIVE_TRIAL_SECONDS = "active_multiplication_trial_seconds"
    private const val KEY_ACTIVE_TRIAL_FORMULAS = "active_multiplication_trial_formulas"

    fun hasSeenTutorial(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_TUTORIAL_SEEN, false)

    fun setTutorialSeen(context: Context, seen: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_TUTORIAL_SEEN, seen).apply()
    }

    fun gameMode(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_GAME_MODE, "free") ?: "free"

    fun setGameMode(context: Context, mode: String) {
        val safeMode = if (mode in setOf("free", "tasks", "challenges")) mode else "free"
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_GAME_MODE, safeMode).apply()
    }

    /** Активное испытание хранится отдельно от общего прогресса, чтобы его дебаффы
     * продолжали действовать при переходе между экранами и после пересоздания Activity. */
    fun activeMultiplicationTrialId(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_ACTIVE_TRIAL_ID, -1)

    fun activeMultiplicationTrialSeconds(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_ACTIVE_TRIAL_SECONDS, 0).coerceAtLeast(0)

    fun activeMultiplicationTrialFormulas(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_ACTIVE_TRIAL_FORMULAS, 0).coerceAtLeast(0)

    fun saveActiveMultiplicationTrial(
        context: Context,
        trialId: Int,
        secondsLeft: Int,
        completedFormulas: Int
    ) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putInt(KEY_ACTIVE_TRIAL_ID, trialId)
            .putInt(KEY_ACTIVE_TRIAL_SECONDS, secondsLeft.coerceAtLeast(0))
            .putInt(KEY_ACTIVE_TRIAL_FORMULAS, completedFormulas.coerceAtLeast(0))
            .apply()
    }

    fun clearActiveMultiplicationTrial(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putInt(KEY_ACTIVE_TRIAL_ID, -1)
            .putInt(KEY_ACTIVE_TRIAL_SECONDS, 0)
            .putInt(KEY_ACTIVE_TRIAL_FORMULAS, 0)
            .apply()
    }

    fun language(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_LANGUAGE, "ru") ?: "ru"

    fun isEnglish(context: Context): Boolean = language(context) == "en"

    fun setLanguage(context: Context, language: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_LANGUAGE, if (language == "en") "en" else "ru").apply()
    }
}

/** Единый формат научной записи для больших игровых чисел. */
object GameNumberFormat {
    fun format(value: BigDecimal, decimals: Int = 2): String {
        if (value.compareTo(BigDecimal.ZERO) == 0) return "0"
        val abs = value.abs()
        if (abs >= BigDecimal("1000000") || abs < BigDecimal("0.01")) {
            val normalized = value.stripTrailingZeros()
            val exponent = normalized.precision() - normalized.scale() - 1
            val mantissa = normalized.movePointLeft(exponent).setScale(decimals, RoundingMode.HALF_UP)
            return "${mantissa.toPlainString()}e$exponent"
        }
        return value.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
    }
}
