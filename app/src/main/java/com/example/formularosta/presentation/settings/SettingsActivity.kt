package com.example.formularosta.presentation.settings

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import android.content.Intent
import com.example.formularosta.FormulaRostaApp
import com.example.formularosta.R
import com.example.formularosta.core.format.NumberFormatMode
import com.example.formularosta.core.format.NumberFormatSettings
import com.example.formularosta.domain.repository.GameRepository
import com.example.formularosta.domain.repository.SettingsRepository

class SettingsActivity : Activity() {
    private lateinit var resetButton: Button
    private lateinit var resetStatus: TextView
    private lateinit var languageStatus: TextView
    private var resetTapCount = 0
    private val handler = Handler(Looper.getMainLooper())
    private val resetTimeout = Runnable { resetTapCount = 0; updateResetButton() }

    private val gameRepository: GameRepository by lazy {
        (application as FormulaRostaApp).container.gameRepository
    }
    private val settings: SettingsRepository by lazy {
        (application as FormulaRostaApp).container.settingsRepository
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        findViewById<Button>(
            R.id.openNumberFormatButton
        ).setOnClickListener {
            startActivity(
                Intent(this, NumberFormatActivity::class.java)
            )
        }
        val settingsRoot = findViewById<android.view.View>(R.id.settingsRoot)
        val settingsLeft = settingsRoot.paddingLeft
        val settingsTop = settingsRoot.paddingTop
        val settingsRight = settingsRoot.paddingRight
        val settingsBottom = settingsRoot.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(settingsRoot) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                settingsLeft + bars.left,
                settingsTop + bars.top,
                settingsRight + bars.right,
                settingsBottom + bars.bottom
            )
            insets
        }

        resetButton = findViewById(R.id.btnResetSaveSettings)
        resetStatus = findViewById(R.id.resetStatusText)
        languageStatus = findViewById(R.id.languageStatusText)

        findViewById<Button>(R.id.btnDevUnlockAll).setOnClickListener {
            showDeveloperUnlockDialog()
        }

        findViewById<Button>(R.id.settingsBackButton).setOnClickListener { finish() }
        findViewById<Button>(R.id.btnLanguageRu).setOnClickListener {
            settings.setLanguage("ru")
            applyLanguage()
        }
        findViewById<Button>(R.id.btnLanguageEn).setOnClickListener {
            settings.setLanguage("en")
            applyLanguage()
        }
        findViewById<Button>(R.id.btnSaveGame).setOnClickListener {
            val savedGame = gameRepository.load()
            gameRepository.applyOfflineProgress(savedGame)
            gameRepository.save(savedGame)
            resetStatus.text = if (isEnglish()) "Progress saved on this device." else "Прогресс сохранён на этом устройстве."
        }
        resetButton.setOnClickListener {
            handler.removeCallbacks(resetTimeout)
            resetTapCount = (resetTapCount + 1).coerceAtMost(5)
            updateResetButton()
            if (resetTapCount == 5) {
                gameRepository.reset()
                resetStatus.text = if (isEnglish()) "Save cleared. Returning to a fresh game…" else "Сохранение очищено. Возвращаемся к новой игре…"
                resetButton.isEnabled = false
                handler.postDelayed({ finish() }, 900L)
            } else {
                handler.postDelayed(resetTimeout, 5_000L)
            }
        }
        applyLanguage()
        updateResetButton()
    }

    override fun onResume() {
        super.onResume()
        if (::resetButton.isInitialized) applyLanguage()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun applyLanguage() {
        val en = isEnglish()
        findViewById<TextView>(R.id.settingsTitle).text = if (en) "SETTINGS" else "НАСТРОЙКИ"
        findViewById<TextView>(R.id.languageHeader).text = if (en) "LANGUAGE" else "ЯЗЫК"
        findViewById<TextView>(R.id.languageHint).text = if (en) "Choose the interface language." else "Выбери язык интерфейса."
        findViewById<TextView>(R.id.saveHeader).text = if (en) "SAVE" else "СОХРАНЕНИЕ"
        findViewById<TextView>(R.id.saveDescription).text = if (en) "Save the current progress on this device." else "Сохрани текущий игровой прогресс на устройстве."
        findViewById<Button>(R.id.btnSaveGame).text = if (en) "SAVE GAME" else "СОХРАНИТЬ ИГРУ"
        findViewById<TextView>(R.id.numberFormatHeader).text = if (en) "NUMBER DISPLAY" else "ФОРМАТ ЧИСЕЛ"
        findViewById<TextView>(R.id.numberFormatDescription).text = if (en) "Choose standard, scientific or engineering notation in a separate screen." else "Выбери стандартную, научную или инженерную запись в отдельном окне."
        findViewById<TextView>(R.id.resetHeader).text = if (en) "DANGER ZONE" else "ОПАСНАЯ ЗОНА"
        findViewById<TextView>(R.id.resetDescription).text = if (en) "Tap the red button five times in a row to erase energy, upgrades, laboratory resources and achievements." else "Нажми красную кнопку пять раз подряд, чтобы удалить энергию, улучшения, ресурсы лабораторий и достижения."
        findViewById<Button>(R.id.settingsBackButton).text = if (en) "BACK TO GAME" else "НАЗАД К ИГРЕ"
        findViewById<Button>(R.id.btnDevUnlockAll).contentDescription =
            if (en) "Unlock all upgrades for showcase" else "Открыть все улучшения для демонстрации"
        findViewById<Button>(R.id.openNumberFormatButton).text = if (en) "CHANGE NUMBER FORMAT" else "ИЗМЕНИТЬ ФОРМАТ"
        updateNumberFormatStatus()
        languageStatus.text = if (en) "Selected: English" else "Выбран: Русский"
        findViewById<Button>(R.id.btnLanguageRu).alpha = if (en) 0.55f else 1f
        findViewById<Button>(R.id.btnLanguageEn).alpha = if (en) 1f else 0.55f
        updateResetButton()
    }

    private fun showDeveloperUnlockDialog() {
        val en = isEnglish()
        AlertDialog.Builder(this)
            .setTitle(if (en) "Showcase mode" else "Режим демонстрации")
            .setMessage(
                if (en) {
                    "This will unlock and max out all currently implemented upgrades and Multiplication research. Division, Powers and Roots remain locked because they are not implemented yet. Achievements will not be granted. Continue?"
                } else {
                    "Будут открыты и улучшены до максимума все реализованные улучшения первого этапа и умножения. Деление, степени и корни останутся закрытыми: эти ветви пока не реализованы. Достижения автоматически выдаваться не будут. Продолжить?"
                }
            )
            .setNegativeButton(if (en) "CANCEL" else "ОТМЕНА", null)
            .setPositiveButton(if (en) "UNLOCK ALL" else "ОТКРЫТЬ ВСЁ") { _, _ ->
                unlockAllUpgradesForShowcase()
                AlertDialog.Builder(this)
                    .setTitle(if (en) "Ready" else "Готово")
                    .setMessage(
                        if (en) "Implemented upgrades are unlocked and maxed. Division, Powers and Roots remain locked. Return to the game to view the current functionality."
                        else "Все реализованные улучшения открыты и прокачаны до максимума. Деление, степени и корни остаются закрытыми. Вернись в игру, чтобы посмотреть текущий функционал."
                    )
                    .setPositiveButton(if (en) "OK" else "ПОНЯТНО", null)
                    .show()
            }
            .show()
    }

    private fun unlockAllUpgradesForShowcase() {
        val game = gameRepository.load()
        game.unlockAllUpgradesForShowcase()
        gameRepository.save(game)
    }

    private fun updateResetButton() {
        if (!::resetButton.isInitialized) return
        val green = Color.rgb(67, 160, 71)
        val red = Color.rgb(229, 57, 53)
        val fraction = resetTapCount / 5f
        val color = blend(green, red, fraction)
        resetButton.background = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(blend(green, color, 0.25f), color, blend(color, red, 0.25f))
        ).apply { cornerRadius = 16f * resources.displayMetrics.density }
        val labelsRu = listOf(
            "ОЧИСТИТЬ СОХРАНЕНИЕ",
            "ВЫ ТОЧНО УВЕРЕНЫ В ЭТОМ?",
            "ТОЧНО-ТОЧНО???",
            "ВЕСЬ ПРОГРЕСС БУДЕТ УДАЛЁН...",
            "ПОСЛЕДНИЙ ШАНС. ТОЧНО???",
            "СОХРАНЕНИЕ ОЧИЩЕНО ✓"
        )
        val labelsEn = listOf(
            "RESET SAVE",
            "ARE YOU REALLY SURE?",
            "REALLY, REALLY???",
            "ALL PROGRESS WILL BE LOST...",
            "LAST CHANCE. SURE???",
            "SAVE CLEARED ✓"
        )
        resetButton.text = (if (isEnglish()) labelsEn else labelsRu)[resetTapCount]
    }

    private fun blend(start: Int, end: Int, fraction: Float): Int {
        val f = fraction.coerceIn(0f, 1f)
        return Color.rgb(
            (Color.red(start) + (Color.red(end) - Color.red(start)) * f).toInt(),
            (Color.green(start) + (Color.green(end) - Color.green(start)) * f).toInt(),
            (Color.blue(start) + (Color.blue(end) - Color.blue(start)) * f).toInt()
        )
    }

    private fun isEnglish() = settings.isEnglish()

    private fun updateNumberFormatStatus() {
        val en = isEnglish()
        val mode = NumberFormatSettings.get(this)
        val label = when (mode) {
            NumberFormatMode.STANDARD -> if (en) "Standard" else "Стандартная"
            NumberFormatMode.SCIENTIFIC -> if (en) "Scientific" else "Научная"
            NumberFormatMode.ENGINEERING -> if (en) "Engineering" else "Инженерная"
        }
        findViewById<TextView>(R.id.numberFormatStatusText).text =
            if (en) "Selected: $label" else "Выбрано: $label"
    }
}
