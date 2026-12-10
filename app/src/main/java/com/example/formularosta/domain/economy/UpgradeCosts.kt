package com.example.formularosta.domain.economy

import com.example.formularosta.domain.model.GameState
import java.math.BigDecimal
import kotlin.math.pow

fun GameState.additionUpgradeCost(): Long = 30L

fun GameState.fieldExpansionCost(): Long = cost(150.0, (fieldRadius - 1).coerceAtLeast(0), 2.5)

fun GameState.digitUpgradeCost(): Long = cost(20.0, (maxUnlockedDigit - 1).coerceAtLeast(0), 1.6)
fun GameState.numberLengthUpgradeCost(): Long = cost(35.0, (maxNumberDigits - 2).coerceAtLeast(0), 1.75)
fun GameState.multiplicationUpgradeCost(): Long = 100L
fun GameState.divisionUpgradeCost(): Long = 180L
fun GameState.parenthesesUpgradeCost(): Long = 260L
fun GameState.powerUpgradeCost(): Long = cost(15.0, powerLevel, 1.55)
fun GameState.autoUpgradeCost(): Long = cost(35.0, autoLevel, 1.7)
fun GameState.generatorBoostUpgradeCost(): Long = cost(100.0, generatorBoostLevel, 1.85)
fun GameState.operationBonusUpgradeCost(): Long = cost(60.0, operationBonusLevel, 1.75)
fun GameState.energyCoreUpgradeCost(): Long = cost(180.0, energyCoreLevel, 1.8)
fun GameState.formulaResonanceUpgradeCost(): Long = cost(350.0, formulaResonanceLevel, 1.85)
fun GameState.generatorEfficiencyUpgradeCost(): Long = cost(900.0, generatorEfficiencyLevel, 1.95)
fun GameState.cellSynergyUpgradeCost(): Long = cost(150.0, cellSynergyLevel, 1.7)
fun GameState.formulaFocusUpgradeCost(): Long = cost(250.0, formulaFocusLevel, 1.75)
fun GameState.generatorReserveUpgradeCost(): Long = cost(350.0, generatorReserveLevel, 1.8)
fun GameState.growthDiscountUpgradeCost(): Long = cost(120.0, growthDiscountLevel, 1.7)

fun GameState.prestigeYieldUpgradeCost(): BigDecimal =
    bigCost("250", prestigeYieldLevel, "2.0")

fun GameState.multiplierPowerUpgradeCost(): BigDecimal =
    bigCost("100", multiplierPowerLevel, "1.85")

fun GameState.multiplierResonanceUpgradeCost(): BigDecimal =
    bigCost("1000", multiplierResonanceLevel, "2.2")

fun GameState.automationEfficiencyUpgradeCost(): BigDecimal =
    bigCost("20000", automationEfficiencyLevel, "2.0")

fun GameState.taskTokenUpgradeCost(): BigDecimal =
    BigDecimal("3").multiply(BigDecimal("1.8").pow(taskTokenUpgradeLevel.coerceAtLeast(0)))

fun GameState.trialTokenUpgradeCost(): BigDecimal =
    BigDecimal("5").multiply(BigDecimal("1.8").pow(trialTokenUpgradeLevel.coerceAtLeast(0)))

fun GameState.trialTimeUpgradeCost(): BigDecimal =
    BigDecimal("12").multiply(BigDecimal("1.9").pow(trialTimeUpgradeLevel.coerceAtLeast(0)))

fun GameState.tokenEfficiencyUpgradeCost(): BigDecimal =
    BigDecimal("15").multiply(BigDecimal("2").pow(tokenEfficiencyUpgradeLevel.coerceAtLeast(0)))

private fun bigCost(base: String, level: Int, factor: String): BigDecimal {
    return BigDecimal(base).multiply(BigDecimal(factor).pow(level.coerceAtLeast(0)))
}

private fun cost(base: Double, level: Int, factor: Double): Long {
    val raw = base * factor.pow(level.toDouble())
    return if (!raw.isFinite() || raw >= GameState.MAX_UPGRADE_COST.toDouble()) {
        GameState.MAX_UPGRADE_COST
    } else raw.toLong().coerceAtLeast(base.toLong())
}
