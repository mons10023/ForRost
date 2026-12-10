package com.example.formularosta.presentation.settings

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.RadioGroup
import android.widget.TextView
import com.example.formularosta.FormulaRostaApp
import com.example.formularosta.R
import com.example.formularosta.core.format.NumberFormatMode
import com.example.formularosta.core.format.NumberFormatSettings
import com.example.formularosta.core.format.NumberFormatter
import com.example.formularosta.domain.repository.SettingsRepository
import java.math.BigDecimal

class NumberFormatActivity : Activity() {

    private lateinit var numberFormatGroup: RadioGroup
    private lateinit var previewText: TextView

    private val settings: SettingsRepository by lazy {
        (application as FormulaRostaApp).container.settingsRepository
    }

    private val previewNumber = BigDecimal(
        "123456789012345678901234"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_number_format)

        numberFormatGroup = findViewById(
            R.id.numberFormatGroup
        )

        previewText = findViewById(
            R.id.numberFormatPreview
        )

        val backButton = findViewById<Button>(
            R.id.numberFormatBackButton
        )

        backButton.setOnClickListener {
            finish()
        }

        loadSelectedFormat()
        applyLanguage()

        numberFormatGroup.setOnCheckedChangeListener {
                _, checkedId ->

            val selectedMode = when (checkedId) {

                R.id.formatStandard ->
                    NumberFormatMode.STANDARD

                R.id.formatScientific ->
                    NumberFormatMode.SCIENTIFIC

                R.id.formatEngineering ->
                    NumberFormatMode.ENGINEERING

                else -> NumberFormatMode.STANDARD
            }

            NumberFormatSettings.set(
                this,
                selectedMode
            )

            updatePreview()
            updateSelectionSummary()
        }

        updatePreview()
        updateSelectionSummary()
    }

    private fun loadSelectedFormat() {

        when (NumberFormatSettings.get(this)) {

            NumberFormatMode.STANDARD ->
                numberFormatGroup.check(R.id.formatStandard)

            NumberFormatMode.SCIENTIFIC ->
                numberFormatGroup.check(R.id.formatScientific)

            NumberFormatMode.ENGINEERING ->
                numberFormatGroup.check(R.id.formatEngineering)
        }
    }

    private fun updatePreview() {

        val selectedMode = NumberFormatSettings.get(this)

        previewText.text = NumberFormatter.format(
            previewNumber,
            selectedMode
        )
    }

    private fun applyLanguage() {
        val en = settings.isEnglish()
        findViewById<TextView>(R.id.numberFormatTitle).text =
            if (en) "NUMBER DISPLAY" else "ФОРМАТ ОТОБРАЖЕНИЯ ЧИСЕЛ"
        findViewById<TextView>(R.id.numberFormatDescription).text =
            if (en) "Choose how large values are displayed throughout the game." else "Выбери, как большие числа будут отображаться во всей игре."
        findViewById<android.widget.RadioButton>(R.id.formatStandard).text =
            if (en) "Standard abbreviations" else "Стандартные сокращения"
        findViewById<TextView>(R.id.formatStandardExample).text =
            if (en) "Example: 1.23M, 4.56B, 7.89T" else "Пример: 1.23M, 4.56B, 7.89T"
        findViewById<android.widget.RadioButton>(R.id.formatScientific).text =
            if (en) "Scientific notation" else "Научная запись"
        findViewById<TextView>(R.id.formatScientificExample).text =
            if (en) "Example: 1.23e6, 4.56e9, 7.89e12" else "Пример: 1.23e6, 4.56e9, 7.89e12"
        findViewById<android.widget.RadioButton>(R.id.formatEngineering).text =
            if (en) "Engineering notation" else "Инженерная запись"
        findViewById<TextView>(R.id.formatEngineeringExample).text =
            if (en) "Exponent is always a multiple of three." else "Показатель степени всегда кратен трём."
        findViewById<TextView>(R.id.numberFormatPreviewTitle).text =
            if (en) "PREVIEW" else "ПРЕДВАРИТЕЛЬНЫЙ ПРОСМОТР"
        findViewById<Button>(R.id.numberFormatBackButton).text =
            if (en) "BACK" else "НАЗАД"
    }

    private fun updateSelectionSummary() {
        val en = settings.isEnglish()
        val mode = NumberFormatSettings.get(this)
        val name = when (mode) {
            NumberFormatMode.STANDARD -> if (en) "Standard" else "Стандартная"
            NumberFormatMode.SCIENTIFIC -> if (en) "Scientific" else "Научная"
            NumberFormatMode.ENGINEERING -> if (en) "Engineering" else "Инженерная"
        }
        findViewById<TextView>(R.id.numberFormatSelectedText).text =
            if (en) "Selected: $name" else "Выбрано: $name"
    }
}
