package com.example.formularosta.domain.prestige

import com.example.formularosta.domain.board.HexBoard
import com.example.formularosta.domain.model.GameState
import java.math.BigDecimal

/** Престиж всегда расходует накопленную энергию. Уникальная технология
 * сохраняет остальные улучшения и параметры обычного прогресса. */
fun GameState.completeMultiplicationPrestige(reward: BigDecimal) {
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
        fieldRadius = HexBoard.MIN_RADIUS
        hexCells = HexBoard.createNew(fieldRadius, 1)
        negativeResultsDisabled = false
        // Лабораторные операции остаются отдельными технологиями своих ветвей.
    }
}
