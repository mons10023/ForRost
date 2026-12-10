package com.example.formularosta.presentation.main

/** Режим главного экрана. CHALLENGES — внутренний режим запуска испытания. */
internal enum class GameMode(val key: String) {
    FREE("free"), TASKS("tasks"), CHALLENGES("challenges");

    companion object {
        fun fromKey(key: String): GameMode = values().firstOrNull { it.key == key } ?: FREE
    }
}
