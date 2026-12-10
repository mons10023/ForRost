package com.example.formularosta.domain.economy

import com.example.formularosta.domain.model.GameState
import java.math.BigDecimal
import kotlin.math.pow

fun GameState.additionUpgradeCost(): Long = 120L

fun GameState.fieldExpansionCost(): Long = cost(350.0, (fieldRadius - 1).coerceAtLeast(0), 3.0)

fun GameState.digitUpgradeCost(): Long = cost(35.0, (maxUnlockedDigit - 1).coerceAtLeast(0), 1.75)
fun GameState.numberLengthUpgradeCost(): Long = cost(65.0, (maxNumberDigits - 2).coerceAtLeast(0), 1.9)
fun GameState.multiplicationUpgradeCost(): Long = 100L
fun GameState.divisionUpgradeCost(): Long = 180L
fun GameState.parenthesesUpgradeCost(): Long = 260L
fun GameState.powerUpgradeCost(): Long = cost(25.0, powerLevel, 1.65)
fun GameState.autoUpgradeCost(): Long = cost(80.0, autoLevel, 1.85)
fun GameState.generatorBoostUpgradeCost(): Long = cost(250.0, generatorBoostLevel, 2.0)
fun GameState.operationBonusUpgradeCost(): Long = cost(120.0, operationBonusLevel, 1.9)
fun GameState.energyCoreUpgradeCost(): Long = cost(450.0, energyCoreLevel, 1.9)
fun GameState.formulaResonanceUpgradeCost(): Long = cost(800.0, formulaResonanceLevel, 2.0)
fun GameState.generatorEfficiencyUpgradeCost(): Long = cost(2_500.0, generatorEfficiencyLevel, 2.1)
fun GameState.cellSynergyUpgradeCost(): Long = cost(400.0, cellSynergyLevel, 1.8)
fun GameState.formulaFocusUpgradeCost(): Long = cost(650.0, formulaFocusLevel, 1.85)
fun GameState.generatorReserveUpgradeCost(): Long = cost(900.0, generatorReserveLevel, 1.9)
fun GameState.growthDiscountUpgradeCost(): Long = cost(250.0, growthDiscountLevel, 1.85)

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
