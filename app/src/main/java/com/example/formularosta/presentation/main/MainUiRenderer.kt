package com.example.formularosta.presentation.main

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.example.formularosta.R
import com.example.formularosta.core.format.NumberFormatter
import com.example.formularosta.domain.catalog.AchievementCatalog
import com.example.formularosta.domain.catalog.MultiplicationTrialCatalog
import com.example.formularosta.domain.economy.multiplier
import com.example.formularosta.domain.economy.multipliersPerSecond
import com.example.formularosta.domain.economy.passiveIncomePerSecond
import com.example.formularosta.domain.model.MathOperation
import com.example.formularosta.presentation.help.HelpActivity
import java.math.BigDecimal

/** Отвечает за тексты, кнопки и сообщения главного экрана. */
internal class MainUiRenderer(private val host: MainActivity) {

    fun updateSelectionUi() {
        host.expressionText.text = displayExpression()
        host.hexGridView.setBoard(host.game.hexCells, host.selectedCells, host.selectedOperations)
        val canUndo = host.selectedCells.isNotEmpty() || host.pendingOperator != null
        host.findViewById<Button>(R.id.buttonUndo).isEnabled = canUndo
        host.findViewById<Button>(R.id.buttonUndo).alpha = if (canUndo) 1f else 0.4f
        val canCalculate = host.selectedCells.size >= 2 &&
            host.selectedOperations.size == host.selectedCells.size - 1 &&
            host.pendingOperator == null
        host.findViewById<Button>(R.id.buttonCalculate).isEnabled = canCalculate
        host.findViewById<Button>(R.id.buttonCalculate).alpha = if (canCalculate) 1f else 0.5f
    }

    fun updateOperationButtons() {
        val buttons = listOf(
            R.id.operationMinus to MathOperation.SUBTRACT,
            R.id.operationPlus to MathOperation.ADD,
            R.id.operationMultiply to MathOperation.MULTIPLY,
            R.id.operationDivide to MathOperation.DIVIDE,
            R.id.operationPower to MathOperation.POWER,
            R.id.operationRoot to MathOperation.ROOT
        )
        buttons.forEach { (id, operation) ->
            val unlocked = host.gameController.isOperationUnlocked(operation)
            host.findViewById<TextView>(id).apply {
                // Знак центрируется как текст, без внутренних отступов Button.
                isEnabled = true
                alpha = if (unlocked) 1f else 0.42f
                text = when (operation) {
                    MathOperation.POWER -> "x²"
                    else -> operation.symbol
                }
                gravity = Gravity.CENTER
                textAlignment = View.TEXT_ALIGNMENT_CENTER
                // Keep Android font ascent/descent padding so symbols such as x²
                // are not clipped at the bottom on some device font renderers.
                includeFontPadding = true
                setPadding(0, 0, 0, 0)
                typeface = Typeface.create(
                    "sans-serif-medium",
                    Typeface.NORMAL
                )
                // Все символы операций используют одинаковый размер шрифта,
                // чтобы x² и √ не выглядели смещёнными относительно остальных.
                setTextSize(
                    TypedValue.COMPLEX_UNIT_SP,
                    22f
                )
                setTextColor(Color.WHITE)
                contentDescription = if (unlocked) {
                    "Операция ${operation.symbol} доступна"
                } else {
                    "Операция ${operation.symbol} заблокирована"
                }
            }
        }
    }

    fun updateModeInfo() {
        when (host.selectedMode) {
            GameMode.FREE -> {
                // В свободном режиме дополнительная инструкция не нужна.
                host.modeInfoText.text = ""
                host.modeInfoText.visibility = View.GONE
            }
            GameMode.TASKS -> {
                val target = host.gameController.currentTaskTarget()
                host.modeInfoText.text = if (isEnglish()) {
                    "Target: $target · exactly 3 hexagons · task ${host.game.tasksCompleted + 1}"
                } else {
                    "Цель: $target · ровно 3 клетки · задание ${host.game.tasksCompleted + 1}"
                }
                host.modeInfoText.visibility = View.VISIBLE
            }
            GameMode.CHALLENGES -> {
                val trial = host.activeMultiplicationTrialId?.let(MultiplicationTrialCatalog::find)
                if (trial == null) {
                    host.modeInfoText.visibility = View.GONE
                } else {
                    host.modeInfoText.text = if (isEnglish()) {
                        "MULTIPLICATION TRIAL · ${host.trialFormulaCount}/${trial.targetFormulas} formulas · ${host.trialSecondsLeft}s"
                    } else {
                        "ИСПЫТАНИЕ УМНОЖЕНИЯ · ${host.trialFormulaCount}/${trial.targetFormulas} формул · ${host.trialSecondsLeft}с"
                    }
                    host.modeInfoText.visibility = View.VISIBLE
                }
            }
        }
    }

    fun applyLanguage() {
        val en = isEnglish()
        host.findViewById<TextView>(R.id.titleText).text = if (en) "FORMULA GROWTH" else "ФОРМУЛА РОСТА"
        host.findViewById<TextView>(R.id.progressLabel).text = if (en) "ENERGY" else "ЭНЕРГИЯ"
        host.findViewById<TextView>(R.id.calculatorLabel).text = if (en) "BUILD A FORMULA" else "СОБЕРИ ФОРМУЛУ"
        host.findViewById<TextView>(R.id.instructionText).text = if (en) "CELL → SIGN → NEIGHBOUR" else "КЛЕТКА → ЗНАК → СОСЕДНЯЯ КЛЕТКА"
        host.findViewById<TextView>(R.id.operationLabel).text = if (en) "CHOOSE AN OPERATION" else "ВЫБЕРИ ОПЕРАЦИЮ"
        host.findViewById<TextView>(R.id.tabSettingsLabel).text = if (en) "Settings" else "Настройки"
        host.findViewById<TextView>(R.id.tabTreeLabel).text = if (en) "Tree" else "Дерево"
        host.findViewById<TextView>(R.id.tabAchievementsLabel).text = if (en) "Awards" else "Достижения"
        host.findViewById<TextView>(R.id.tabMoreLabel).text = if (en) "Labs" else "Лаборатории"
        host.findViewById<TextView>(R.id.tabHelpLabel).text = if (en) "Help" else "Помощь"
        host.findViewById<TextView>(R.id.messageLabel).text = when {
            host.currentMessageIsFormulaResult && en -> "FORMULA RESULT"
            host.currentMessageIsFormulaResult -> "РЕЗУЛЬТАТ ФОРМУЛЫ"
            en -> "MESSAGE"
            else -> "СООБЩЕНИЕ"
        }
        host.findViewById<Button>(R.id.buttonClear).text = if (en) "Clear" else "Очистить"
        host.findViewById<Button>(R.id.buttonUndo).text = if (en) "Undo" else "Отменить"
        host.findViewById<Button>(R.id.buttonCalculate).text = if (en) "RUN FORMULA" else "ЗАПУСТИТЬ"
        host.findViewById<android.widget.RadioButton>(R.id.modeFree).text = if (en) "Free" else "Свободный"
        host.findViewById<android.widget.RadioButton>(R.id.modeTasks).text = if (en) "Tasks" else "Задания"
        updateSelectionUi()
        updateModeInfo()
    }

    fun updateUi() {
        if (!host.isGameInitialized()) return
        val energy = NumberFormatter.format(host.game.energy, host)
        val displayedPassiveRate = if (host.activeMultiplicationTrialId == 1) 0L else host.game.passiveIncomePerSecond
        val passive = NumberFormatter.format(BigDecimal.valueOf(displayedPassiveRate), host)
        val multipliers = NumberFormatter.format(host.game.multipliers, host)
        val rate = NumberFormatter.format(host.game.multipliersPerSecond, host)
        val best = NumberFormatter.format(BigDecimal.valueOf(host.game.bestReward), host)

        // На главном экране оставляем только ресурсы, скорость и краткий статус поля.
        host.statsText.text = energy
        val secondaryParts = mutableListOf<String>()
        secondaryParts += if (isEnglish()) "+$passive/sec" else "+$passive/сек"
        secondaryParts += "×${host.game.multiplier}"
        if (host.game.multipliers > BigDecimal.ZERO) {
            secondaryParts += if (isEnglish()) "$multipliers multipliers" else "$multipliers множ."
        }
        if (host.game.multipliersPerSecond > BigDecimal.ZERO) {
            secondaryParts += if (isEnglish()) "+$rate multipliers/sec" else "+$rate множ./сек"
        }
        if (host.game.researchTokens > BigDecimal.ZERO) {
            val tokens = NumberFormatter.format(host.game.researchTokens, host)
            secondaryParts += if (isEnglish()) "◆ $tokens tokens" else "◆ $tokens жетонов"
        }
        host.passiveText.text = secondaryParts.joinToString("  ·  ")

        host.bestText.text = if (isEnglish()) {
            "Best formula: ${host.game.bestFormula} · Reward: $best"
        } else {
            "Лучшая формула: ${host.game.bestFormula} · Награда: $best"
        }
        host.subtitleText.text = if (isEnglish()) {
            "${host.game.hexCells.size} hexagons · digits 0–${host.game.maxUnlockedDigit}"
        } else {
            "${host.game.hexCells.size} клеток · цифры 0–${host.game.maxUnlockedDigit}"
        }
        updateOperationButtons()
        updateModeInfo()
        updateSelectionUi()
    }

    fun syncModeSelection() {
        if (!host.isModeGroupInitialized()) return
        host.syncingModeGroup = true
        if (host.selectedMode == GameMode.CHALLENGES) {
            // Во время испытания нельзя переключиться на свободный режим
            // и случайно отменить активный вызов.
            host.modeGroup.clearCheck()
            host.modeGroup.isEnabled = false
        } else {
            host.modeGroup.isEnabled = true
            val id = if (host.selectedMode == GameMode.TASKS) R.id.modeTasks else R.id.modeFree
            if (host.modeGroup.checkedRadioButtonId != id) host.modeGroup.check(id)
        }
        host.syncingModeGroup = false
    }

    fun showMessage(text: String) {
        host.currentMessageIsFormulaResult = false
        host.findViewById<TextView>(R.id.messageLabel).text =
            if (isEnglish()) "MESSAGE" else "СООБЩЕНИЕ"
        host.messageText.text = text
        host.messageText.visibility = View.VISIBLE
        host.findViewById<View>(R.id.messageLabel).visibility = View.VISIBLE
        host.findViewById<View>(R.id.messageCard).visibility = View.VISIBLE
    }

    fun showFormulaResult(text: String) {
        host.currentMessageIsFormulaResult = true
        host.findViewById<TextView>(R.id.messageLabel).text =
            if (isEnglish()) "FORMULA RESULT" else "РЕЗУЛЬТАТ ФОРМУЛЫ"
        host.messageText.text = text
        host.messageText.visibility = View.VISIBLE
        host.findViewById<View>(R.id.messageLabel).visibility = View.VISIBLE
        host.findViewById<View>(R.id.messageCard).visibility = View.VISIBLE
    }

    fun showAchievementToast(id: String) {
        val item = AchievementCatalog.find(id) ?: return
        val title = if (isEnglish()) item.titleEn else item.titleRu
        val reward = if (isEnglish()) item.rewardEn else item.rewardRu
        Toast.makeText(
            host,
            if (isEnglish()) {
                "Achievement unlocked: ${item.emoji} $title\nReward: $reward"
            } else {
                "Достижение получено: ${item.emoji} $title\nНаграда: $reward"
            },
            Toast.LENGTH_LONG
        ).show()
    }

    fun formatResult(value: Double): String {
        if (!value.isFinite()) return value.toString()
        return NumberFormatter.format(BigDecimal.valueOf(value), host)
    }

    fun showTutorialIfNeeded() {
        if (!host.isGameInitialized() || host.isFinishing || host.isDestroyed) return
        if (host.settingsRepository.hasSeenTutorial() || host.tutorialDialog?.isShowing == true) return

        val en = isEnglish()
        host.tutorialDialog = AlertDialog.Builder(host)
            .setTitle(if (en) "WELCOME TO FORMULA GROWTH" else "ДОБРО ПОЖАЛОВАТЬ В ФОРМУЛУ РОСТА")
            .setMessage(
                if (en) {
                    "1. Tap a hexagon with a number.\n\n" +
                    "2. Choose an available mathematical sign (at the start, only minus is open).\n\n" +
                    "3. Tap a neighbouring hexagon. A cell can be used only once in one formula.\n\n" +
                    "4. Press RUN FORMULA. After a successful calculation, used cells receive new numbers.\n\n" +
                    "Open new operations in their branches of the Research Tree."
                } else {
                    "1. Нажми на шестиугольник с числом.\n\n" +
                    "2. Выбери доступный математический знак (в начале открыто только вычитание).\n\n" +
                    "3. Нажми на соседний шестиугольник. Одну клетку нельзя использовать дважды в одной формуле.\n\n" +
                    "4. Нажми «ЗАПУСТИТЬ ФОРМУЛУ». После успешного вычисления использованные клетки получат новые числа.\n\n" +
                    "Новые операции открываются в соответствующих ветвях вкладки «Дерево»."
                }
            )
            .setPositiveButton(if (en) "LET'S PLAY" else "НАЧАТЬ ИГРУ") { _, _ ->
                host.settingsRepository.setTutorialSeen(true)
                host.tutorialDialog = null
            }
            .setNeutralButton(if (en) "FULL HELP" else "ПОЛНАЯ ПОМОЩЬ") { _, _ ->
                host.settingsRepository.setTutorialSeen(true)
                host.tutorialDialog = null
                host.startActivity(Intent(host, HelpActivity::class.java))
            }
            .setCancelable(false)
            .create()
            .also { it.show() }
    }

    private fun displayExpression(): String {
        if (host.selectedCells.isEmpty()) {
            return if (isEnglish()) "Tap the first hexagon" else "Выбери первую клетку"
        }
        val expression = host.gameController.buildExpression()
            .replace('*', '×')
            .replace('/', '÷')
            .replace('-', '−')
        return if (host.pendingOperator != null) {
            "$expression ${host.pendingOperator!!.symbol} …"
        } else {
            "$expression = ?"
        }
    }

    private fun isEnglish() = host.settingsRepository.isEnglish()
}
