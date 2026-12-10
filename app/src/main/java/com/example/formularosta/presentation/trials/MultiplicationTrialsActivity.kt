package com.example.formularosta.presentation.trials

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.formularosta.FormulaRostaApp
import com.example.formularosta.R
import com.example.formularosta.core.format.NumberFormatter
import com.example.formularosta.domain.catalog.MultiplicationTrialCatalog
import com.example.formularosta.domain.economy.completedMultiplicationTrialsCount
import com.example.formularosta.domain.economy.trialDuration
import com.example.formularosta.domain.economy.trialTokenReward
import com.example.formularosta.domain.model.GameState
import com.example.formularosta.domain.model.MultiplicationTrialDefinition
import com.example.formularosta.domain.repository.GameRepository
import com.example.formularosta.domain.repository.SettingsRepository
import com.example.formularosta.presentation.common.PassiveProductionTicker
import com.example.formularosta.presentation.main.MainActivity
import java.math.BigDecimal

/** Отдельный экран шести последовательных испытаний лаборатории умножения. */
class MultiplicationTrialsActivity : Activity() {

    private lateinit var cardsContainer: LinearLayout
    private lateinit var progressText: TextView
    private lateinit var requirementText: TextView
    private lateinit var game: GameState
    private var productionTicker: PassiveProductionTicker? = null

    private val gameRepository: GameRepository
        get() = (application as FormulaRostaApp).container.gameRepository
    private val settingsRepository: SettingsRepository
        get() = (application as FormulaRostaApp).container.settingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_multiplication_trials)

        val root = findViewById<View>(R.id.trialsRoot)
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

        cardsContainer = findViewById(R.id.trialsCardsContainer)
        progressText = findViewById(R.id.trialsProgressText)
        requirementText = findViewById(R.id.trialsRequirementText)
        findViewById<Button>(R.id.trialsBackButton).setOnClickListener { finish() }

        game = gameRepository.load()
        refresh()
    }

    override fun onResume() {
        super.onResume()
        if (::cardsContainer.isInitialized) {
            game = gameRepository.load()
            gameRepository.applyOfflineProgress(game)
            refresh()
            productionTicker?.stop(saveProgress = false)
            productionTicker = PassiveProductionTicker(
                gameRepository = gameRepository,
                settingsRepository = settingsRepository,
                currentGame = { game },
                onProductionUpdated = { refreshHeaderOnly() }
            ).also { it.start() }
        }
    }

    override fun onPause() {
        productionTicker?.stop(saveProgress = true)
        productionTicker = null
        super.onPause()
    }

    private fun refreshHeaderOnly() {
        if (!::game.isInitialized) return
        val en = isEnglish()
        val multiplierText = format(game.multipliers)
        progressText.text = if (en) {
            "COMPLETED ${game.completedMultiplicationTrialsCount}/6  ·  Multipliers: $multiplierText"
        } else {
            "ПРОЙДЕНО ${game.completedMultiplicationTrialsCount}/6  ·  Множители: $multiplierText"
        }
    }

    private fun refresh() {
        val en = isEnglish()
        findViewById<TextView>(R.id.trialsTitle).text = if (en) {
            "MULTIPLICATION TRIALS"
        } else {
            "ИСПЫТАНИЯ УМНОЖЕНИЯ"
        }
        refreshHeaderOnly()

        val hasPrestige = game.multiplicationPrestiges > 0L && game.multiplicationLabUnlocked
        val activeTrialId = settingsRepository.activeMultiplicationTrialId()
        val nextTrialId = MultiplicationTrialCatalog.all.firstOrNull {
            !game.hasCompletedMultiplicationTrial(it.id)
        }?.id ?: -1

        requirementText.text = when {
            !hasPrestige -> if (en) {
                "Requirement: complete at least one Multiplication Prestige."
            } else {
                "Требование: сначала выполни хотя бы один престиж умножения."
            }
            activeTrialId >= 0 -> if (en) {
                "A trial is in progress. You can continue it; the timer is paused while this list is open."
            } else {
                "Испытание уже начато. Его можно продолжить; пока открыт этот список, таймер приостановлен."
            }
            nextTrialId == -1 -> if (en) {
                "All six trials are complete. All permanent bonuses are active."
            } else {
                "Все шесть испытаний пройдены. Все постоянные бонусы активны."
            }
            else -> if (en) {
                "Trials must be completed in order. Only the next trial is available."
            } else {
                "Испытания выполняются по порядку. Доступно только следующее испытание."
            }
        }

        cardsContainer.removeAllViews()
        MultiplicationTrialCatalog.all.forEach { trial ->
            val completed = game.hasCompletedMultiplicationTrial(trial.id)
            val isCurrent = trial.id == nextTrialId
            val isActive = trial.id == activeTrialId
            val gateOpen = hasPrestige
            val canStart = gateOpen && isCurrent && (activeTrialId == -1 || isActive)
            addTrialCard(
                trial = trial,
                completed = completed,
                isCurrent = isCurrent,
                isActive = isActive,
                canStart = canStart
            )
        }
    }

    private fun addTrialCard(
        trial: MultiplicationTrialDefinition,
        completed: Boolean,
        isCurrent: Boolean,
        isActive: Boolean,
        canStart: Boolean
    ) {
        val en = isEnglish()
        val accent = when {
            completed -> Color.rgb(84, 221, 163)
            isCurrent -> Color.rgb(240, 56, 255)
            else -> Color.rgb(91, 103, 145)
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(15), dp(14), dp(15), dp(14))
            background = GradientDrawable().apply {
                setColor(Color.rgb(27, 36, 82))
                cornerRadius = dp(17).toFloat()
                setStroke(dp(1), accent)
            }
        }

        val heading = TextView(this).apply {
            text = "${trial.id + 1}. ${if (en) trial.titleEn else trial.titleRu}"
            setTextColor(Color.WHITE)
            textSize = 16f
            setTypeface(typeface, Typeface.BOLD)
        }
        card.addView(heading)

        val stateLabel = TextView(this).apply {
            text = when {
                completed -> if (en) "COMPLETED · PERMANENT BONUS ACTIVE" else "ПРОЙДЕНО · ПОСТОЯННЫЙ БОНУС АКТИВЕН"
                isActive -> if (en) "IN PROGRESS · ${settingsRepository.activeMultiplicationTrialFormulas()}/${trial.targetFormulas}" else "В ПРОЦЕССЕ · ${settingsRepository.activeMultiplicationTrialFormulas()}/${trial.targetFormulas}"
                isCurrent -> if (en) "NEXT TRIAL" else "СЛЕДУЮЩЕЕ ИСПЫТАНИЕ"
                else -> if (en) "LOCKED · COMPLETE THE PREVIOUS TRIAL" else "ЗАКРЫТО · СНАЧАЛА ПРЕДЫДУЩЕЕ ИСПЫТАНИЕ"
            }
            setTextColor(accent)
            textSize = 10f
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(5), 0, dp(9))
        }
        card.addView(stateLabel)

        addSection(card, if (en) "TEMPORARY DEBUFF" else "ВРЕМЕННОЕ ОСЛАБЛЕНИЕ",
            if (en) trial.debuffEn else trial.debuffRu)
        addSection(card, if (en) "OBJECTIVE" else "ЦЕЛЬ",
            if (en) trial.objectiveEn else trial.objectiveRu)
        addSection(card, if (en) "PERMANENT REWARD" else "ПОСТОЯННАЯ НАГРАДА",
            if (en) trial.buffEn else trial.buffRu)

        val tokenReward = game.trialTokenReward()
        val rewardText = TextView(this).apply {
            text = if (en) {
                "First completion: +${format(tokenReward)} Research Tokens · ${game.trialDuration(trial.durationSeconds)} sec"
            } else {
                "За первое прохождение: +${format(tokenReward)} жетонов исследований · ${game.trialDuration(trial.durationSeconds)} сек."
            }
            setTextColor(Color.rgb(174, 180, 212))
            textSize = 11f
            setPadding(0, dp(8), 0, dp(4))
        }
        card.addView(rewardText)

        val action = Button(this).apply {
            text = when {
                completed -> if (en) "COMPLETED" else "ПРОЙДЕНО"
                isActive -> if (en) "CONTINUE TRIAL" else "ПРОДОЛЖИТЬ ИСПЫТАНИЕ"
                canStart -> if (en) "START TRIAL" else "НАЧАТЬ ИСПЫТАНИЕ"
                else -> if (en) "LOCKED" else "ЗАКРЫТО"
            }
            isEnabled = !completed && canStart
            alpha = if (isEnabled) 1f else 0.55f
            isAllCaps = false
            setOnClickListener {
                if (isActive) {
                    launchTrial(trial.id)
                } else {
                    confirmStartTrial(trial)
                }
            }
        }
        card.addView(action, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(46)
        ).apply { topMargin = dp(9) })

        cardsContainer.addView(card, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(12) })
    }

    private fun addSection(parent: LinearLayout, label: String, text: String) {
        val heading = TextView(this).apply {
            this.text = label
            setTextColor(Color.rgb(240, 190, 110))
            textSize = 10f
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(7), 0, dp(2))
        }
        val body = TextView(this).apply {
            this.text = text
            setTextColor(Color.rgb(217, 221, 245))
            textSize = 12f
        }
        parent.addView(heading)
        parent.addView(body)
    }

    private fun confirmStartTrial(trial: MultiplicationTrialDefinition) {
        val en = isEnglish()
        val message = if (en) {
            "DEBUFF\n${trial.debuffEn}\n\nOBJECTIVE\n${trial.objectiveEn}\n\nPERMANENT BONUS\n${trial.buffEn}\n\nTime: ${game.trialDuration(trial.durationSeconds)} sec."
        } else {
            "ОСЛАБЛЕНИЕ\n${trial.debuffRu}\n\nЦЕЛЬ\n${trial.objectiveRu}\n\nПОСТОЯННЫЙ БОНУС\n${trial.buffRu}\n\nВремя: ${game.trialDuration(trial.durationSeconds)} сек."
        }
        AlertDialog.Builder(this)
            .setTitle(if (en) trial.titleEn else trial.titleRu)
            .setMessage(message)
            .setNegativeButton(if (en) "CANCEL" else "ОТМЕНА", null)
            .setPositiveButton(if (en) "START" else "НАЧАТЬ") { _, _ -> launchTrial(trial.id) }
            .show()
    }

    private fun launchTrial(trialId: Int) {
        startActivity(
            Intent(this, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_MULTIPLICATION_TRIAL_ID, trialId)
        )
    }

    private fun format(value: BigDecimal): String = NumberFormatter.format(value, this)
    private fun isEnglish(): Boolean = settingsRepository.isEnglish()
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
