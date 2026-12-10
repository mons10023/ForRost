package com.example.formularosta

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
import java.math.BigDecimal



class SettingsActivity : Activity() {
    private lateinit var resetButton: Button
    private lateinit var resetStatus: TextView
    private lateinit var languageStatus: TextView
    private var resetTapCount = 0
    private val handler = Handler(Looper.getMainLooper())
    private val resetTimeout = Runnable { resetTapCount = 0; updateResetButton() }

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
            AppSettings.setLanguage(this, "ru")
            applyLanguage()
        }
        findViewById<Button>(R.id.btnLanguageEn).setOnClickListener {
            AppSettings.setLanguage(this, "en")
            applyLanguage()
        }
        findViewById<Button>(R.id.btnSaveGame).setOnClickListener {
            val savedGame = GameStorage.load(this)
            GameStorage.applyOfflineProgress(this, savedGame)
            GameStorage.save(this, savedGame)
            resetStatus.text = if (isEnglish()) "Progress saved on this device." else "Прогресс сохранён на этом устройстве."
        }
        resetButton.setOnClickListener {
            handler.removeCallbacks(resetTimeout)
            resetTapCount = (resetTapCount + 1).coerceAtMost(5)
            updateResetButton()
            if (resetTapCount == 5) {
                GameStorage.reset(this)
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

    /**
     * Тестовый режим для демонстрации приложения.
     * Открывает все имеющиеся улучшения и операции, выставляет их максимальные уровни,
     * но не открывает достижения автоматически.
     */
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
        val game = GameStorage.load(this)
        val demoResources = BigDecimal("1E+1000")

        // Ресурсы нужны для отображения всех доступных ветвей и проверки престижа.
        game.energy = demoResources
        game.multipliers = demoResources
        game.totalEnergyEarned = game.totalEnergyEarned.max(demoResources)
        game.highestRunEnergy = game.highestRunEnergy.max(demoResources)
        game.bestPrestigeEnergy = game.bestPrestigeEnergy.max(demoResources)
        game.multiplicationPrestiges = game.multiplicationPrestiges.coerceAtLeast(1L)

        // Жетоны нужны для демонстрации отдельной ветви «Задания и испытания».
        game.researchTokens = demoResources
        game.taskTokenUpgradeLevel = 5
        game.trialTokenUpgradeLevel = 5
        game.trialTimeUpgradeLevel = 3
        game.tokenEfficiencyUpgradeLevel = 5

        // Все улучшения первого этапа — максимальные уровни.
        game.maxUnlockedDigit = 9
        game.maxNumberDigits = 9
        game.powerLevel = 20
        game.autoLevel = 20
        game.generatorBoostLevel = 20
        game.operationBonusLevel = 20
        game.energyCoreLevel = 10
        game.formulaResonanceLevel = 10
        game.generatorEfficiencyLevel = 10
        game.cellSynergyLevel = 5
        game.formulaFocusLevel = 10
        game.generatorReserveLevel = 10
        game.growthDiscountLevel = 5

        // Все математические операции конструктора.
        game.additionUnlocked = true
        game.multiplicationUnlocked = true
        // Future operations remain disabled in this version.
        game.divisionUnlocked = false
        game.parenthesesUnlocked = false
        game.powersUnlocked = false
        game.rootsUnlocked = false

        // Multiplication is the only implemented lab branch.
        game.multiplicationLabUnlocked = true
        game.divisionLabUnlocked = false
        game.prestigeYieldLevel = 20
        game.multiplierPowerLevel = 20
        game.multiplierResonanceLevel = 10
        game.keepProgressAfterPrestige = true
        game.divisionAutomationUnlocked = false
        game.automationEfficiencyLevel = 0

        // Максимальное расширение поля и генерация клеток с доступными цифрами.
        game.fieldRadius = HexBoardData.MAX_RADIUS
        game.ensureHexBoard()
        game.refillHexCells(game.hexCells.indices.toSet())

        GameStorage.save(this, game)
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

    private fun isEnglish() = AppSettings.isEnglish(this)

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
