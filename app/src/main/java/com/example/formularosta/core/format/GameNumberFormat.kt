package com.example.formularosta.core.format

import java.math.BigDecimal
import java.math.RoundingMode

/** Единый формат научной записи для больших игровых чисел. */
object GameNumberFormat {
    fun format(value: BigDecimal, decimals: Int = 2): String {
        if (value.compareTo(BigDecimal.ZERO) == 0) return "0"
        val abs = value.abs()
        if (abs >= BigDecimal("1000000") || abs < BigDecimal("0.01")) {
            val normalized = value.stripTrailingZeros()
            val exponent = normalized.precision() - normalized.scale() - 1
            val mantissa = normalized.movePointLeft(exponent).setScale(decimals, RoundingMode.HALF_UP)
            return "${mantissa.toPlainString()}e$exponent"
        }
        return value.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
    }
}
