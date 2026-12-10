package com.example.formularosta.domain.parser

import kotlin.math.pow

/**
 * Вычисляет выражение, собранное из значений шестиугольных клеток.
 * Поддерживает +, -, *, /, возведение в степень (^) и корень (√).
 * Для записи a√b число a трактуется как степень корня: 2√16 = 4.
 */
class ExpressionParser(
    private val source: String,
    private val maxNumberDigits: Int = 9,
    private val maxAllowedDigit: Int = 9
) {
    private var position = 0

    fun parse(): Double {
        require(source.isNotBlank()) { "Сначала собери формулу на поле." }
        require(source.length <= 160) { "Формула слишком длинная." }
        position = 0
        val result = parseExpression()
        skipSpaces()
        require(position == source.length) { "Не удалось разобрать формулу." }
        require(result.isFinite()) { "Результат слишком большой для вычисления." }
        return result
    }

    private fun parseExpression(): Double {
        var value = parseTerm()
        while (true) {
            skipSpaces()
            when (currentChar()) {
                '+' -> {
                    position++
                    value += parseTerm()
                }
                '-' -> {
                    position++
                    value -= parseTerm()
                }
                else -> return value
            }
        }
    }

    private fun parseTerm(): Double {
        var value = parsePowerAndRoot()
        while (true) {
            skipSpaces()
            when (currentChar()) {
                '*', '×' -> {
                    position++
                    value *= parsePowerAndRoot()
                }
                '/', '÷' -> {
                    position++
                    val divisor = parsePowerAndRoot()
                    require(kotlin.math.abs(divisor) > 1e-12) { "На ноль делить нельзя." }
                    value /= divisor
                }
                else -> return value
            }
        }
    }

    private fun parsePowerAndRoot(): Double {
        var value = parseUnary()
        while (true) {
            skipSpaces()
            when (currentChar()) {
                '^' -> {
                    position++
                    val exponent = parseUnary()
                    require(kotlin.math.abs(exponent) <= 32.0) { "Показатель степени пока слишком большой." }
                    value = value.pow(exponent)
                }
                '√' -> {
                    position++
                    val radicand = parseUnary()
                    require(value > 0.0) { "Степень корня должна быть положительной." }
                    if (radicand < 0.0) {
                        val roundedIndex = value.toInt()
                        require(value == roundedIndex.toDouble() && roundedIndex % 2 != 0) {
                            "Нельзя извлечь этот корень из отрицательного числа."
                        }
                        value = -(-radicand).pow(1.0 / value)
                    } else {
                        value = radicand.pow(1.0 / value)
                    }
                }
                else -> return value
            }
            require(value.isFinite()) { "Результат слишком большой для вычисления." }
        }
    }

    private fun parseUnary(): Double {
        skipSpaces()
        return when (currentChar()) {
            '+' -> {
                position++
                parseUnary()
            }
            '-' -> {
                position++
                -parseUnary()
            }
            else -> parseNumber()
        }
    }

    private fun parseNumber(): Double {
        skipSpaces()
        val start = position
        while (currentChar()?.isDigit() == true) {
            val digit = currentChar()!!.digitToInt()
            require(digit <= maxAllowedDigit) {
                "Цифра $digit пока закрыта. Открой её в дереве первого этапа."
            }
            position++
        }
        val length = position - start
        require(length > 0) { "В формуле ожидалось число." }
        require(length <= maxNumberDigits) {
            "Число превышает доступную разрядность. Улучши конструктор в дереве."
        }
        return source.substring(start, position).toDouble()
    }

    private fun currentChar(): Char? = source.getOrNull(position)

    private fun skipSpaces() {
        while (currentChar()?.isWhitespace() == true) position++
    }
}
