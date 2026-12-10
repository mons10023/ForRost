package com.example.formularosta.presentation.main

import android.widget.Toast
import com.example.formularosta.core.format.NumberFormatter
import com.example.formularosta.domain.catalog.MultiplicationTrialCatalog
import com.example.formularosta.domain.economy.trialDuration
import com.example.formularosta.domain.economy.trialTokenReward
import com.example.formularosta.domain.model.MultiplicationTrialRule

/** Жизненный цикл испытаний умножения на главном экране. */
internal class MultiplicationTrialController(private val host: MainActivity) {

    fun restoreFromSettings() {
        if (host.selectedMode == GameMode.CHALLENGES) {
            val savedTrialId = host.settingsRepository.activeMultiplicationTrialId()
            val definition = MultiplicationTrialCatalog.find(savedTrialId)
            val nextTrialId = MultiplicationTrialCatalog.all.firstOrNull {
                !host.game.hasCompletedMultiplicationTrial(it.id)
            }?.id ?: -1
            if (savedTrialId >= 0 && definition != null &&
                !host.game.hasCompletedMultiplicationTrial(savedTrialId) && savedTrialId == nextTrialId &&
                host.game.multiplicationPrestiges > 0L && host.game.multiplicationLabUnlocked
            ) {
                host.activeMultiplicationTrialId = savedTrialId
                host.trialSecondsLeft = host.settingsRepository.activeMultiplicationTrialSeconds()
                    .takeIf { it > 0 } ?: host.game.trialDuration(definition.durationSeconds)
                host.trialFormulaCount = host.settingsRepository.activeMultiplicationTrialFormulas()
            } else {
                host.activeMultiplicationTrialId = null
                host.trialSecondsLeft = 0
                host.trialFormulaCount = 0
                host.selectedMode = GameMode.FREE
                host.settingsRepository.setGameMode(GameMode.FREE.key)
                host.settingsRepository.clearActiveMultiplicationTrial()
            }
        } else {
            // Например, игрок вернулся после сброса сохранения из настроек.
            host.activeMultiplicationTrialId = null
            host.trialSecondsLeft = 0
            host.trialFormulaCount = 0
            host.settingsRepository.clearActiveMultiplicationTrial()
        }
    }

    fun startMultiplicationTrial(trialId: Int) {
        val definition = MultiplicationTrialCatalog.find(trialId) ?: return
        val savedTrialId = host.settingsRepository.activeMultiplicationTrialId()
        val isResume = host.activeMultiplicationTrialId == trialId && savedTrialId == trialId
        val nextTrialId = MultiplicationTrialCatalog.all.firstOrNull {
            !host.game.hasCompletedMultiplicationTrial(it.id)
        }?.id ?: -1

        if (host.game.multiplicationPrestiges < 1L || !host.game.multiplicationLabUnlocked) {
            host.ui.showMessage(if (isEnglish()) {
                "Complete at least one Multiplication Prestige to unlock the trials."
            } else {
                "Чтобы открыть испытания, сначала выполни хотя бы один престиж умножения."
            })
            clearTrialAndReturn()
            return
        }
        if (host.game.hasCompletedMultiplicationTrial(trialId)) {
            host.ui.showMessage(if (isEnglish()) "This trial is already completed and its permanent buff is active." else "Это испытание уже пройдено, его постоянный бонус действует.")
            clearTrialAndReturn()
            return
        }
        if (trialId != nextTrialId) {
            host.ui.showMessage(if (isEnglish()) {
                "Complete the previous Multiplication Trial first. Trials must be completed in order."
            } else {
                "Сначала пройди предыдущее испытание умножения. Испытания выполняются строго по порядку."
            })
            clearTrialAndReturn()
            return
        }
        if (savedTrialId >= 0 && savedTrialId != trialId && !isResume) {
            host.ui.showMessage(if (isEnglish()) "Another trial is already in progress. Resume it first." else "Уже начато другое испытание. Сначала продолжи его.")
            clearTrialAndReturn()
            return
        }

        host.activeMultiplicationTrialId = trialId
        if (isResume) {
            host.trialSecondsLeft = host.settingsRepository.activeMultiplicationTrialSeconds()
                .takeIf { it > 0 } ?: host.game.trialDuration(definition.durationSeconds)
            host.trialFormulaCount = host.settingsRepository.activeMultiplicationTrialFormulas()
        } else {
            host.trialSecondsLeft = host.game.trialDuration(definition.durationSeconds)
            host.trialFormulaCount = 0
        }
        host.selectedMode = GameMode.CHALLENGES
        host.settingsRepository.setGameMode(GameMode.CHALLENGES.key)
        host.settingsRepository.saveActiveMultiplicationTrial(
            trialId,
            host.trialSecondsLeft,
            host.trialFormulaCount
        )
        host.selectedCells.clear()
        host.selectedOperations.clear()
        host.pendingOperator = null
        host.ui.syncModeSelection()
        host.ui.updateUi()
        host.ui.showMessage(
            (if (isEnglish()) definition.titleEn else definition.titleRu) + ": " +
                (if (isEnglish()) definition.debuffEn else definition.debuffRu)
        )
        host.gameRepository.save(host.game)
    }

    fun registerChallengeProgress(): String {
        val trialId = host.activeMultiplicationTrialId ?: return ""
        val definition = MultiplicationTrialCatalog.find(trialId) ?: return ""
        host.trialFormulaCount++
        if (host.trialFormulaCount < definition.targetFormulas) {
            host.settingsRepository.saveActiveMultiplicationTrial(
                trialId,
                host.trialSecondsLeft,
                host.trialFormulaCount
            )
            host.ui.updateModeInfo()
            return if (isEnglish()) {
                " Trial progress: ${host.trialFormulaCount}/${definition.targetFormulas}."
            } else {
                " Прогресс испытания: ${host.trialFormulaCount}/${definition.targetFormulas}."
            }
        }

        host.game.markMultiplicationTrialCompleted(trialId)
        val tokenReward = host.game.trialTokenReward()
        host.game.addResearchTokens(tokenReward)
        host.activeMultiplicationTrialId = null
        host.trialFormulaCount = 0
        host.trialSecondsLeft = 0
        host.settingsRepository.clearActiveMultiplicationTrial()
        host.selectedMode = GameMode.FREE
        host.settingsRepository.setGameMode(GameMode.FREE.key)
        host.returnToTrialsAfterMove = true
        host.ui.syncModeSelection()
        host.gameRepository.save(host.game)
        Toast.makeText(
            host,
            if (isEnglish()) "Trial completed: ${definition.titleEn}" else "Испытание пройдено: ${definition.titleRu}",
            Toast.LENGTH_LONG
        ).show()
        return if (isEnglish()) {
            " Trial completed! Permanent bonus: ${definition.buffEn} + ${NumberFormatter.format(tokenReward, host)} Research Tokens."
        } else {
            " Испытание пройдено! Постоянный бонус: ${definition.buffRu} Награда: +${NumberFormatter.format(tokenReward, host)} жетонов исследований."
        }
    }

    fun validateMultiplicationTrialFormula(): Boolean {
        val trialId = host.activeMultiplicationTrialId ?: return true
        val definition = MultiplicationTrialCatalog.find(trialId) ?: return true
        val cells = host.selectedCells.mapNotNull { host.game.hexCells.getOrNull(it) }
        val valid = when (definition.rule) {
            MultiplicationTrialRule.NONE -> true
            MultiplicationTrialRule.EXACTLY_TWO_CELLS -> host.selectedCells.size == 2
            MultiplicationTrialRule.ONLY_DIGITS_UP_TO_THREE ->
                cells.size == host.selectedCells.size && cells.all { it.value <= 3 }
            MultiplicationTrialRule.AT_LEAST_FOUR_CELLS -> host.selectedCells.size >= 4
        }
        if (!valid) {
            host.ui.showMessage(if (isEnglish()) definition.debuffEn else definition.debuffRu)
            return false
        }
        return true
    }

    fun failMultiplicationTrial() {
        val id = host.activeMultiplicationTrialId ?: return
        val definition = MultiplicationTrialCatalog.find(id)
        host.activeMultiplicationTrialId = null
        host.trialFormulaCount = 0
        host.trialSecondsLeft = 0
        host.settingsRepository.clearActiveMultiplicationTrial()
        host.selectedMode = GameMode.FREE
        host.settingsRepository.setGameMode(GameMode.FREE.key)
        host.ui.syncModeSelection()
        host.ui.showMessage(if (isEnglish()) {
            "Time is up. The trial was not completed; no Research Tokens or permanent bonus were awarded."
        } else {
            "Время вышло. Испытание не пройдено: жетоны исследований и постоянный бонус не начислены."
        } + (definition?.let { " ${if (isEnglish()) it.titleEn else it.titleRu}." } ?: ""))
        host.ui.updateUi()
        host.gameRepository.save(host.game)
        Toast.makeText(
            host,
            if (isEnglish()) "Trial failed. You can try it again from the Multiplication Laboratory." else "Испытание не пройдено. Его можно повторить в лаборатории умножения.",
            Toast.LENGTH_LONG
        ).show()
        if (!host.isFinishing) host.finish()
    }

    private fun clearTrialAndReturn() {
        host.activeMultiplicationTrialId = null
        host.trialSecondsLeft = 0
        host.trialFormulaCount = 0
        host.selectedMode = GameMode.FREE
        host.settingsRepository.setGameMode(GameMode.FREE.key)
        host.settingsRepository.clearActiveMultiplicationTrial()
        host.ui.syncModeSelection()
        host.ui.updateUi()
        host.gameRepository.save(host.game)
        if (!host.isFinishing) host.finish()
    }

    private fun isEnglish() = host.settingsRepository.isEnglish()
}
