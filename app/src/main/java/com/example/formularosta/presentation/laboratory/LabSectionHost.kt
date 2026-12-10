package com.example.formularosta.presentation.laboratory

import android.app.Activity
import android.widget.Button
import android.widget.TextView
import com.example.formularosta.domain.model.GameState
import com.example.formularosta.domain.repository.GameRepository
import com.example.formularosta.domain.repository.SettingsRepository
import com.example.formularosta.presentation.widget.ResearchTreeView
import java.math.BigDecimal

/** Общие элементы экрана лаборатории для отдельных ветвей. */
interface LabSectionHost {
    val activity: Activity
    val game: GameState
    val gameRepository: GameRepository
    val settingsRepository: SettingsRepository
    val tree: ResearchTreeView
    val resourceText: TextView
    val infoText: TextView
    val actionHint: TextView
    val actionButton: Button

    fun isEnglish(): Boolean
    fun format(value: BigDecimal): String
    fun refresh()
    fun showInfo(message: String)
}
