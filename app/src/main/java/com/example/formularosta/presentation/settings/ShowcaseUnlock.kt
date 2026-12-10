package com.example.formularosta.presentation.settings

import com.example.formularosta.domain.board.HexBoard
import com.example.formularosta.domain.model.GameState
import java.math.BigDecimal

/**
 * Тестовый режим для демонстрации приложения.
 * Открывает все имеющиеся улучшения и операции, выставляет их максимальные уровни,
 * но не открывает достижения автоматически.
 */
fun GameState.unlockAllUpgradesForShowcase() {
    val demoResources = BigDecimal("1E+1000")

    // Ресурсы нужны для отображения всех доступных ветвей и проверки престижа.
    energy = demoResources
    multipliers = demoResources
    totalEnergyEarned = totalEnergyEarned.max(demoResources)
    highestRunEnergy = highestRunEnergy.max(demoResources)
    bestPrestigeEnergy = bestPrestigeEnergy.max(demoResources)
    multiplicationPrestiges = multiplicationPrestiges.coerceAtLeast(1L)

    // Жетоны нужны для демонстрации отдельной ветви «Задания и испытания».
    researchTokens = demoResources
    taskTokenUpgradeLevel = 5
    trialTokenUpgradeLevel = 5
    trialTimeUpgradeLevel = 3
    tokenEfficiencyUpgradeLevel = 5

    // Все улучшения первого этапа — максимальные уровни.
    maxUnlockedDigit = 9
    maxNumberDigits = 9
    powerLevel = 20
    autoLevel = 20
    generatorBoostLevel = 20
    operationBonusLevel = 20
    energyCoreLevel = 10
    formulaResonanceLevel = 10
    generatorEfficiencyLevel = 10
    cellSynergyLevel = 5
    formulaFocusLevel = 10
    generatorReserveLevel = 10
    growthDiscountLevel = 5

    // Все математические операции конструктора.
    additionUnlocked = true
    multiplicationUnlocked = true
    // Future operations remain disabled in this version.
    divisionUnlocked = false
    parenthesesUnlocked = false
    powersUnlocked = false
    rootsUnlocked = false

    // Multiplication is the only implemented lab branch.
    multiplicationLabUnlocked = true
    divisionLabUnlocked = false
    prestigeYieldLevel = 20
    multiplierPowerLevel = 20
    multiplierResonanceLevel = 10
    keepProgressAfterPrestige = true
    divisionAutomationUnlocked = false
    automationEfficiencyLevel = 0

    // Максимальное расширение поля и генерация клеток с доступными цифрами.
    fieldRadius = HexBoard.MAX_RADIUS
    ensureHexBoard()
    refillHexCells(hexCells.indices.toSet())
}
