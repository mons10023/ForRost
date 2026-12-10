package com.example.formularosta.core.util

import kotlin.math.roundToLong

fun isPrimeInteger(value: Double): Boolean {
    if (value.isFinite().not() || value % 1.0 != 0.0 || value < 2.0 || value > 1_000_000.0) return false
    val number = value.toLong()
    var divisor = 2L
    while (divisor * divisor <= number) {
        if (number % divisor == 0L) return false
        divisor++
    }
    return true
}

fun isPerfectSquare(value: Double): Boolean {
    if (value.isFinite().not() || value % 1.0 != 0.0 || value <= 1.0 || value > 1_000_000_000_000.0) return false
    val root = kotlin.math.sqrt(value).roundToLong()
    return root * root == value.toLong()
}
