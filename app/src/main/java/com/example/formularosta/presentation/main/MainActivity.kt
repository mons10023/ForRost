package com.example.formularosta.presentation.main

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.RadioGroup
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.example.formularosta.FormulaRostaApp
import com.example.formularosta.R
import com.example.formularosta.domain.model.GameState
import com.example.formularosta.domain.model.MathOperation
import com.example.formularosta.domain.repository.AchievementsRepository
import com.example.formularosta.domain.repository.GameRepository
import com.example.formularosta.domain.repository.SettingsRepository
import com.example.formularosta.presentation.achievements.AchievementsActivity
import com.example.formularosta.presentation.help.HelpActivity
import com.example.formularosta.presentation.laboratories.LaboratoriesActivity
import com.example.formularosta.presentation.settings.SettingsActivity
import com.example.formularosta.presentation.tree.TreeActivity
import com.example.formularosta.presentation.widget.HexBoardView
import java.math.BigDecimal

class MainActivity : AppCompatActivity() {

    internal val handler = Handler(Looper.getMainLooper())
    internal lateinit var game: GameState
    internal lateinit var statsText: TextView
    internal lateinit var passiveText: TextView
    internal lateinit var bestText: TextView
    internal lateinit var subtitleText: TextView
    internal lateinit var expressionText: TextView
    internal lateinit var messageText: TextView
    internal var currentMessageIsFormulaResult: Boolean = true
    internal lateinit var modeInfoText: TextView
    internal lateinit var hexGridView: HexBoardView
    internal lateinit var modeGroup: RadioGroup

    internal var syncingModeGroup = false
    internal var returnToTrialsAfterMove = false

    internal val selectedCells = mutableListOf<Int>()
    internal val selectedOperations = mutableListOf<MathOperation>()
    internal var pendingOperator: MathOperation? = null
    internal var selectedMode = GameMode.FREE
    internal var activeMultiplicationTrialId: Int? = null
    internal var trialSecondsLeft = 0
    internal var trialFormulaCount = 0
    internal var cachedTaskTarget: Int? = null
    internal var lastTickTime = 0L
    internal var tutorialDialog: AlertDialog? = null

    internal lateinit var ui: MainUiRenderer
    internal lateinit var gameController: MainGameController
    internal lateinit var trialController: MultiplicationTrialController

    internal fun isGameInitialized(): Boolean = ::game.isInitialized
    internal fun isModeGroupInitialized(): Boolean = ::modeGroup.isInitialized

    internal val gameRepository: GameRepository
        get() = (application as FormulaRostaApp).container.gameRepository
    internal val settingsRepository: SettingsRepository
        get() = (application as FormulaRostaApp).container.settingsRepository
    internal val achievementsRepository: AchievementsRepository
        get() = (application as FormulaRostaApp).container.achievementsRepository

    internal val tickTask = object : Runnable {
        override fun run() {
            gameController.onTick()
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

        game = gameRepository.load()
        game.ensureHexBoard()
        selectedMode = GameMode.fromKey(settingsRepository.gameMode())
        ui = MainUiRenderer(this)
        gameController = MainGameController(this)
        trialController = MultiplicationTrialController(this)
        bindViews()
        applyOfflineProgress()
        ui.applyLanguage()
        ui.updateUi()
        gameRepository.save(game)
    }

    override fun onResume() {
        super.onResume()
        if (::game.isInitialized) {
            game = gameRepository.load()
            game.ensureHexBoard()
            // Дерево может расширить поле, поэтому сбрасываем временный путь,
            // чтобы его индексы не указывали на другие клетки новой сетки.
            selectedCells.clear()
            selectedOperations.clear()
            pendingOperator = null
            cachedTaskTarget = null
            applyOfflineProgress()
            selectedMode = GameMode.fromKey(settingsRepository.gameMode())
            trialController.restoreFromSettings()
            processMultiplicationTrialIntent()
            ui.syncModeSelection()
            ui.applyLanguage()
            ui.updateUi()
        }
        window.decorView.post { ui.showTutorialIfNeeded() }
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
        trialController.startMultiplicationTrial(requestedId)
    }

    override fun onPause() {
        handler.removeCallbacks(tickTask)
        if (::game.isInitialized) gameRepository.save(game)
        activeMultiplicationTrialId?.let { trialId ->
            settingsRepository.saveActiveMultiplicationTrial(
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

        hexGridView.onCellClick = gameController::onHexCellTapped

        bindOperationButton(R.id.operationMinus, MathOperation.SUBTRACT)
        bindOperationButton(R.id.operationPlus, MathOperation.ADD)
        bindOperationButton(R.id.operationMultiply, MathOperation.MULTIPLY)
        bindOperationButton(R.id.operationDivide, MathOperation.DIVIDE)
        bindOperationButton(R.id.operationPower, MathOperation.POWER)
        bindOperationButton(R.id.operationRoot, MathOperation.ROOT)

        findViewById<Button>(R.id.buttonUndo).setOnClickListener { gameController.undoLastStep() }
        findViewById<Button>(R.id.buttonClear).setOnClickListener { gameController.clearFormula() }
        findViewById<Button>(R.id.buttonCalculate).setOnClickListener { gameController.runFormula() }

        modeGroup.setOnCheckedChangeListener { _, checkedId ->
            if (syncingModeGroup || selectedMode == GameMode.CHALLENGES) return@setOnCheckedChangeListener
            val mode = if (checkedId == R.id.modeTasks) GameMode.TASKS else GameMode.FREE
            if (mode != selectedMode) gameController.changeMode(mode)
        }
        ui.syncModeSelection()

        findViewById<View>(R.id.tabSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        findViewById<View>(R.id.tabTree).setOnClickListener {
            startActivity(
                Intent(this, TreeActivity::class.java)
                    .putExtra(TreeActivity.EXTRA_SECTION, TreeActivity.SECTION_FIRST_STAGE)
            )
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
        findViewById<TextView>(id).setOnClickListener { gameController.chooseOperation(operation) }
    }

    private fun applyOfflineProgress() {
        val result = gameRepository.applyOfflineProgress(game)
        if (result.energyGained > BigDecimal.ZERO || result.multipliersGained > BigDecimal.ZERO) {
            ui.showMessage(
                if (settingsRepository.isEnglish()) {
                    "While you were away (${result.elapsedSeconds} sec), your generators kept working."
                } else {
                    "Пока тебя не было (${result.elapsedSeconds} сек.), генераторы продолжали работать."
                }
            )
        }
    }

    companion object {
        const val EXTRA_MULTIPLICATION_TRIAL_ID = "extra_multiplication_trial_id"
    }
}
