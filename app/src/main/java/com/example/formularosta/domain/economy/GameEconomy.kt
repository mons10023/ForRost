package com.example.formularosta.domain.economy

import com.example.formularosta.domain.catalog.AchievementCatalog
import com.example.formularosta.domain.model.AchievementBuffType
import com.example.formularosta.domain.model.GameState
import java.math.BigDecimal
import java.math.RoundingMode

/** Общий множитель энергии от старых и новых исследований. */
val GameState.multiplier: Long
    get() = 1L + powerLevel.toLong() + multiplierPowerLevel.toLong() * 2L

/** Процентный бонус к награде за формулу. */
val GameState.formulaRewardPercent: Long
    get() = 100L + energyCoreLevel.toLong() * 20L + formulaFocusLevel.toLong() * 12L +
        if (hasCompletedMultiplicationTrial(0)) 20L else 0L

val GameState.operationTrialBonusPercent: Long
    get() = if (hasCompletedMultiplicationTrial(2)) 20L else 0L

val GameState.longFormulaTrialBonusPercent: Long
    get() = if (hasCompletedMultiplicationTrial(3)) 20L else 0L

val GameState.prestigeTrialBonusPercent: Long
    get() = if (hasCompletedMultiplicationTrial(4)) 20L else 0L

val GameState.researchTokenTrialBonusPercent: Long
    get() = if (hasCompletedMultiplicationTrial(5)) 25L else 0L

val GameState.completedMultiplicationTrialsCount: Int
    get() = Integer.bitCount(completedMultiplicationTrialsMask and 0x3F)

private fun GameState.applyResearchTokenBonuses(base: Long): BigDecimal {
    val percent = BigDecimal.valueOf(
        100L + tokenEfficiencyUpgradeLevel.coerceAtLeast(0) * 10L + researchTokenTrialBonusPercent
    )
    return BigDecimal.valueOf(base)
        .multiply(percent)
        .divide(BigDecimal.valueOf(100L), 2, RoundingMode.HALF_UP)
        .stripTrailingZeros()
}

fun GameState.taskTokenReward(): BigDecimal =
    applyResearchTokenBonuses(1L + taskTokenUpgradeLevel.coerceAtLeast(0))

fun GameState.trialTokenReward(): BigDecimal =
    applyResearchTokenBonuses(5L + trialTokenUpgradeLevel.coerceAtLeast(0))

fun GameState.trialDuration(baseSeconds: Int): Int =
    (baseSeconds + trialTimeUpgradeLevel.coerceAtLeast(0) * 5).coerceAtMost(240)

val GameState.passiveIncomePerSecond: Long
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
fun GameState.prestigeReward(): BigDecimal = prestigeReward(energy)

fun GameState.prestigeReward(forEnergy: BigDecimal): BigDecimal {
    if (forEnergy < GameState.PRESTIGE_ENERGY_COST) return BigDecimal.ZERO
    val base = forEnergy.divideToIntegralValue(GameState.PRESTIGE_ENERGY_COST)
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
val GameState.multipliersPerSecond: BigDecimal
    get() = if (divisionAutomationUnlocked) {
        val referenceEnergy = bestPrestigeEnergy.max(highestRunEnergy).max(energy)
        val base = this.prestigeReward(referenceEnergy)
        val percent = BigDecimal.valueOf(
            100L + automationEfficiencyLevel.toLong() * 15L +
                AchievementCatalog.totalBonus(unlockedAchievementIds, AchievementBuffType.MULTIPLIER_AUTOMATION)
        )
        base.multiply(percent)
            .divide(BigDecimal.valueOf(100L), 4, RoundingMode.HALF_UP)
            .stripTrailingZeros()
    } else BigDecimal.ZERO

private fun safeMultiply(a: Long, b: Long): Long = when {
    a <= 0L || b <= 0L -> 0L
    a > Long.MAX_VALUE / b -> Long.MAX_VALUE
    else -> a * b
}
