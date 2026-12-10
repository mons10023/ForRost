package com.example.formularosta.domain.repository

import com.example.formularosta.domain.model.GameState
import com.example.formularosta.domain.model.OfflineProductionResult

/** Единая точка загрузки, сохранения и сброса игрового прогресса. */
interface GameRepository {
    fun load(): GameState
    fun save(game: GameState)
    fun reset()
    fun applyOfflineProgress(game: GameState): OfflineProductionResult
}
