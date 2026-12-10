package com.example.formularosta.presentation.laboratories

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.formularosta.FormulaRostaApp
import com.example.formularosta.R
import com.example.formularosta.core.format.NumberFormatter
import com.example.formularosta.domain.model.GameState
import com.example.formularosta.domain.repository.GameRepository
import com.example.formularosta.domain.repository.SettingsRepository
import com.example.formularosta.presentation.common.PassiveProductionTicker
import com.example.formularosta.presentation.laboratory.LaboratoryActivity

class LaboratoriesActivity : Activity() {

    private lateinit var cards: LinearLayout
    private lateinit var energyText: TextView
    private lateinit var game: GameState
    private var productionTicker: PassiveProductionTicker? = null

    private val gameRepository: GameRepository
        get() = (application as FormulaRostaApp).container.gameRepository
    private val settingsRepository: SettingsRepository
        get() = (application as FormulaRostaApp).container.settingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_laboratories)
        val labsRoot = findViewById<android.view.View>(R.id.labsRoot)
        val labsLeft = labsRoot.paddingLeft
        val labsTop = labsRoot.paddingTop
        val labsRight = labsRoot.paddingRight
        val labsBottom = labsRoot.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(labsRoot) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                labsLeft + bars.left,
                labsTop + bars.top,
                labsRight + bars.right,
                labsBottom + bars.bottom
            )
            insets
        }
        cards = findViewById(R.id.labsCardsContainer)
        energyText = findViewById(R.id.labsEnergyText)
        findViewById<Button>(R.id.labsBackButton).setOnClickListener { finish() }
        game = gameRepository.load()
        applyLanguage()
    }

    override fun onResume() {
        super.onResume()
        if (::cards.isInitialized) {
            game = gameRepository.load()
            gameRepository.applyOfflineProgress(game)
            applyLanguage()
            productionTicker?.stop(saveProgress = false)
            productionTicker = PassiveProductionTicker(
                gameRepository = gameRepository,
                settingsRepository = settingsRepository,
                currentGame = { game },
                onProductionUpdated = { updateEnergyText() }
            ).also { it.start() }
        }
    }

    override fun onPause() {
        productionTicker?.stop(saveProgress = true)
        productionTicker = null
        super.onPause()
    }

    private fun updateEnergyText() {
        if (!::energyText.isInitialized || !::game.isInitialized) return
        val en = isEnglish()
        energyText.text = if (en) "Energy: ${format(game.energy)}" else "Энергия: ${format(game.energy)}"
    }

    private fun applyLanguage() {
        val en = isEnglish()
        findViewById<TextView>(R.id.labsTitle).text = if (en) "LABORATORIES" else "ЛАБОРАТОРИИ"
        updateEnergyText()
        findViewById<Button>(R.id.labsBackButton).text = if (en) "BACK TO GAME" else "НАЗАД К ИГРЕ"
        cards.removeAllViews()

        addLabCard(
            title = if (en) "Multiplication Laboratory" else "Лаборатория умножения",
            description = if (en) "Reach ${GameState.PRESTIGE_ENERGY_LABEL} energy and perform a prestige to receive multipliers. The first prestige opens the laboratory permanently." else "Накопи ${GameState.PRESTIGE_ENERGY_LABEL} энергии и выполни престиж, чтобы получить множители. Первый престиж навсегда откроет лабораторию.",
            accent = Color.rgb(240, 56, 255),
            status = if (game.multiplicationLabUnlocked) {
                if (en) "UNLOCKED · PRESTIGES: ${game.multiplicationPrestiges}" else "ОТКРЫТА · ПРЕСТИЖЕЙ: ${game.multiplicationPrestiges}"
            } else if (game.energy >= GameState.PRESTIGE_ENERGY_COST) {
                if (en) "READY TO START" else "ГОТОВА К ЗАПУСКУ"
            } else {
                if (en) "LOCKED · NEED MORE ENERGY" else "ЗАКРЫТА · НУЖНО БОЛЬШЕ ЭНЕРГИИ"
            },
            buttonText = if (en) "OPEN LABORATORY" else "ОТКРЫТЬ ЛАБОРАТОРИЮ",
            enabled = true,
            onClick = { openLab("multiplication") }
        )

        addLabCard(
            title = if (en) "Division Laboratory" else "Лаборатория деления",
            description = if (en) "A future research branch for division, precision and automatic multiplier production." else "Будущая ветвь исследований деления, точности и автоматического производства множителей.",
            accent = Color.rgb(53, 200, 255),
            status = if (en) "COMING LATER" else "БУДЕТ ДОБАВЛЕНА ПОЗЖЕ",
            buttonText = if (en) "LOCKED" else "ЗАКРЫТО",
            enabled = false,
            onClick = {}
        )

        addLabCard(
            title = if (en) "Power Laboratory" else "Лаборатория степеней",
            description = if (en) "A future branch for exponentiation and power cores." else "Будущая ветвь развития возведения в степень и ядер степени.",
            accent = Color.rgb(173, 140, 255),
            status = if (en) "COMING LATER" else "БУДЕТ ДОБАВЛЕНА ПОЗЖЕ",
            buttonText = if (en) "LOCKED" else "ЗАКРЫТО",
            enabled = false,
            onClick = {}
        )

        addLabCard(
            title = if (en) "Roots Laboratory" else "Лаборатория корней",
            description = if (en) "A future branch for roots and root fragments." else "Будущая ветвь развития извлечения корней и осколков корня.",
            accent = Color.rgb(84, 221, 163),
            status = if (en) "COMING LATER" else "БУДЕТ ДОБАВЛЕНА ПОЗЖЕ",
            buttonText = if (en) "LOCKED" else "ЗАКРЫТО",
            enabled = false,
            onClick = {}
        )
    }

    private fun addLabCard(
        title: String,
        description: String,
        accent: Int,
        status: String,
        buttonText: String,
        enabled: Boolean,
        onClick: () -> Unit
    ) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(15), dp(16), dp(14))
            background = GradientDrawable().apply {
                setColor(Color.rgb(27, 36, 82))
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), accent)
            }
        }
        val titleView = TextView(this).apply {
            text = title
            setTextColor(Color.WHITE)
            textSize = 17f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        val statusView = TextView(this).apply {
            text = status
            setTextColor(accent)
            textSize = 10f
            setPadding(0, dp(5), 0, dp(7))
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        val descView = TextView(this).apply {
            text = description
            setTextColor(Color.rgb(217, 221, 245))
            textSize = 12f
        }
        val button = Button(this).apply {
            text = buttonText
            isEnabled = enabled
            alpha = if (enabled) 1f else 0.55f
            setOnClickListener { onClick() }
        }
        card.addView(titleView)
        card.addView(statusView)
        card.addView(descView)
        card.addView(button, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)).apply {
            topMargin = dp(10)
        })
        cards.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(12)
        })
    }

    private fun openLab(id: String) {
        startActivity(Intent(this, LaboratoryActivity::class.java).putExtra(LaboratoryActivity.EXTRA_LAB_ID, id))
    }

    private fun format(value: java.math.BigDecimal): String = NumberFormatter.format(value, this)
    private fun isEnglish(): Boolean = settingsRepository.isEnglish()
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
