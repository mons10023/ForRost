package com.example.formularosta.presentation.laboratory

import android.app.AlertDialog
import android.view.View
import com.example.formularosta.domain.economy.multipliersPerSecond
import com.example.formularosta.domain.model.GameState
import com.example.formularosta.domain.model.tree.TreeNode
import com.example.formularosta.domain.model.tree.TreeNodeShape
import com.example.formularosta.domain.model.tree.TreeNodeState
import java.math.BigDecimal

/** Ветвь лаборатории деления: автоматическое производство множителей. */
internal class DivisionLabSection(private val host: LabSectionHost) {

    fun refresh() {
        val en = host.isEnglish()
        host.infoText.text = if (en) {
            "The Division Laboratory studies precision and unlocks automatic multiplier production. The automation technology is deliberately very expensive. Once purchased, it produces every second the same amount of Multipliers that the current prestige formula would award."
        } else {
            "Лаборатория деления исследует точность и открывает автоматическое производство множителей. Технология автоматизации намеренно очень дорогая. После покупки каждую секунду она производит столько множителей, сколько сейчас выдала бы формула престижа."
        }
        host.actionHint.text = if (en) {
            "Best recorded energy run: ${host.format(host.game.bestPrestigeEnergy.max(host.game.highestRunEnergy))}\nCurrent automatic production: ${host.format(host.game.multipliersPerSecond)} multipliers/sec"
        } else {
            "Лучшая накопленная энергия: ${host.format(host.game.bestPrestigeEnergy.max(host.game.highestRunEnergy))}\nТекущее автоматическое производство: ${host.format(host.game.multipliersPerSecond)} множителей/сек"
        }
        host.actionButton.visibility = View.GONE
        updateTree()
    }

    private fun updateTree() {
        val state = when {
            host.game.divisionAutomationUnlocked -> TreeNodeState.MAXED
            host.game.multipliers >= BigDecimal.valueOf(GameState.DIVISION_AUTOMATION_COST) -> TreeNodeState.AVAILABLE
            else -> TreeNodeState.LOCKED
        }
        host.tree.setNodes(
            listOf(
                TreeNode("core", if (host.isEnglish()) "DIVISION" else "ДЕЛЕНИЕ", 0f, 0f, TreeNodeShape.HEXAGON, TreeNodeState.PURCHASED, ""),
                TreeNode("auto_multipliers", if (host.isEnglish()) "AUTO MULTIPLIERS" else "АВТОМНОЖИТЕЛИ", 110f, 145f, TreeNodeShape.DIAMOND, state, "")
            )
        )
    }

    fun onNodeClick(nodeId: String) {
        if (nodeId != "auto_multipliers") return
        val en = host.isEnglish()
        if (host.game.divisionAutomationUnlocked) {
            host.showInfo(if (en) "Automatic multiplier production is already active: ${host.format(host.game.multipliersPerSecond)}/sec." else "Автоматическое производство уже работает: ${host.format(host.game.multipliersPerSecond)}/сек.")
            return
        }
        val cost = BigDecimal.valueOf(GameState.DIVISION_AUTOMATION_COST)
        if (host.game.multipliers < cost) {
            host.showInfo(if (en) "Automatic Reproduction is a costly unique technology. Cost: ${host.format(cost)} multipliers. You have ${host.format(host.game.multipliers)}." else "«Автоматическое воспроизводство» — дорогая уникальная технология. Стоимость: ${host.format(cost)} множителей. У тебя: ${host.format(host.game.multipliers)}.")
            return
        }
        AlertDialog.Builder(host.activity)
            .setTitle(if (en) "Automatic Reproduction" else "Автоматическое воспроизводство")
            .setMessage(if (en) "Spend ${host.format(cost)} Multipliers to unlock automatic production? The production rate will equal the current prestige reward per second." else "Потратить ${host.format(cost)} множителей и открыть автоматическое производство? Скорость производства будет равна текущей награде за престиж в секунду.")
            .setNegativeButton(if (en) "CANCEL" else "ОТМЕНА", null)
            .setPositiveButton(if (en) "UNLOCK" else "ОТКРЫТЬ") { _, _ ->
                host.game.multipliers = host.game.multipliers.subtract(cost)
                host.game.divisionAutomationUnlocked = true
                host.gameRepository.save(host.game)
                host.refresh()
            }.show()
    }
}
