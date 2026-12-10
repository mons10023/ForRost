package com.example.formularosta.core.format

enum class NumberFormatMode(
    val title: String,
    val key: String
) {
    STANDARD("Стандартная", "standard"),
    SCIENTIFIC("Научная", "scientific"),
    ENGINEERING("Инженерная", "engineering")
}
