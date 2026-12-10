package com.example.formularosta.domain.model

import com.example.formularosta.domain.board.HexBoard
import java.math.BigDecimal
import kotlin.random.Random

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
    var fieldRadius: Int = HexBoard.MIN_RADIUS,
    var hexCells: MutableList<HexCell> = HexBoard.createNew(HexBoard.MIN_RADIUS, 1),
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
        fieldRadius = fieldRadius.coerceIn(HexBoard.MIN_RADIUS, HexBoard.MAX_RADIUS)
        hexCells = HexBoard.mergeWithBoard(fieldRadius, maxUnlockedDigit, hexCells)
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

    fun expandHexField(): Boolean {
        if (fieldRadius >= HexBoard.MAX_RADIUS) return false
        fieldRadius++
        ensureHexBoard()
        return true
    }

    fun addMultipliers(amount: BigDecimal) {
        if (amount > BigDecimal.ZERO) multipliers = multipliers.add(amount)
    }

    companion object {
        // Порог первого престижа снижен, чтобы ветка умножения открывалась быстрее.
        val PRESTIGE_ENERGY_COST: BigDecimal = BigDecimal("10000")
        const val PRESTIGE_ENERGY_LABEL = "10 000"
        const val KEEP_PROGRESS_COST = 1_000L
        const val DIVISION_AUTOMATION_COST = 1_000_000L
        const val MAX_UPGRADE_COST = 1_000_000_000_000_000L
    }
}
