package com.example.formularosta.presentation.main

import android.widget.Toast
import com.example.formularosta.core.format.NumberFormatter
import com.example.formularosta.core.util.isPerfectSquare
import com.example.formularosta.core.util.isPrimeInteger
import com.example.formularosta.domain.board.HexBoard
import com.example.formularosta.domain.catalog.AchievementCatalog
import com.example.formularosta.domain.economy.multipliersPerSecond
import com.example.formularosta.domain.economy.passiveIncomePerSecond
import com.example.formularosta.domain.economy.taskTokenReward
import com.example.formularosta.domain.parser.ExpressionParser
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToLong

/** Сборка формулы, награды, режимы и тик пассивного производства главного экрана. */
internal class MainGameController(private val host: MainActivity) {

    fun chooseOperation(operation: com.example.formularosta.domain.model.MathOperation) {
        if (!isOperationUnlocked(operation)) {
            val branch = when (operation) {
                com.example.formularosta.domain.model.MathOperation.ADD -> "Первый этап"
                com.example.formularosta.domain.model.MathOperation.MULTIPLY -> "Умножение"
                com.example.formularosta.domain.model.MathOperation.DIVIDE -> "Деление"
                com.example.formularosta.domain.model.MathOperation.POWER -> "Степени"
                com.example.formularosta.domain.model.MathOperation.ROOT -> "Корни"
                com.example.formularosta.domain.model.MathOperation.SUBTRACT -> ""
            }
            host.ui.showMessage(
                if (isEnglish()) {
                    "Unlock ${operation.symbol} in the '$branch' research tree."
                } else {
                    "Операция ${operation.symbol} открывается в ветви «$branch» вкладки «Дерево». "
                }
            )
            return
        }
        if (host.selectedCells.isEmpty()) {
            host.ui.showMessage(if (isEnglish()) "Select the first hexagon before choosing an operation." else "Сначала выбери первую шестиугольную клетку.")
            return
        }
        if (host.pendingOperator != null) {
            host.ui.showMessage(if (isEnglish()) "Select the next neighbouring cell or cancel the current step." else "Выбери соседнюю клетку или отмени текущий шаг.")
            return
        }
        host.pendingOperator = operation
        host.ui.updateSelectionUi()
        host.ui.showMessage(if (isEnglish()) "${operation.symbol} selected. Now tap a neighbouring hexagon." else "Выбран знак ${operation.symbol}. Теперь нажми на соседний шестиугольник.")
    }

    fun onHexCellTapped(index: Int) {
        if (index !in host.game.hexCells.indices) return
        if (host.selectedCells.isEmpty()) {
            host.selectedCells += index
            host.ui.updateSelectionUi()
            return
        }

        if (index in host.selectedCells) {
            host.ui.showMessage(if (isEnglish()) "A hexagon can be used only once in one formula." else "Одну клетку нельзя использовать дважды в одной формуле.")
            return
        }

        val lastIndex = host.selectedCells.last()
        if (!HexBoard.areAdjacent(host.game.hexCells[lastIndex], host.game.hexCells[index])) {
            host.ui.showMessage(if (isEnglish()) "You can connect only neighbouring hexagons." else "Соединять можно только соседние шестиугольники.")
            return
        }

        val operation = host.pendingOperator
        if (operation == null) {
            host.ui.showMessage(if (isEnglish()) "Choose a mathematical sign before selecting the next cell." else "Сначала выбери математический знак, затем следующую клетку.")
            return
        }

        host.selectedOperations += operation
        host.selectedCells += index
        host.pendingOperator = null
        host.ui.updateSelectionUi()
    }

    fun undoLastStep() {
        when {
            host.pendingOperator != null -> host.pendingOperator = null
            host.selectedCells.size > 1 -> {
                host.selectedCells.removeAt(host.selectedCells.lastIndex)
                if (host.selectedOperations.isNotEmpty()) host.selectedOperations.removeAt(host.selectedOperations.lastIndex)
            }
            host.selectedCells.isNotEmpty() -> host.selectedCells.clear()
        }
        host.ui.updateSelectionUi()
    }

    fun clearFormula() {
        host.selectedCells.clear()
        host.selectedOperations.clear()
        host.pendingOperator = null
        host.ui.updateSelectionUi()
        host.ui.showMessage(if (isEnglish()) "The path is cleared. The hexagons are still there." else "Формула очищена. Клетки никуда не делись.")
    }

    fun buildExpression(): String {
        if (host.selectedCells.isEmpty()) return ""
        val expression = StringBuilder()
        expression.append(host.game.hexCells[host.selectedCells.first()].value)
        host.selectedOperations.forEachIndexed { index, operation ->
            val cellIndex = host.selectedCells.getOrNull(index + 1) ?: return@forEachIndexed
            expression.append(operation.token)
            expression.append(host.game.hexCells[cellIndex].value)
        }
        return expression.toString()
    }

    fun runFormula() {
        if (host.selectedCells.size < 2 ||
            host.selectedOperations.size != host.selectedCells.size - 1 ||
            host.pendingOperator != null
        ) {
            host.ui.showMessage(if (isEnglish()) "Build a path using at least two neighbouring hexagons." else "Собери цепочку минимум из двух соседних клеток и поставь знак между ними.")
            return
        }

        val expression = buildExpression()
        val result = try {
            ExpressionParser(
                expression,
                maxNumberDigits = 9,
                maxAllowedDigit = host.game.maxUnlockedDigit
            ).parse()
        } catch (error: IllegalArgumentException) {
            handleExpressionError(error, expression)
            return
        } catch (error: ArithmeticException) {
            host.ui.showMessage(error.message ?: if (isEnglish()) "The formula could not be calculated." else "Не удалось вычислить формулу.")
            return
        }

        if (!host.trialController.validateMultiplicationTrialFormula()) return

        if (host.selectedMode == GameMode.TASKS) {
            val target = currentTaskTarget()
            val matchesTask = abs(result - target.toDouble()) < 1e-9 && host.selectedCells.size == 3
            if (!matchesTask) {
                host.ui.showMessage(
                    if (isEnglish()) {
                        "Task: get $target using exactly 3 hexagons. Your result: ${host.ui.formatResult(result)}."
                    } else {
                        "Задание: получи $target, используя ровно 3 клетки. Твой результат: ${host.ui.formatResult(result)}."
                    }
                )
                return
            }
        }

        val formulaForHistory = expression.replace('*', '×').replace('/', '÷').replace('-', '−')
        when {
            result < 0.0 -> handleNegativeResult(result, formulaForHistory)
            result == 0.0 -> handleZeroResult(formulaForHistory)
            else -> handlePositiveResult(result, formulaForHistory)
        }
    }

    private fun handleExpressionError(error: IllegalArgumentException, expression: String) {
        val reason = error.message ?: if (isEnglish()) "Could not calculate the formula." else "Не получилось вычислить формулу."
        if (reason.contains("на ноль", ignoreCase = true) || reason.contains("divide by zero", ignoreCase = true)) {
            if (award("divide_zero")) {
                host.ui.showAchievementToast("divide_zero")
                host.ui.showMessage(if (isEnglish()) "Division by zero is impossible, but curiosity earned an achievement." else "На ноль делить нельзя, зато за любопытство получено достижение.")
            } else {
                host.ui.showMessage(if (isEnglish()) "You already tried dividing by zero. We remember 😏" else "Ты уже пытался делить на ноль. Мы всё помним 😏")
            }
        } else {
            host.ui.showMessage(reason)
        }
    }

    private fun handleNegativeResult(result: Double, formula: String) {
        if (host.game.negativeResultsDisabled) {
            host.ui.showMessage(if (isEnglish()) "Negative results are locked. Build another formula." else "Отрицательные результаты уже заблокированы. Собери другую формулу.")
            return
        }
        val debt = floor(result).toLong().coerceAtMost(-1L)
        host.game.energy = BigDecimal.valueOf(debt)
        host.game.negativeResultsDisabled = true
        host.game.formulaCount++
        host.game.bestFormula = formula
        if (award("negative_result")) host.ui.showAchievementToast("negative_result")
        val message = if (isEnglish()) {
            "Math debt: ${NumberFormatter.format(host.game.energy, host)}. Negative results are now disabled until save reset."
        } else {
            "Математический долг: ${NumberFormatter.format(host.game.energy, host)}. Отрицательные результаты отключены до сброса сохранения."
        }
        val trialMessage = host.trialController.registerChallengeProgress()
        host.ui.showFormulaResult(message + trialMessage)
        completeValidMove()
    }

    private fun handleZeroResult(formula: String) {
        host.game.formulaCount++
        host.game.bestFormula = formula
        val taskMessage = completeTaskWithResearchTokens()
        if (award("first_formula")) host.ui.showAchievementToast("first_formula")
        if (award("zero_result")) host.ui.showAchievementToast("zero_result")
        var message = if (isEnglish()) {
            "Exactly zero. The formula worked."
        } else {
            "Ровно ноль. Формула выполнена."
        }
        message += taskMessage
        message += host.trialController.registerChallengeProgress()
        host.ui.showFormulaResult(message)
        completeValidMove()
    }

    /** Завершение задания выдаёт отдельные жетоны исследований, а не энергию. */
    private fun completeTaskWithResearchTokens(): String {
        if (host.selectedMode != GameMode.TASKS) return ""
        host.game.tasksCompleted++
        val reward = host.game.taskTokenReward()
        host.game.addResearchTokens(reward)
        return if (isEnglish()) {
            " Task completed: +${NumberFormatter.format(reward, host)} Research Tokens."
        } else {
            " Задание выполнено: +${NumberFormatter.format(reward, host)} жетонов исследований."
        }
    }

    private fun handlePositiveResult(result: Double, formula: String) {
        val reward = FormulaRewardHandler.calculate(
            game = host.game,
            result = result,
            formula = formula,
            cellCount = host.selectedCells.size,
            operations = host.selectedOperations,
            activeTrialId = host.activeMultiplicationTrialId
        )

        val taskMessage = completeTaskWithResearchTokens()
        host.game.addEarnedEnergy(reward)
        host.game.formulaCount++
        host.game.bestFormula = formula
        val bestRewardLong = reward.min(BigDecimal.valueOf(Long.MAX_VALUE)).toLong()
        if (bestRewardLong > host.game.bestReward) host.game.bestReward = bestRewardLong

        if (award("first_formula")) host.ui.showAchievementToast("first_formula")
        checkFormulaAchievements(result, formula)
        if (host.game.totalEnergyEarned >= BigDecimal("1000") && award("thousand_energy")) {
            host.ui.showAchievementToast("thousand_energy")
        }

        var message = if (isEnglish()) {
            "Formula result: ${host.ui.formatResult(result)}. Earned ${NumberFormatter.format(reward, host)} energy."
        } else {
            "Результат формулы: ${host.ui.formatResult(result)}. Получено энергии: ${NumberFormatter.format(reward, host)}."
        }

        message += taskMessage
        message += host.trialController.registerChallengeProgress()
        host.ui.showFormulaResult(message)
        completeValidMove()
    }

    private fun completeValidMove() {
        host.game.refillHexCells(host.selectedCells.toSet())
        host.cachedTaskTarget = null
        host.selectedCells.clear()
        host.selectedOperations.clear()
        host.pendingOperator = null
        host.ui.updateUi()
        host.gameRepository.save(host.game)
        if (host.returnToTrialsAfterMove) {
            host.returnToTrialsAfterMove = false
            host.handler.removeCallbacks(host.tickTask)
            if (!host.isFinishing) host.finish()
        }
    }

    private fun checkFormulaAchievements(result: Double, formula: String) {
        val operations = host.selectedOperations.map { it.token }.toSet()
        val digits = formula.filter { it.isDigit() }
        if (digits.length >= 3 && digits == digits.reversed() && award("palindrome_formula")) host.ui.showAchievementToast("palindrome_formula")
        if (digits.windowed(2).any { it[0] == it[1] } && award("double_digits")) host.ui.showAchievementToast("double_digits")
        if (isPrimeInteger(result) && award("prime_result")) host.ui.showAchievementToast("prime_result")
        if (isPerfectSquare(result) && award("perfect_square")) host.ui.showAchievementToast("perfect_square")
        if (setOf('+', '-', '*', '/').all { it in operations } && award("all_operators")) host.ui.showAchievementToast("all_operators")
        if (operations.count { it == '-' } >= 3 && award("minus_mania")) host.ui.showAchievementToast("minus_mania")
        if (formula.length > 1 && abs(result - 1.0) < 1e-9 && award("exact_one")) host.ui.showAchievementToast("exact_one")
        if ('*' in operations && award("multiplication")) host.ui.showAchievementToast("multiplication")
        if ('/' in operations && award("division")) host.ui.showAchievementToast("division")
        if (result >= 100.0 && award("big_result")) host.ui.showAchievementToast("big_result")
    }

    fun changeMode(mode: GameMode) {
        // CHALLENGES — внутренний режим запуска из экрана лаборатории.
        // На главном экране переключателя испытаний больше нет.
        if (mode == GameMode.CHALLENGES) return

        host.activeMultiplicationTrialId = null
        host.settingsRepository.clearActiveMultiplicationTrial()
        host.selectedMode = mode
        host.settingsRepository.setGameMode(mode.key)
        host.selectedCells.clear()
        host.selectedOperations.clear()
        host.pendingOperator = null
        host.trialSecondsLeft = 0
        host.trialFormulaCount = 0
        host.ui.updateUi()
        host.ui.showMessage(when (mode) {
            GameMode.FREE -> if (isEnglish()) "Free mode: build any valid formula." else "Свободный режим: собирай любые корректные формулы."
            GameMode.TASKS -> if (isEnglish()) "Task mode: reach the target using exactly three hexagons. Complete tasks to earn Research Tokens." else "Режим заданий: получи заданное число, используя ровно три клетки. За выполненные задания выдаются жетоны исследований."
            GameMode.CHALLENGES -> ""
        })
        host.ui.syncModeSelection()
    }

    /**
     * Подбирает цель задания среди результатов, которые реально можно собрать
     * из трёх соседних клеток текущего поля с уже открытыми операциями.
     * Это не даёт стартовому заданию требовать, например, число 10,
     * когда игроку доступны только цифры 0/1 и вычитание.
     */
    fun currentTaskTarget(): Int {
        host.cachedTaskTarget?.let { return it }
        val availableOperations = com.example.formularosta.domain.model.MathOperation.values()
            .filter(::isOperationUnlocked)
        val possibleTargets = sortedSetOf<Int>()
        val cells = host.game.hexCells

        for (first in cells.indices) {
            for (second in cells.indices) {
                if (second == first || !HexBoard.areAdjacent(cells[first], cells[second])) continue
                for (third in cells.indices) {
                    if (third == first || third == second) continue
                    if (!HexBoard.areAdjacent(cells[second], cells[third])) continue

                    for (firstOperation in availableOperations) {
                        for (secondOperation in availableOperations) {
                            val expression = buildString {
                                append(cells[first].value)
                                append(firstOperation.token)
                                append(cells[second].value)
                                append(secondOperation.token)
                                append(cells[third].value)
                            }
                            val result = runCatching { ExpressionParser(expression).parse() }.getOrNull()
                                ?: continue
                            if (result >= 0.0 && result <= 999.0 && abs(result - result.roundToLong().toDouble()) < 1e-9) {
                                possibleTargets += result.roundToLong().toInt()
                            }
                        }
                    }
                }
            }
        }

        return (possibleTargets.maxOrNull() ?: 0).also { host.cachedTaskTarget = it }
    }

    fun isOperationUnlocked(operation: com.example.formularosta.domain.model.MathOperation): Boolean = when (operation) {
        com.example.formularosta.domain.model.MathOperation.SUBTRACT -> true
        com.example.formularosta.domain.model.MathOperation.ADD -> host.game.additionUnlocked
        com.example.formularosta.domain.model.MathOperation.MULTIPLY -> host.game.additionUnlocked && host.game.multiplicationUnlocked
        com.example.formularosta.domain.model.MathOperation.DIVIDE -> host.game.additionUnlocked && host.game.multiplicationUnlocked && host.game.divisionUnlocked
        com.example.formularosta.domain.model.MathOperation.POWER -> host.game.additionUnlocked && host.game.multiplicationUnlocked && host.game.divisionUnlocked && host.game.powersUnlocked
        com.example.formularosta.domain.model.MathOperation.ROOT -> host.game.additionUnlocked && host.game.multiplicationUnlocked && host.game.divisionUnlocked && host.game.powersUnlocked && host.game.rootsUnlocked
    }

    /** Тик пассивного производства. Испытание «Тишина генератора» отключает энергию. */
    fun onTick() {
        if (!host.isGameInitialized()) return
        val now = System.currentTimeMillis()
        if (host.lastTickTime == 0L) host.lastTickTime = now
        val elapsedSeconds = ((now - host.lastTickTime) / 1_000L).coerceAtLeast(0L)
        if (elapsedSeconds > 0L) {
            val energyRate = if (host.activeMultiplicationTrialId == 1) 0L else host.game.passiveIncomePerSecond
            val income = BigDecimal.valueOf(energyRate)
                .multiply(BigDecimal.valueOf(elapsedSeconds))
            if (income > BigDecimal.ZERO) host.game.addEnergy(income)

            val multiplierIncome = host.game.multipliersPerSecond.multiply(BigDecimal.valueOf(elapsedSeconds))
            if (multiplierIncome > BigDecimal.ZERO) host.game.addMultipliers(multiplierIncome)

            if (host.activeMultiplicationTrialId != null && host.trialSecondsLeft > 0) {
                host.trialSecondsLeft = (host.trialSecondsLeft - elapsedSeconds.toInt()).coerceAtLeast(0)
                host.activeMultiplicationTrialId?.let { trialId ->
                    host.settingsRepository.saveActiveMultiplicationTrial(
                        trialId,
                        host.trialSecondsLeft,
                        host.trialFormulaCount
                    )
                }
                if (host.trialSecondsLeft == 0) host.trialController.failMultiplicationTrial()
            }

            if (income > BigDecimal.ZERO || multiplierIncome > BigDecimal.ZERO || host.activeMultiplicationTrialId != null) {
                host.ui.updateUi()
                host.gameRepository.save(host.game)
            }
            host.lastTickTime += elapsedSeconds * 1_000L
        }
    }

    private fun award(id: String): Boolean {
        val unlockedNow = host.achievementsRepository.unlock(id)
        if (unlockedNow) {
            // Подхватываем новый ID сразу, чтобы бонус начал действовать без перезапуска.
            host.game.unlockedAchievementIds = host.achievementsRepository.unlocked().toSet()
            host.gameRepository.save(host.game)
        }
        return unlockedNow
    }

    private fun isEnglish() = host.settingsRepository.isEnglish()
}
