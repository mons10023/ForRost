package com.example.formularosta.presentation.main

import com.example.formularosta.domain.catalog.AchievementCatalog
import com.example.formularosta.domain.economy.formulaRewardPercent
import com.example.formularosta.domain.economy.longFormulaTrialBonusPercent
import com.example.formularosta.domain.economy.multiplier
import com.example.formularosta.domain.economy.operationTrialBonusPercent
import com.example.formularosta.domain.model.GameState
import com.example.formularosta.domain.model.MathOperation
import java.math.BigDecimal
import java.math.RoundingMode

/** Чистый расчёт награды за положительную формулу. */
internal object FormulaRewardHandler {

    private val FIRST_STAGE_REWARD_BOOST = BigDecimal("10")

    fun calculate(
        game: GameState,
        result: Double,
        formula: String,
        cellCount: Int,
        operations: List<MathOperation>,
        activeTrialId: Int?
    ): BigDecimal {
        val base = BigDecimal.valueOf(result)
            .setScale(0, RoundingMode.DOWN)
            .max(BigDecimal.ONE)

        val operationBonusPerSign = 1L + game.operationBonusLevel.toLong() + game.formulaResonanceLevel.toLong() * 2L
        val operationBonus = BigDecimal.valueOf(operations.size.toLong() * operationBonusPerSign)

        // Стартовый баланс усилен: базовая награда за положительную формулу
        // умножается на 10. Это ускоряет первые покупки, не меняя цены узлов.
        val achievementFormulaBonus = AchievementCatalog.formulaBonusPercent(
            unlockedIds = game.unlockedAchievementIds,
            result = result,
            formula = formula,
            operations = operations.map { it.token },
            cellCount = cellCount
        )
        val totalFormulaRewardPercent = game.formulaRewardPercent + achievementFormulaBonus

        var reward = base.multiply(FIRST_STAGE_REWARD_BOOST)
            .multiply(BigDecimal.valueOf(game.multiplier))
            .multiply(BigDecimal.valueOf(totalFormulaRewardPercent))
            .divide(BigDecimal.valueOf(100L), 0, RoundingMode.DOWN)
            .add(operationBonus)

        // «Синергия клеток»: каждая клетка после второй дополнительно усиливает награду.
        val extraCells = (cellCount - 2).coerceAtLeast(0)
        if (extraCells > 0 && game.cellSynergyLevel > 0) {
            val synergyPercent = 100L + game.cellSynergyLevel.toLong() * 8L * extraCells
            reward = reward.multiply(BigDecimal.valueOf(synergyPercent))
                .divide(BigDecimal.valueOf(100L), 0, RoundingMode.DOWN)
        }

        // Испытание «Короткое замыкание» навсегда усиливает награду за формулы,
        // содержащие математические операции.
        if (game.operationTrialBonusPercent > 0L) {
            reward = reward.multiply(
                BigDecimal.valueOf(100L + game.operationTrialBonusPercent)
            ).divide(BigDecimal.valueOf(100L), 0, RoundingMode.DOWN)
        }

        // Постоянный бонус четвёртого испытания действует на формулы из 3+ клеток.
        if (cellCount >= 3 && game.longFormulaTrialBonusPercent > 0L) {
            reward = reward.multiply(BigDecimal.valueOf(100L + game.longFormulaTrialBonusPercent))
                .divide(BigDecimal.valueOf(100L), 0, RoundingMode.DOWN)
        }
        // Временные штрафы испытаний применяются только пока испытание активно.
        when (activeTrialId) {
            0 -> reward = reward.multiply(BigDecimal("0.60")).setScale(0, RoundingMode.DOWN)
            5 -> reward = reward.multiply(BigDecimal("0.75")).setScale(0, RoundingMode.DOWN)
        }
        return reward
    }
}
