package com.example.formularosta.core.format

import android.content.Context
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Единый форматтер игровых чисел.
 * Во всех режимах значения меньше 1 000 000 отображаются обычным числом.
 * Экспоненциальная запись начинается только с 1.00e6.
 */
object NumberFormatter {

    private val MILLION = BigDecimal("1000000")

    private val suffixes = arrayOf(
        "M", "B", "T", "Qa", "Qi",
        "Sx", "Sp", "Oc", "No", "Dc"
    )

    private fun decimalPattern(pattern: String): DecimalFormat {
        return DecimalFormat(
            pattern,
            DecimalFormatSymbols(Locale.US)
        ).apply {
            roundingMode = RoundingMode.HALF_UP
        }
    }

    fun format(value: BigDecimal, context: Context): String {
        return format(value, NumberFormatSettings.get(context))
    }

    fun format(value: Long, context: Context): String {
        return format(BigDecimal.valueOf(value), context)
    }

    fun format(value: Double, context: Context): String {
        if (!value.isFinite()) return value.toString()
        return format(BigDecimal.valueOf(value), context)
    }

    fun format(value: BigDecimal, mode: NumberFormatMode): String {
        if (value.compareTo(BigDecimal.ZERO) == 0) return "0"

        return when (mode) {
            NumberFormatMode.STANDARD -> formatStandard(value)
            NumberFormatMode.SCIENTIFIC -> formatScientific(value)
            NumberFormatMode.ENGINEERING -> formatEngineering(value)
        }
    }

    /**
     * Обычная запись с разделителями тысяч.
     * Не добавляет знак '+' положительным числам и не округляет дробную часть
     * до двух знаков: например, 4.00 превращается в 4, а 0.0001 остаётся 0.0001.
     */
    private fun formatPlain(value: BigDecimal): String {
        val normalized = value.stripTrailingZeros()
        if (normalized.compareTo(BigDecimal.ZERO) == 0) return "0"

        val negative = normalized.signum() < 0
        val plain = normalized.abs().toPlainString()
        val dotIndex = plain.indexOf('.')

        val integerPart = if (dotIndex >= 0) plain.substring(0, dotIndex) else plain
        val fractionalPart = if (dotIndex >= 0) {
            plain.substring(dotIndex + 1).trimEnd('0')
        } else {
            ""
        }

        val groupedInteger = decimalPattern("#,##0").format(BigDecimal(integerPart))
        val sign = if (negative) "-" else ""
        val fraction = if (fractionalPart.isNotEmpty()) ".$fractionalPart" else ""

        return sign + groupedInteger + fraction
    }

    private fun formatStandard(value: BigDecimal): String {
        val absolute = value.abs()

        if (absolute < MILLION) {
            return formatPlain(value)
        }

        var groupIndex = (absolute.precision() - absolute.scale() - 1) / 3
        var shortened = value
            .movePointLeft(groupIndex * 3)
            .setScale(2, RoundingMode.HALF_UP)

        // Учёт перехода через границу сокращения после округления.
        if (shortened.abs() >= BigDecimal("1000")) {
            groupIndex++
            shortened = value
                .movePointLeft(groupIndex * 3)
                .setScale(2, RoundingMode.HALF_UP)
        }

        val suffixIndex = groupIndex - 2
        if (suffixIndex !in suffixes.indices) {
            return formatScientific(value)
        }

        return decimalPattern("0.00").format(shortened) + suffixes[suffixIndex]
    }

    private fun formatScientific(value: BigDecimal): String {
        // До миллиона никаких e0, e3, e5 и т.п. — только обычная запись.
        if (value.abs() < MILLION) {
            return formatPlain(value)
        }

        var exponent = value.abs().precision() - value.abs().scale() - 1
        var mantissa = value
            .movePointLeft(exponent)
            .setScale(2, RoundingMode.HALF_UP)

        // Например, 9.9999e6 округляется до 1.00e7.
        if (mantissa.abs() >= BigDecimal("10")) {
            exponent++
            mantissa = value
                .movePointLeft(exponent)
                .setScale(2, RoundingMode.HALF_UP)
        }

        return "${decimalPattern("0.00").format(mantissa)}e$exponent"
    }

    private fun formatEngineering(value: BigDecimal): String {
        // Инженерная запись тоже начинается только с миллиона.
        if (value.abs() < MILLION) {
            return formatPlain(value)
        }

        val exponent = value.abs().precision() - value.abs().scale() - 1
        var engineeringExponent = Math.floorDiv(exponent, 3) * 3

        var mantissa = value
            .movePointLeft(engineeringExponent)
            .setScale(2, RoundingMode.HALF_UP)

        // После округления мантисса не должна становиться равной 1000.
        if (mantissa.abs() >= BigDecimal("1000")) {
            engineeringExponent += 3
            mantissa = value
                .movePointLeft(engineeringExponent)
                .setScale(2, RoundingMode.HALF_UP)
        }

        return "${decimalPattern("0.00").format(mantissa)}e$engineeringExponent"
    }
}
