package com.example.formularosta

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToLong
import kotlin.math.sqrt

class MainActivity : AppCompatActivity() {

    private enum class GameMode(val key: String) {
        FREE("free"), TASKS("tasks"), CHALLENGES("challenges");

        companion object {
            fun fromKey(key: String): GameMode = values().firstOrNull { it.key == key } ?: FREE
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var game: GameState
    private lateinit var statsText: TextView
    private lateinit var passiveText: TextView
    private lateinit var bestText: TextView
    private lateinit var subtitleText: TextView
    private lateinit var expressionText: TextView
    private lateinit var messageText: TextView
    private var currentMessageIsFormulaResult: Boolean = true
    private lateinit var modeInfoText: TextView
    private lateinit var hexGridView: HexGridView
    private lateinit var modeGroup: RadioGroup

    private var syncingModeGroup = false
    private var returnToTrialsAfterMove = false

    private val selectedCells = mutableListOf<Int>()
    private val selectedOperations = mutableListOf<MathOperation>()
    private var pendingOperator: MathOperation? = null
    private var selectedMode = GameMode.FREE
    private var activeMultiplicationTrialId: Int? = null
    private var trialSecondsLeft = 0
    private var trialFormulaCount = 0
    private var cachedTaskTarget: Int? = null
    private var lastTickTime = 0L
    private var tutorialDialog: AlertDialog? = null

    private val tickTask = object : Runnable {
        override fun run() {
            if (!::game.isInitialized) return
            val now = System.currentTimeMillis()
            if (lastTickTime == 0L) lastTickTime = now
            val elapsedSeconds = ((now - lastTickTime) / 1_000L).coerceAtLeast(0L)
            if (elapsedSeconds > 0L) {
                // В испытании «Тишина генератора» пассивный доход временно отключён.
                val energyRate = if (activeMultiplicationTrialId == 1) 0L else game.passiveIncomePerSecond
                val income = BigDecimal.valueOf(energyRate)
                    .multiply(BigDecimal.valueOf(elapsedSeconds))
                if (income > BigDecimal.ZERO) game.addEnergy(income)

                val multiplierIncome = game.multipliersPerSecond.multiply(BigDecimal.valueOf(elapsedSeconds))
                if (multiplierIncome > BigDecimal.ZERO) game.addMultipliers(multiplierIncome)

                if (activeMultiplicationTrialId != null && trialSecondsLeft > 0) {
                    trialSecondsLeft = (trialSecondsLeft - elapsedSeconds.toInt()).coerceAtLeast(0)
                    activeMultiplicationTrialId?.let { trialId ->
                        AppSettings.saveActiveMultiplicationTrial(
                            this@MainActivity,
                            trialId,
                            trialSecondsLeft,
                            trialFormulaCount
                        )
                    }
                    if (trialSecondsLeft == 0) failMultiplicationTrial()
                }

                if (income > BigDecimal.ZERO || multiplierIncome > BigDecimal.ZERO || activeMultiplicationTrialId != null) {
                    updateUi()
                    GameStorage.save(this@MainActivity, game)
                }
                lastTickTime += elapsedSeconds * 1_000L
            }
            if (!isFinishing && !isDestroyed) handler.postDelayed(this, 1_000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        val root = findViewById<View>(R.id.mainRoot)
        val initialLeft = root.paddingLeft
        val initialTop = root.paddingTop
        val initialRight = root.paddingRight
        val initialBottom = root.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                initialLeft + bars.left,
                initialTop + bars.top,
                initialRight + bars.right,
                initialBottom + bars.bottom
            )
            insets
        }

        game = GameStorage.load(this)
        game.ensureHexBoard()
        selectedMode = GameMode.fromKey(AppSettings.gameMode(this))
        bindViews()
        applyOfflineProgress()
        applyLanguage()
        updateUi()
        GameStorage.save(this, game)
    }

    override fun onResume() {
        super.onResume()
        if (::game.isInitialized) {
            game = GameStorage.load(this)
            game.ensureHexBoard()
            // Дерево может расширить поле, поэтому сбрасываем временный путь,
            // чтобы его индексы не указывали на другие клетки новой сетки.
            selectedCells.clear()
            selectedOperations.clear()
            pendingOperator = null
            cachedTaskTarget = null
            applyOfflineProgress()
            selectedMode = GameMode.fromKey(AppSettings.gameMode(this))
            if (selectedMode == GameMode.CHALLENGES) {
                val savedTrialId = AppSettings.activeMultiplicationTrialId(this)
                val definition = MultiplicationTrialCatalog.find(savedTrialId)
                val nextTrialId = MultiplicationTrialCatalog.all.firstOrNull {
                    !game.hasCompletedMultiplicationTrial(it.id)
                }?.id ?: -1
                if (savedTrialId >= 0 && definition != null &&
                    !game.hasCompletedMultiplicationTrial(savedTrialId) && savedTrialId == nextTrialId &&
                    game.multiplicationPrestiges > 0L && game.multiplicationLabUnlocked
                ) {
                    activeMultiplicationTrialId = savedTrialId
                    trialSecondsLeft = AppSettings.activeMultiplicationTrialSeconds(this)
                        .takeIf { it > 0 } ?: game.trialDuration(definition.durationSeconds)
                    trialFormulaCount = AppSettings.activeMultiplicationTrialFormulas(this)
                } else {
                    activeMultiplicationTrialId = null
                    trialSecondsLeft = 0
                    trialFormulaCount = 0
                    selectedMode = GameMode.FREE
                    AppSettings.setGameMode(this, GameMode.FREE.key)
                    AppSettings.clearActiveMultiplicationTrial(this)
                }
            } else {
                // Например, игрок вернулся после сброса сохранения из настроек.
                activeMultiplicationTrialId = null
                trialSecondsLeft = 0
                trialFormulaCount = 0
                AppSettings.clearActiveMultiplicationTrial(this)
            }
            processMultiplicationTrialIntent()
            syncModeSelection()
            applyLanguage()
            updateUi()
        }
        window.decorView.post { showTutorialIfNeeded() }
        lastTickTime = System.currentTimeMillis()
        handler.removeCallbacks(tickTask)
        handler.postDelayed(tickTask, 1_000L)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    private fun processMultiplicationTrialIntent() {
        val requestedId = intent?.getIntExtra(EXTRA_MULTIPLICATION_TRIAL_ID, -1) ?: -1
        if (requestedId < 0) return
        intent.removeExtra(EXTRA_MULTIPLICATION_TRIAL_ID)
        startMultiplicationTrial(requestedId)
    }

    override fun onPause() {
        handler.removeCallbacks(tickTask)
        if (::game.isInitialized) GameStorage.save(this, game)
        activeMultiplicationTrialId?.let { trialId ->
            AppSettings.saveActiveMultiplicationTrial(
                this,
                trialId,
                trialSecondsLeft,
                trialFormulaCount
            )
        }
        super.onPause()
    }

    private fun bindViews() {
        statsText = findViewById(R.id.statsText)
        passiveText = findViewById(R.id.passiveText)
        bestText = findViewById(R.id.bestText)
        subtitleText = findViewById(R.id.subtitleText)
        expressionText = findViewById(R.id.expressionText)
        messageText = findViewById(R.id.messageText)
        modeInfoText = findViewById(R.id.modeInfoText)
        hexGridView = findViewById(R.id.hexGridView)
        modeGroup = findViewById(R.id.gameModeGroup)

        hexGridView.onCellClick = ::onHexCellTapped

        bindOperationButton(R.id.operationMinus, MathOperation.SUBTRACT)
        bindOperationButton(R.id.operationPlus, MathOperation.ADD)
        bindOperationButton(R.id.operationMultiply, MathOperation.MULTIPLY)
        bindOperationButton(R.id.operationDivide, MathOperation.DIVIDE)
        bindOperationButton(R.id.operationPower, MathOperation.POWER)
        bindOperationButton(R.id.operationRoot, MathOperation.ROOT)

        findViewById<Button>(R.id.buttonUndo).setOnClickListener { undoLastStep() }
        findViewById<Button>(R.id.buttonClear).setOnClickListener { clearFormula() }
        findViewById<Button>(R.id.buttonCalculate).setOnClickListener { runFormula() }

        modeGroup.setOnCheckedChangeListener { _, checkedId ->
            if (syncingModeGroup || selectedMode == GameMode.CHALLENGES) return@setOnCheckedChangeListener
            val mode = if (checkedId == R.id.modeTasks) GameMode.TASKS else GameMode.FREE
            if (mode != selectedMode) changeMode(mode)
        }
        syncModeSelection()

        findViewById<View>(R.id.tabSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        findViewById<View>(R.id.tabTree).setOnClickListener {
            startActivity(Intent(this, TreeActivity::class.java).putExtra(TreeActivity.EXTRA_SECTION, TreeActivity.SECTION_FIRST_STAGE))
        }
        findViewById<View>(R.id.tabAchievements).setOnClickListener {
            startActivity(Intent(this, AchievementsActivity::class.java))
        }
        findViewById<View>(R.id.tabMore).setOnClickListener {
            startActivity(Intent(this, LaboratoriesActivity::class.java))
        }
        findViewById<View>(R.id.tabHelp).setOnClickListener {
            startActivity(Intent(this, HelpActivity::class.java))
        }
    }

    private fun bindOperationButton(id: Int, operation: MathOperation) {
        // TextView используется вместо стандартной Button: у неё нет встроенных
        // Material-insets, из-за которых математические символы визуально смещались.
        findViewById<TextView>(id).setOnClickListener { chooseOperation(operation) }
    }

    private fun chooseOperation(operation: MathOperation) {
        if (!isOperationUnlocked(operation)) {
            val branch = when (operation) {
                MathOperation.ADD -> "Первый этап"
                MathOperation.MULTIPLY -> "Умножение"
                MathOperation.DIVIDE -> "Деление"
                MathOperation.POWER -> "Степени"
                MathOperation.ROOT -> "Корни"
                MathOperation.SUBTRACT -> ""
            }
            showMessage(if (isEnglish()) "Unlock ${operation.symbol} in the '$branch' research tree." else "Операция ${operation.symbol} открывается в ветви «$branch» вкладки «Дерево». ")
            return
        }
        if (selectedCells.isEmpty()) {
            showMessage(if (isEnglish()) "Select the first hexagon before choosing an operation." else "Сначала выбери первую шестиугольную клетку.")
            return
        }
        if (pendingOperator != null) {
            showMessage(if (isEnglish()) "Select the next neighbouring cell or cancel the current step." else "Выбери соседнюю клетку или отмени текущий шаг.")
            return
        }
        pendingOperator = operation
        updateSelectionUi()
        showMessage(if (isEnglish()) "${operation.symbol} selected. Now tap a neighbouring hexagon." else "Выбран знак ${operation.symbol}. Теперь нажми на соседний шестиугольник.")
    }

    private fun onHexCellTapped(index: Int) {
        if (index !in game.hexCells.indices) return
        if (selectedCells.isEmpty()) {
            selectedCells += index
            updateSelectionUi()
            return
        }

        if (index in selectedCells) {
            showMessage(if (isEnglish()) "A hexagon can be used only once in one formula." else "Одну клетку нельзя использовать дважды в одной формуле.")
            return
        }

        val lastIndex = selectedCells.last()
        if (!HexBoardData.areAdjacent(game.hexCells[lastIndex], game.hexCells[index])) {
            showMessage(if (isEnglish()) "You can connect only neighbouring hexagons." else "Соединять можно только соседние шестиугольники.")
            return
        }

        val operation = pendingOperator
        if (operation == null) {
            showMessage(if (isEnglish()) "Choose a mathematical sign before selecting the next cell." else "Сначала выбери математический знак, затем следующую клетку.")
            return
        }

        selectedOperations += operation
        selectedCells += index
        pendingOperator = null
        updateSelectionUi()
    }

    private fun undoLastStep() {
        when {
            pendingOperator != null -> pendingOperator = null
            selectedCells.size > 1 -> {
                selectedCells.removeAt(selectedCells.lastIndex)
                if (selectedOperations.isNotEmpty()) selectedOperations.removeAt(selectedOperations.lastIndex)
            }
            selectedCells.isNotEmpty() -> selectedCells.clear()
        }
        updateSelectionUi()
    }

    private fun clearFormula() {
        selectedCells.clear()
        selectedOperations.clear()
        pendingOperator = null
        updateSelectionUi()
        showMessage(if (isEnglish()) "The path is cleared. The hexagons are still there." else "Формула очищена. Клетки никуда не делись.")
    }

    private fun buildExpression(): String {
        if (selectedCells.isEmpty()) return ""
        val expression = StringBuilder()
        expression.append(game.hexCells[selectedCells.first()].value)
        selectedOperations.forEachIndexed { index, operation ->
            val cellIndex = selectedCells.getOrNull(index + 1) ?: return@forEachIndexed
            expression.append(operation.token)
            expression.append(game.hexCells[cellIndex].value)
        }
        return expression.toString()
    }

    private fun displayExpression(): String {
        if (selectedCells.isEmpty()) return if (isEnglish()) "Tap the first hexagon" else "Выбери первую клетку"
        val expression = buildExpression().replace('*', '×').replace('/', '÷').replace('-', '−')
        return if (pendingOperator != null) "$expression ${pendingOperator!!.symbol} …" else "$expression = ?"
    }

    private fun updateSelectionUi() {
        expressionText.text = displayExpression()
        hexGridView.setBoard(game.hexCells, selectedCells, selectedOperations)
        findViewById<Button>(R.id.buttonUndo).isEnabled = selectedCells.isNotEmpty() || pendingOperator != null
        findViewById<Button>(R.id.buttonUndo).alpha = if (selectedCells.isNotEmpty() || pendingOperator != null) 1f else 0.4f
        findViewById<Button>(R.id.buttonCalculate).isEnabled = selectedCells.size >= 2 && selectedOperations.size == selectedCells.size - 1 && pendingOperator == null
        findViewById<Button>(R.id.buttonCalculate).alpha = if (findViewById<Button>(R.id.buttonCalculate).isEnabled) 1f else 0.5f
    }

    private fun runFormula() {
        if (selectedCells.size < 2 || selectedOperations.size != selectedCells.size - 1 || pendingOperator != null) {
            showMessage(if (isEnglish()) "Build a path using at least two neighbouring hexagons." else "Собери цепочку минимум из двух соседних клеток и поставь знак между ними.")
            return
        }

        val expression = buildExpression()
        val result = try {
            ExpressionParser(expression, maxNumberDigits = 9, maxAllowedDigit = game.maxUnlockedDigit).parse()
        } catch (error: IllegalArgumentException) {
            handleExpressionError(error, expression)
            return
        } catch (error: ArithmeticException) {
            showMessage(error.message ?: if (isEnglish()) "The formula could not be calculated." else "Не удалось вычислить формулу.")
            return
        }

        if (!validateMultiplicationTrialFormula()) return

        if (selectedMode == GameMode.TASKS) {
            val target = currentTaskTarget()
            val matchesTask = abs(result - target.toDouble()) < 1e-9 && selectedCells.size == 3
            if (!matchesTask) {
                showMessage(if (isEnglish()) "Task: get $target using exactly 3 hexagons. Your result: ${formatResult(result)}." else "Задание: получи $target, используя ровно 3 клетки. Твой результат: ${formatResult(result)}.")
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
                showAchievementToast("divide_zero")
                showMessage(if (isEnglish()) "Division by zero is impossible, but curiosity earned an achievement." else "На ноль делить нельзя, зато за любопытство получено достижение.")
            } else {
                showMessage(if (isEnglish()) "You already tried dividing by zero. We remember 😏" else "Ты уже пытался делить на ноль. Мы всё помним 😏")
            }
        } else {
            showMessage(reason)
        }
    }

    private fun handleNegativeResult(result: Double, formula: String) {
        if (game.negativeResultsDisabled) {
            showMessage(if (isEnglish()) "Negative results are locked. Build another formula." else "Отрицательные результаты уже заблокированы. Собери другую формулу.")
            return
        }
        val debt = floor(result).toLong().coerceAtMost(-1L)
        game.energy = BigDecimal.valueOf(debt)
        game.negativeResultsDisabled = true
        game.formulaCount++
        game.bestFormula = formula
        if (award("negative_result")) showAchievementToast("negative_result")
        val message = if (isEnglish()) {
            "Math debt: ${NumberFormatter.format(game.energy, this)}. Negative results are now disabled until save reset."
        } else {
            "Математический долг: ${NumberFormatter.format(game.energy, this)}. Отрицательные результаты отключены до сброса сохранения."
        }
        val trialMessage = registerChallengeProgress()
        showFormulaResult(message + trialMessage)
        completeValidMove()
    }

    private fun handleZeroResult(formula: String) {
        game.formulaCount++
        game.bestFormula = formula
        val taskMessage = completeTaskWithResearchTokens()
        if (award("first_formula")) showAchievementToast("first_formula")
        if (award("zero_result")) showAchievementToast("zero_result")
        var message = if (isEnglish()) {
            "Exactly zero. The formula worked."
        } else {
            "Ровно ноль. Формула выполнена."
        }
        message += taskMessage
        message += registerChallengeProgress()
        showFormulaResult(message)
        completeValidMove()
    }

    /** Завершение задания выдаёт отдельные жетоны исследований, а не энергию. */
    private fun completeTaskWithResearchTokens(): String {
        if (selectedMode != GameMode.TASKS) return ""
        game.tasksCompleted++
        val reward = game.taskTokenReward()
        game.addResearchTokens(reward)
        return if (isEnglish()) {
            " Task completed: +${NumberFormatter.format(reward, this)} Research Tokens."
        } else {
            " Задание выполнено: +${NumberFormatter.format(reward, this)} жетонов исследований."
        }
    }

    private fun handlePositiveResult(result: Double, formula: String) {
        val base = BigDecimal.valueOf(result)
            .setScale(0, RoundingMode.DOWN)
            .max(BigDecimal.ONE)

        val operationBonusPerSign = 1L + game.operationBonusLevel.toLong() + game.formulaResonanceLevel.toLong() * 2L
        val operationBonus = BigDecimal.valueOf(selectedOperations.size.toLong() * operationBonusPerSign)
        // Стартовый баланс усилен: базовая награда за положительную формулу
        // умножается на 10. Это ускоряет первые покупки, не меняя цены узлов.
        val achievementFormulaBonus = AchievementCatalog.formulaBonusPercent(
            unlockedIds = game.unlockedAchievementIds,
            result = result,
            formula = formula,
            operations = selectedOperations.map { it.token },
            cellCount = selectedCells.size
        )
        val totalFormulaRewardPercent = game.formulaRewardPercent + achievementFormulaBonus

        var reward = base.multiply(FIRST_STAGE_REWARD_BOOST)
            .multiply(BigDecimal.valueOf(game.multiplier))
            .multiply(BigDecimal.valueOf(totalFormulaRewardPercent))
            .divide(BigDecimal.valueOf(100L), 0, RoundingMode.DOWN)
            .add(operationBonus)

        // «Синергия клеток»: каждая клетка после второй дополнительно усиливает награду.
        val extraCells = (selectedCells.size - 2).coerceAtLeast(0)
        if (extraCells > 0 && game.cellSynergyLevel > 0) {
            val synergyPercent = 100L + game.cellSynergyLevel.toLong() * 8L * extraCells
            reward = reward.multiply(BigDecimal.valueOf(synergyPercent))
                .divide(BigDecimal.valueOf(100L), 0, RoundingMode.DOWN)
        }

        // Испытание «Короткое замыкание» навсегда усиливает награду за формулы,
        // содержащие математические операции. Применяется после базового бонуса,
        // чтобы +20% было заметно даже на ранних уровнях.
        if (game.operationTrialBonusPercent > 0L) {
            reward = reward.multiply(
                BigDecimal.valueOf(100L + game.operationTrialBonusPercent)
            ).divide(BigDecimal.valueOf(100L), 0, RoundingMode.DOWN)
        }

        // Постоянный бонус четвёртого испытания действует на формулы из 3+ клеток.
        if (selectedCells.size >= 3 && game.longFormulaTrialBonusPercent > 0L) {
            reward = reward.multiply(BigDecimal.valueOf(100L + game.longFormulaTrialBonusPercent))
                .divide(BigDecimal.valueOf(100L), 0, RoundingMode.DOWN)
        }
        // Временные штрафы испытаний применяются только пока испытание активно.
        when (activeMultiplicationTrialId) {
            0 -> reward = reward.multiply(BigDecimal("0.60")).setScale(0, RoundingMode.DOWN)
            5 -> reward = reward.multiply(BigDecimal("0.75")).setScale(0, RoundingMode.DOWN)
        }

        val taskMessage = completeTaskWithResearchTokens()
        game.addEarnedEnergy(reward)
        game.formulaCount++
        game.bestFormula = formula
        val bestRewardLong = reward.min(BigDecimal.valueOf(Long.MAX_VALUE)).toLong()
        if (bestRewardLong > game.bestReward) game.bestReward = bestRewardLong

        if (award("first_formula")) showAchievementToast("first_formula")
        checkFormulaAchievements(result, formula)
        if (game.totalEnergyEarned >= BigDecimal("1000") && award("thousand_energy")) showAchievementToast("thousand_energy")

        var message = if (isEnglish()) {
            "Formula result: ${formatResult(result)}. Earned ${NumberFormatter.format(reward, this)} energy."
        } else {
            "Результат формулы: ${formatResult(result)}. Получено энергии: ${NumberFormatter.format(reward, this)}."
        }

        message += taskMessage
        message += registerChallengeProgress()
        showFormulaResult(message)
        completeValidMove()
    }

    private fun registerChallengeProgress(): String {
        val trialId = activeMultiplicationTrialId ?: return ""
        val definition = MultiplicationTrialCatalog.find(trialId) ?: return ""
        trialFormulaCount++
        if (trialFormulaCount < definition.targetFormulas) {
            AppSettings.saveActiveMultiplicationTrial(
                this,
                trialId,
                trialSecondsLeft,
                trialFormulaCount
            )
            updateModeInfo()
            return if (isEnglish()) {
                " Trial progress: $trialFormulaCount/${definition.targetFormulas}."
            } else {
                " Прогресс испытания: $trialFormulaCount/${definition.targetFormulas}."
            }
        }

        game.markMultiplicationTrialCompleted(trialId)
        val tokenReward = game.trialTokenReward()
        game.addResearchTokens(tokenReward)
        activeMultiplicationTrialId = null
        trialFormulaCount = 0
        trialSecondsLeft = 0
        AppSettings.clearActiveMultiplicationTrial(this)
        selectedMode = GameMode.FREE
        AppSettings.setGameMode(this, GameMode.FREE.key)
        returnToTrialsAfterMove = true
        syncModeSelection()
        GameStorage.save(this, game)
        Toast.makeText(
            this,
            if (isEnglish()) "Trial completed: ${definition.titleEn}" else "Испытание пройдено: ${definition.titleRu}",
            Toast.LENGTH_LONG
        ).show()
        return if (isEnglish()) {
            " Trial completed! Permanent bonus: ${definition.buffEn} + ${NumberFormatter.format(tokenReward, this)} Research Tokens."
        } else {
            " Испытание пройдено! Постоянный бонус: ${definition.buffRu} Награда: +${NumberFormatter.format(tokenReward, this)} жетонов исследований."
        }
    }

    private fun validateMultiplicationTrialFormula(): Boolean {
        val trialId = activeMultiplicationTrialId ?: return true
        val definition = MultiplicationTrialCatalog.find(trialId) ?: return true
        val cells = selectedCells.mapNotNull { game.hexCells.getOrNull(it) }
        val valid = when (definition.rule) {
            MultiplicationTrialRule.NONE -> true
            MultiplicationTrialRule.EXACTLY_TWO_CELLS -> selectedCells.size == 2
            MultiplicationTrialRule.ONLY_DIGITS_UP_TO_THREE -> cells.size == selectedCells.size && cells.all { it.value <= 3 }
            MultiplicationTrialRule.AT_LEAST_FOUR_CELLS -> selectedCells.size >= 4
        }
        if (!valid) {
            showMessage(if (isEnglish()) definition.debuffEn else definition.debuffRu)
            return false
        }
        return true
    }

    private fun startMultiplicationTrial(trialId: Int) {
        val definition = MultiplicationTrialCatalog.find(trialId) ?: return
        val savedTrialId = AppSettings.activeMultiplicationTrialId(this)
        val isResume = activeMultiplicationTrialId == trialId && savedTrialId == trialId
        val nextTrialId = MultiplicationTrialCatalog.all.firstOrNull {
            !game.hasCompletedMultiplicationTrial(it.id)
        }?.id ?: -1

        if (game.multiplicationPrestiges < 1L || !game.multiplicationLabUnlocked) {
            showMessage(if (isEnglish()) {
                "Complete at least one Multiplication Prestige to unlock the trials."
            } else {
                "Чтобы открыть испытания, сначала выполни хотя бы один престиж умножения."
            })
            clearTrialAndReturn()
            return
        }
        if (game.hasCompletedMultiplicationTrial(trialId)) {
            showMessage(if (isEnglish()) "This trial is already completed and its permanent buff is active." else "Это испытание уже пройдено, его постоянный бонус действует.")
            clearTrialAndReturn()
            return
        }
        if (trialId != nextTrialId) {
            showMessage(if (isEnglish()) {
                "Complete the previous Multiplication Trial first. Trials must be completed in order."
            } else {
                "Сначала пройди предыдущее испытание умножения. Испытания выполняются строго по порядку."
            })
            clearTrialAndReturn()
            return
        }
        if (savedTrialId >= 0 && savedTrialId != trialId && !isResume) {
            showMessage(if (isEnglish()) "Another trial is already in progress. Resume it first." else "Уже начато другое испытание. Сначала продолжи его.")
            clearTrialAndReturn()
            return
        }

        activeMultiplicationTrialId = trialId
        if (isResume) {
            trialSecondsLeft = AppSettings.activeMultiplicationTrialSeconds(this)
                .takeIf { it > 0 } ?: game.trialDuration(definition.durationSeconds)
            trialFormulaCount = AppSettings.activeMultiplicationTrialFormulas(this)
        } else {
            trialSecondsLeft = game.trialDuration(definition.durationSeconds)
            trialFormulaCount = 0
        }
        selectedMode = GameMode.CHALLENGES
        AppSettings.setGameMode(this, GameMode.CHALLENGES.key)
        AppSettings.saveActiveMultiplicationTrial(this, trialId, trialSecondsLeft, trialFormulaCount)
        selectedCells.clear()
        selectedOperations.clear()
        pendingOperator = null
        syncModeSelection()
        updateUi()
        showMessage(
            (if (isEnglish()) definition.titleEn else definition.titleRu) + ": " +
                (if (isEnglish()) definition.debuffEn else definition.debuffRu)
        )
        GameStorage.save(this, game)
    }

    private fun clearTrialAndReturn() {
        activeMultiplicationTrialId = null
        trialSecondsLeft = 0
        trialFormulaCount = 0
        selectedMode = GameMode.FREE
        AppSettings.setGameMode(this, GameMode.FREE.key)
        AppSettings.clearActiveMultiplicationTrial(this)
        syncModeSelection()
        updateUi()
        GameStorage.save(this, game)
        if (!isFinishing) finish()
    }

    private fun failMultiplicationTrial() {
        val id = activeMultiplicationTrialId ?: return
        val definition = MultiplicationTrialCatalog.find(id)
        activeMultiplicationTrialId = null
        trialFormulaCount = 0
        trialSecondsLeft = 0
        AppSettings.clearActiveMultiplicationTrial(this)
        selectedMode = GameMode.FREE
        AppSettings.setGameMode(this, GameMode.FREE.key)
        syncModeSelection()
        showMessage(if (isEnglish()) {
            "Time is up. The trial was not completed; no Research Tokens or permanent bonus were awarded."
        } else {
            "Время вышло. Испытание не пройдено: жетоны исследований и постоянный бонус не начислены."
        } + (definition?.let { " ${if (isEnglish()) it.titleEn else it.titleRu}." } ?: ""))
        updateUi()
        GameStorage.save(this, game)
        Toast.makeText(
            this,
            if (isEnglish()) "Trial failed. You can try it again from the Multiplication Laboratory." else "Испытание не пройдено. Его можно повторить в лаборатории умножения.",
            Toast.LENGTH_LONG
        ).show()
        if (!isFinishing) finish()
    }

    private fun completeValidMove() {
        game.refillHexCells(selectedCells.toSet())
        cachedTaskTarget = null
        selectedCells.clear()
        selectedOperations.clear()
        pendingOperator = null
        updateUi()
        GameStorage.save(this, game)
        if (returnToTrialsAfterMove) {
            returnToTrialsAfterMove = false
            handler.removeCallbacks(tickTask)
            if (!isFinishing) finish()
        }
    }

    private fun checkFormulaAchievements(result: Double, formula: String) {
        val operations = selectedOperations.map { it.token }.toSet()
        val digits = formula.filter { it.isDigit() }
        if (digits.length >= 3 && digits == digits.reversed() && award("palindrome_formula")) showAchievementToast("palindrome_formula")
        if (digits.windowed(2).any { it[0] == it[1] } && award("double_digits")) showAchievementToast("double_digits")
        if (isPrimeInteger(result) && award("prime_result")) showAchievementToast("prime_result")
        if (isPerfectSquare(result) && award("perfect_square")) showAchievementToast("perfect_square")
        if (setOf('+', '-', '*', '/').all { it in operations } && award("all_operators")) showAchievementToast("all_operators")
        if (operations.count { it == '-' } >= 3 && award("minus_mania")) showAchievementToast("minus_mania")
        if (formula.length > 1 && abs(result - 1.0) < 1e-9 && award("exact_one")) showAchievementToast("exact_one")
        if ('*' in operations && award("multiplication")) showAchievementToast("multiplication")
        if ('/' in operations && award("division")) showAchievementToast("division")
        if (result >= 100.0 && award("big_result")) showAchievementToast("big_result")
    }

    private fun changeMode(mode: GameMode) {
        // CHALLENGES — внутренний режим запуска из экрана лаборатории.
        // На главном экране переключателя испытаний больше нет.
        if (mode == GameMode.CHALLENGES) return

        activeMultiplicationTrialId = null
        AppSettings.clearActiveMultiplicationTrial(this)
        selectedMode = mode
        AppSettings.setGameMode(this, mode.key)
        selectedCells.clear()
        selectedOperations.clear()
        pendingOperator = null
        trialSecondsLeft = 0
        trialFormulaCount = 0
        updateUi()
        showMessage(when (mode) {
            GameMode.FREE -> if (isEnglish()) "Free mode: build any valid formula." else "Свободный режим: собирай любые корректные формулы."
            GameMode.TASKS -> if (isEnglish()) "Task mode: reach the target using exactly three hexagons. Complete tasks to earn Research Tokens." else "Режим заданий: получи заданное число, используя ровно три клетки. За выполненные задания выдаются жетоны исследований."
            GameMode.CHALLENGES -> ""
        })
        syncModeSelection()
    }

    /**
     * Подбирает цель задания среди результатов, которые реально можно собрать
     * из трёх соседних клеток текущего поля с уже открытыми операциями.
     * Это не даёт стартовому заданию требовать, например, число 10,
     * когда игроку доступны только цифры 0/1 и вычитание.
     */
    private fun currentTaskTarget(): Int {
        cachedTaskTarget?.let { return it }
        val availableOperations = MathOperation.values().filter(::isOperationUnlocked)
        val possibleTargets = sortedSetOf<Int>()
        val cells = game.hexCells

        for (first in cells.indices) {
            for (second in cells.indices) {
                if (second == first || !HexBoardData.areAdjacent(cells[first], cells[second])) continue
                for (third in cells.indices) {
                    if (third == first || third == second) continue
                    if (!HexBoardData.areAdjacent(cells[second], cells[third])) continue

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

        return (possibleTargets.maxOrNull() ?: 0).also { cachedTaskTarget = it }
    }

    private fun syncModeSelection() {
        if (!::modeGroup.isInitialized) return
        syncingModeGroup = true
        if (selectedMode == GameMode.CHALLENGES) {
            // Во время испытания нельзя переключиться на свободный режим
            // и случайно отменить активный вызов.
            modeGroup.clearCheck()
            modeGroup.isEnabled = false
        } else {
            modeGroup.isEnabled = true
            val id = if (selectedMode == GameMode.TASKS) R.id.modeTasks else R.id.modeFree
            if (modeGroup.checkedRadioButtonId != id) modeGroup.check(id)
        }
        syncingModeGroup = false
    }

    private fun isOperationUnlocked(operation: MathOperation): Boolean = when (operation) {
        MathOperation.SUBTRACT -> true
        MathOperation.ADD -> game.additionUnlocked
        MathOperation.MULTIPLY -> game.additionUnlocked && game.multiplicationUnlocked
        MathOperation.DIVIDE -> game.additionUnlocked && game.multiplicationUnlocked && game.divisionUnlocked
        MathOperation.POWER -> game.additionUnlocked && game.multiplicationUnlocked && game.divisionUnlocked && game.powersUnlocked
        MathOperation.ROOT -> game.additionUnlocked && game.multiplicationUnlocked && game.divisionUnlocked && game.powersUnlocked && game.rootsUnlocked
    }

    private fun updateOperationButtons() {
        val buttons = listOf(
            R.id.operationMinus to MathOperation.SUBTRACT,
            R.id.operationPlus to MathOperation.ADD,
            R.id.operationMultiply to MathOperation.MULTIPLY,
            R.id.operationDivide to MathOperation.DIVIDE,
            R.id.operationPower to MathOperation.POWER,
            R.id.operationRoot to MathOperation.ROOT
        )
        buttons.forEach { (id, operation) ->
            val unlocked = isOperationUnlocked(operation)
            findViewById<TextView>(id).apply {
                // Знак центрируется как текст, без внутренних отступов Button.
                isEnabled = true
                alpha = if (unlocked) 1f else 0.42f
                text = when (operation) {
                    MathOperation.POWER -> "x²"
                    else -> operation.symbol
                }
                gravity = android.view.Gravity.CENTER
                textAlignment = View.TEXT_ALIGNMENT_CENTER
                // Keep Android font ascent/descent padding so symbols such as x²
                // are not clipped at the bottom on some device font renderers.
                includeFontPadding = true
                setPadding(0, 0, 0, 0)
                typeface = android.graphics.Typeface.create(
                    "sans-serif-medium",
                    android.graphics.Typeface.NORMAL
                )
                // Все символы операций используют одинаковый размер шрифта,
                // чтобы x² и √ не выглядели смещёнными относительно остальных.
                setTextSize(
                    android.util.TypedValue.COMPLEX_UNIT_SP,
                    22f
                )
                setTextColor(android.graphics.Color.WHITE)
                contentDescription = if (unlocked) {
                    "Операция ${operation.symbol} доступна"
                } else {
                    "Операция ${operation.symbol} заблокирована"
                }
            }
        }
    }

    private fun updateModeInfo() {
        when (selectedMode) {
            GameMode.FREE -> {
                // В свободном режиме дополнительная инструкция не нужна.
                modeInfoText.text = ""
                modeInfoText.visibility = View.GONE
            }
            GameMode.TASKS -> {
                val target = currentTaskTarget()
                modeInfoText.text = if (isEnglish()) {
                    "Target: $target · exactly 3 hexagons · task ${game.tasksCompleted + 1}"
                } else {
                    "Цель: $target · ровно 3 клетки · задание ${game.tasksCompleted + 1}"
                }
                modeInfoText.visibility = View.VISIBLE
            }
            GameMode.CHALLENGES -> {
                val trial = activeMultiplicationTrialId?.let(MultiplicationTrialCatalog::find)
                if (trial == null) {
                    modeInfoText.visibility = View.GONE
                } else {
                    modeInfoText.text = if (isEnglish()) {
                        "MULTIPLICATION TRIAL · ${trialFormulaCount}/${trial.targetFormulas} formulas · ${trialSecondsLeft}s"
                    } else {
                        "ИСПЫТАНИЕ УМНОЖЕНИЯ · ${trialFormulaCount}/${trial.targetFormulas} формул · ${trialSecondsLeft}с"
                    }
                    modeInfoText.visibility = View.VISIBLE
                }
            }
        }
    }

    private fun applyLanguage() {
        val en = isEnglish()
        findViewById<TextView>(R.id.titleText).text = if (en) "FORMULA GROWTH" else "ФОРМУЛА РОСТА"
        findViewById<TextView>(R.id.progressLabel).text = if (en) "ENERGY" else "ЭНЕРГИЯ"
        findViewById<TextView>(R.id.calculatorLabel).text = if (en) "BUILD A FORMULA" else "СОБЕРИ ФОРМУЛУ"
        findViewById<TextView>(R.id.instructionText).text = if (en) "CELL → SIGN → NEIGHBOUR" else "КЛЕТКА → ЗНАК → СОСЕДНЯЯ КЛЕТКА"
        findViewById<TextView>(R.id.operationLabel).text = if (en) "CHOOSE AN OPERATION" else "ВЫБЕРИ ОПЕРАЦИЮ"
        findViewById<TextView>(R.id.tabSettingsLabel).text = if (en) "Settings" else "Настройки"
        findViewById<TextView>(R.id.tabTreeLabel).text = if (en) "Tree" else "Дерево"
        findViewById<TextView>(R.id.tabAchievementsLabel).text = if (en) "Awards" else "Достижения"
        findViewById<TextView>(R.id.tabMoreLabel).text = if (en) "Labs" else "Лаборатории"
        findViewById<TextView>(R.id.tabHelpLabel).text = if (en) "Help" else "Помощь"
        findViewById<TextView>(R.id.messageLabel).text = when {
            currentMessageIsFormulaResult && en -> "FORMULA RESULT"
            currentMessageIsFormulaResult -> "РЕЗУЛЬТАТ ФОРМУЛЫ"
            en -> "MESSAGE"
            else -> "СООБЩЕНИЕ"
        }
        findViewById<Button>(R.id.buttonClear).text = if (en) "Clear" else "Очистить"
        findViewById<Button>(R.id.buttonUndo).text = if (en) "Undo" else "Отменить"
        findViewById<Button>(R.id.buttonCalculate).text = if (en) "RUN FORMULA" else "ЗАПУСТИТЬ"
        findViewById<android.widget.RadioButton>(R.id.modeFree).text = if (en) "Free" else "Свободный"
        findViewById<android.widget.RadioButton>(R.id.modeTasks).text = if (en) "Tasks" else "Задания"
        updateSelectionUi()
        updateModeInfo()
    }

    private fun showTutorialIfNeeded() {
        if (!::game.isInitialized || isFinishing || isDestroyed) return
        if (AppSettings.hasSeenTutorial(this) || tutorialDialog?.isShowing == true) return

        val en = isEnglish()
        tutorialDialog = AlertDialog.Builder(this)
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
                AppSettings.setTutorialSeen(this, true)
                tutorialDialog = null
            }
            .setNeutralButton(if (en) "FULL HELP" else "ПОЛНАЯ ПОМОЩЬ") { _, _ ->
                AppSettings.setTutorialSeen(this, true)
                tutorialDialog = null
                startActivity(Intent(this, HelpActivity::class.java))
            }
            .setCancelable(false)
            .create()
            .also { it.show() }
    }

    private fun applyOfflineProgress() {
        val result = GameStorage.applyOfflineProgress(this, game)
        if (result.energyGained > BigDecimal.ZERO || result.multipliersGained > BigDecimal.ZERO) {
            showMessage(
                if (isEnglish()) {
                    "While you were away (${result.elapsedSeconds} sec), your generators kept working."
                } else {
                    "Пока тебя не было (${result.elapsedSeconds} сек.), генераторы продолжали работать."
                }
            )
        }
    }

    private fun updateUi() {
        if (!::game.isInitialized) return
        val energy = NumberFormatter.format(game.energy, this)
        val displayedPassiveRate = if (activeMultiplicationTrialId == 1) 0L else game.passiveIncomePerSecond
        val passive = NumberFormatter.format(BigDecimal.valueOf(displayedPassiveRate), this)
        val multipliers = NumberFormatter.format(game.multipliers, this)
        val rate = NumberFormatter.format(game.multipliersPerSecond, this)
        val best = NumberFormatter.format(BigDecimal.valueOf(game.bestReward), this)

        // На главном экране оставляем только ресурсы, скорость и краткий статус поля.
        statsText.text = energy
        val secondaryParts = mutableListOf<String>()
        secondaryParts += if (isEnglish()) "+$passive/sec" else "+$passive/сек"
        secondaryParts += "×${game.multiplier}"
        if (game.multipliers > BigDecimal.ZERO) {
            secondaryParts += if (isEnglish()) "$multipliers multipliers" else "$multipliers множ."
        }
        if (game.multipliersPerSecond > BigDecimal.ZERO) {
            secondaryParts += if (isEnglish()) "+$rate multipliers/sec" else "+$rate множ./сек"
        }
        if (game.researchTokens > BigDecimal.ZERO) {
            val tokens = NumberFormatter.format(game.researchTokens, this)
            secondaryParts += if (isEnglish()) "◆ $tokens tokens" else "◆ $tokens жетонов"
        }
        passiveText.text = secondaryParts.joinToString("  ·  ")

        bestText.text = if (isEnglish()) "Best formula: ${game.bestFormula} · Reward: $best" else "Лучшая формула: ${game.bestFormula} · Награда: $best"
        subtitleText.text = if (isEnglish()) {
            "${game.hexCells.size} hexagons · digits 0–${game.maxUnlockedDigit}"
        } else {
            "${game.hexCells.size} клеток · цифры 0–${game.maxUnlockedDigit}"
        }
        updateOperationButtons()
        updateModeInfo()
        updateSelectionUi()
    }

    private fun handlePrimeAndSquareAchievements(result: Double) {
        if (isPrimeInteger(result) && award("prime_result")) showAchievementToast("prime_result")
        if (isPerfectSquare(result) && award("perfect_square")) showAchievementToast("perfect_square")
    }

    private fun checkPrimeAndSquare(result: Double, formula: String) {
        val operations = selectedOperations.map { it.token }.toSet()
        val digits = formula.filter { it.isDigit() }
        if (digits.length >= 3 && digits == digits.reversed() && award("palindrome_formula")) showAchievementToast("palindrome_formula")
        if (digits.windowed(2).any { it[0] == it[1] } && award("double_digits")) showAchievementToast("double_digits")
        handlePrimeAndSquareAchievements(result)
        if (setOf('+', '-', '*', '/').all { it in operations } && award("all_operators")) showAchievementToast("all_operators")
        if (operations.count { it == '-' } >= 3 && award("minus_mania")) showAchievementToast("minus_mania")
        if (formula.length > 1 && abs(result - 1.0) < 1e-9 && award("exact_one")) showAchievementToast("exact_one")
        if ('*' in operations && award("multiplication")) showAchievementToast("multiplication")
        if ('/' in operations && award("division")) showAchievementToast("division")
        if (result >= 100.0 && award("big_result")) showAchievementToast("big_result")
    }

    private fun isPrimeInteger(value: Double): Boolean {
        if (value % 1.0 != 0.0 || value < 2.0 || value > 1_000_000.0) return false
        val number = value.toLong()
        var divisor = 2L
        while (divisor * divisor <= number) {
            if (number % divisor == 0L) return false
            divisor++
        }
        return true
    }

    private fun isPerfectSquare(value: Double): Boolean {
        if (value % 1.0 != 0.0 || value <= 1.0 || value > 1_000_000_000_000.0) return false
        val root = sqrt(value).roundToLong()
        return root * root == value.toLong()
    }

    private fun award(id: String): Boolean {
        val unlockedNow = GameStorage.unlockAchievement(this, id)
        if (unlockedNow) {
            // Подхватываем новый ID сразу, чтобы бонус начал действовать без перезапуска.
            game.unlockedAchievementIds = GameStorage.unlockedAchievements(this).toSet()
            GameStorage.save(this, game)
        }
        return unlockedNow
    }

    private fun showAchievementToast(id: String) {
        val item = AchievementCatalog.find(id) ?: return
        val title = if (isEnglish()) item.titleEn else item.titleRu
        val reward = if (isEnglish()) item.rewardEn else item.rewardRu
        Toast.makeText(
            this,
            if (isEnglish()) {
                "Achievement unlocked: ${item.emoji} $title\nReward: $reward"
            } else {
                "Достижение получено: ${item.emoji} $title\nНаграда: $reward"
            },
            Toast.LENGTH_LONG
        ).show()
    }

    private fun showMessage(text: String) {
        currentMessageIsFormulaResult = false
        findViewById<TextView>(R.id.messageLabel).text =
            if (isEnglish()) "MESSAGE" else "СООБЩЕНИЕ"
        messageText.text = text
        messageText.visibility = View.VISIBLE
        findViewById<View>(R.id.messageLabel).visibility = View.VISIBLE
        findViewById<View>(R.id.messageCard).visibility = View.VISIBLE
    }

    private fun showFormulaResult(text: String) {
        currentMessageIsFormulaResult = true
        findViewById<TextView>(R.id.messageLabel).text =
            if (isEnglish()) "FORMULA RESULT" else "РЕЗУЛЬТАТ ФОРМУЛЫ"
        messageText.text = text
        messageText.visibility = View.VISIBLE
        findViewById<View>(R.id.messageLabel).visibility = View.VISIBLE
        findViewById<View>(R.id.messageCard).visibility = View.VISIBLE
    }

    private fun formatResult(value: Double): String {
        if (!value.isFinite()) return value.toString()
        return NumberFormatter.format(BigDecimal.valueOf(value), this)
    }

    private fun isEnglish() = AppSettings.isEnglish(this)

    companion object {
        private val FIRST_STAGE_REWARD_BOOST = BigDecimal("10")
        const val EXTRA_MULTIPLICATION_TRIAL_ID = "extra_multiplication_trial_id"

    }
}
