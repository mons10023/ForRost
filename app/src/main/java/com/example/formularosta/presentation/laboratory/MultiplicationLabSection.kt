package com.example.formularosta.presentation.laboratory

import android.app.AlertDialog
import android.view.View
import android.widget.Toast
import com.example.formularosta.domain.economy.multipliersPerSecond
import com.example.formularosta.domain.economy.prestigeReward
import com.example.formularosta.domain.model.GameState
import com.example.formularosta.domain.model.tree.TreeNode
import com.example.formularosta.domain.model.tree.TreeNodeShape
import com.example.formularosta.domain.model.tree.TreeNodeState
import com.example.formularosta.domain.prestige.completeMultiplicationPrestige
import java.math.BigDecimal

/** Ветвь лаборатории умножения: престиж и сохранение прогресса. */
internal class MultiplicationLabSection(private val host: LabSectionHost) {

    fun refresh() {
        val en = host.isEnglish()
        val reward = host.game.prestigeReward()
        val ready = host.game.energy >= GameState.PRESTIGE_ENERGY_COST
        host.infoText.text = if (en) {
            "Prestige converts your current energy into Multipliers. Energy is always spent. Before buying the preservation technology, the normal run upgrades are reset too. After buying it, those upgrades remain."
        } else {
            "Престиж превращает накопленную энергию в множители. Энергия расходуется всегда. До покупки технологии сохранения сбрасываются также обычные улучшения текущего прохождения. После её покупки эти улучшения сохраняются."
        }
        host.actionHint.text = if (en) {
            "Current energy: ${host.format(host.game.energy)}\nRequired: ${GameState.PRESTIGE_ENERGY_LABEL}\nPrestige reward: +${host.format(reward)} multipliers"
        } else {
            "Текущая энергия: ${host.format(host.game.energy)}\nНеобходимо: ${GameState.PRESTIGE_ENERGY_LABEL}\nНаграда за престиж: +${host.format(reward)} множителей"
        }
        host.actionButton.visibility = View.VISIBLE
        host.actionButton.isEnabled = ready
        host.actionButton.alpha = if (ready) 1f else 0.55f
        host.actionButton.text = if (en) "PERFORM MULTIPLICATION PRESTIGE" else "ВЫПОЛНИТЬ ПРЕСТИЖ УМНОЖЕНИЯ"
        updateTree()
    }

    private fun updateTree() {
        val state = when {
            host.game.keepProgressAfterPrestige -> TreeNodeState.MAXED
            host.game.multipliers >= BigDecimal.valueOf(GameState.KEEP_PROGRESS_COST) -> TreeNodeState.AVAILABLE
            else -> TreeNodeState.LOCKED
        }
        host.tree.setNodes(
            listOf(
                TreeNode("core", if (host.isEnglish()) "MULTIPLY" else "УМНОЖЕНИЕ", 0f, 0f, TreeNodeShape.HEXAGON, TreeNodeState.PURCHASED, ""),
                TreeNode("keep_progress", if (host.isEnglish()) "PRESERVE" else "СОХРАНЕНИЕ", 110f, -145f, TreeNodeShape.DIAMOND, state, "")
            )
        )
    }

    fun onNodeClick(nodeId: String) {
        val en = host.isEnglish()
        when (nodeId) {
            "keep_progress" -> {
                if (host.game.keepProgressAfterPrestige) {
                    host.showInfo(if (en) "Already purchased. Normal upgrades will no longer reset after multiplication prestige. Energy is still spent to perform prestige." else "Уже куплено. Обычные улучшения больше не сбрасываются после престижа умножения. Сама энергия по-прежнему расходуется.")
                    return
                }
                val cost = BigDecimal.valueOf(GameState.KEEP_PROGRESS_COST)
                if (host.game.multipliers < cost) {
                    host.showInfo(if (en) "Unique technology: Preserve Progress. Cost: ${host.format(cost)} multipliers. You have ${host.format(host.game.multipliers)}." else "Уникальная технология «Сохранение прогресса». Стоимость: ${host.format(cost)} множителей. У тебя: ${host.format(host.game.multipliers)}.")
                    return
                }
                AlertDialog.Builder(host.activity)
                    .setTitle(if (en) "Preserve Progress" else "Сохранение прогресса")
                    .setMessage(if (en) "Spend ${host.format(cost)} Multipliers? After this, normal upgrades and unlocked digits will remain after Multiplication Prestige. Energy will still be spent." else "Потратить ${host.format(cost)} множителей? После покупки обычные улучшения и открытые цифры будут сохраняться после престижа умножения. Энергия всё равно будет расходоваться.")
                    .setNegativeButton(if (en) "CANCEL" else "ОТМЕНА", null)
                    .setPositiveButton(if (en) "BUY" else "КУПИТЬ") { _, _ ->
                        host.game.multipliers = host.game.multipliers.subtract(cost)
                        host.game.keepProgressAfterPrestige = true
                        host.gameRepository.save(host.game)
                        host.refresh()
                    }.show()
            }
        }
    }

    fun confirmPrestige() {
        val en = host.isEnglish()
        val reward = host.game.prestigeReward()
        if (reward <= BigDecimal.ZERO) return
        val resetDescription = if (host.game.keepProgressAfterPrestige) {
            if (en) "Energy will be spent, but your normal upgrades and unlocked digits will be preserved." else "Энергия будет потрачена, но обычные улучшения и открытые цифры сохранятся."
        } else {
            if (en) "Energy and normal run upgrades will be reset. Your Multipliers, laboratory research and achievements will remain." else "Энергия и обычные улучшения текущего прохождения будут сброшены. Множители, исследования лабораторий и достижения сохранятся."
        }
        AlertDialog.Builder(host.activity)
            .setTitle(if (en) "Start Multiplication Prestige?" else "Запустить престиж умножения?")
            .setMessage(
                (if (en) "You will receive ${host.format(reward)} Multipliers.\n\n" else "Ты получишь ${host.format(reward)} множителей.\n\n") + resetDescription
            )
            .setNegativeButton(if (en) "CANCEL" else "ОТМЕНА", null)
            .setPositiveButton(if (en) "PRESTIGE" else "ПРЕСТИЖ") { _, _ ->
                host.game.completeMultiplicationPrestige(reward)
                host.gameRepository.save(host.game)
                Toast.makeText(
                    host.activity,
                    if (en) "+${host.format(reward)} Multipliers received" else "Получено множителей: +${host.format(reward)}",
                    Toast.LENGTH_LONG
                ).show()
                host.refresh()
            }.show()
    }
}
