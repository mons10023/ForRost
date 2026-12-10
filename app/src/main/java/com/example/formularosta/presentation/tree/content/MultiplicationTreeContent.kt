package com.example.formularosta.presentation.tree.content

import android.app.AlertDialog
import com.example.formularosta.domain.economy.multiplierPowerUpgradeCost
import com.example.formularosta.domain.economy.multiplierResonanceUpgradeCost
import com.example.formularosta.domain.economy.prestigeYieldUpgradeCost
import com.example.formularosta.domain.model.GameState
import com.example.formularosta.presentation.tree.TreeContentHost
import com.example.formularosta.presentation.tree.TreeNodeBuilder
import java.math.BigDecimal

/** Карточки и покупки ветви «Умножение». */
internal class MultiplicationTreeContent(private val host: TreeContentHost) {

    private fun builder() = TreeNodeBuilder(host.game, host.isEnglish(), host.selectedSection)

    fun showNode(id: String) {
        val en = host.isEnglish()
        val unlocked = host.game.multiplicationLabUnlocked
        val level: Int
        val max: Int
        val cost: BigDecimal
        val title: String
        val description: String

        when (id) {
            "prestige_yield" -> {
                level = host.game.prestigeYieldLevel
                max = 20
                cost = host.game.prestigeYieldUpgradeCost()
                title = if (en) "Prestige Yield" else "Доход престижа"
                description = if (en) "+15% Multipliers from each prestige level." else "Каждый уровень увеличивает награду за престиж на 15%."
            }
            "multiplier_power" -> {
                level = host.game.multiplierPowerLevel
                max = 20
                cost = host.game.multiplierPowerUpgradeCost()
                title = if (en) "Energy Link" else "Энергосвязь"
                description = if (en) "+2 to the permanent formula energy multiplier per level." else "Каждый уровень добавляет +2 к постоянному множителю энергии за формулы."
            }
            "multiplier_resonance" -> {
                level = host.game.multiplierResonanceLevel
                max = 10
                cost = host.game.multiplierResonanceUpgradeCost()
                title = if (en) "Prestige Echo" else "Эхо престижа"
                description = if (en) "Each level adds +2% to prestige yield for every prestige already completed (up to 50 counted prestiges)." else "Каждый уровень добавляет +2% к награде за престиж за каждый уже выполненный престиж (учитывается до 50 престижей)."
            }
            "keep_progress" -> {
                showKeepProgressNode()
                return
            }
            "multiplication_operation" -> {
                val operationCost = TreeNodeBuilder.MULTIPLICATION_OPERATION_COST
                val prerequisiteMet = unlocked && host.game.additionUnlocked
                val description = if (en) {
                    "Unlocks the × connection between neighbouring hexagons. Multiplication can then be used to build formulas on the main board."
                } else {
                    "Открывает знак × для соединения соседних шестиугольных клеток. После покупки умножение можно будет использовать при составлении формул на главном поле."
                }
                val prerequisiteText = if (prerequisiteMet) "" else if (en) {
                    "\n\nRequirement: unlock Addition in the First Stage tree and perform the first Multiplication Prestige."
                } else {
                    "\n\nТребование: открыть сложение (+) в дереве первого этапа и выполнить первый престиж умножения."
                }
                val message = description + prerequisiteText + "\n\n" +
                    (if (host.game.multiplicationUnlocked) {
                        if (en) "Already unlocked." else "Операция уже открыта."
                    } else if (en) {
                        "Cost: ${host.format(operationCost)} Multipliers.\nYou have: ${host.format(host.game.multipliers)}"
                    } else {
                        "Стоимость: ${host.format(operationCost)} множителей.\nУ тебя: ${host.format(host.game.multipliers)}"
                    })
                val builder = AlertDialog.Builder(host.activity)
                    .setTitle(if (en) "Unlock Multiplication" else "Открытие умножения")
                    .setMessage(message)
                    .setNegativeButton(if (en) "CLOSE" else "ЗАКРЫТЬ", null)
                if (prerequisiteMet && !host.game.multiplicationUnlocked && host.game.multipliers >= operationCost) {
                    builder.setPositiveButton(if (en) "UNLOCK" else "ОТКРЫТЬ") { _, _ ->
                        host.game.multipliers = host.game.multipliers.subtract(operationCost)
                        host.game.multiplicationUnlocked = true
                        host.gameRepository.save(host.game)
                        host.refresh()
                    }
                }
                builder.show()
                return
            }
            "multiplication_core" -> {
                host.showInfo(if (unlocked) {
                    if (en) "The Multiplication Laboratory is unlocked." else "Лаборатория умножения открыта."
                } else {
                    if (en) "Perform your first Multiplication Prestige to unlock this branch." else "Выполни первый престиж умножения, чтобы открыть эту ветвь."
                })
                return
            }
            else -> return
        }

        val tree = builder()
        val clickedNode = host.currentNodes.firstOrNull { it.id == id }
        val missingParentId = clickedNode?.parentIds?.firstOrNull { !tree.isTreeNodePurchased(it) }
        val missingParentTitle = missingParentId?.let { parentId ->
            host.currentNodes.firstOrNull { it.id == parentId }?.title ?: parentId
        }
        val prerequisitesMet = unlocked && missingParentId == null
        val isMaxed = level >= max

        val details = buildString {
            append(description)
            append("\n\n")
            append(if (en) "Level: $level/$max" else "Уровень: $level/$max")
            append("\n")
            append(if (en) "Next level cost: ${host.format(cost)} Multipliers" else "Стоимость следующего уровня: ${host.format(cost)} множителей")
            append("\n")
            append(if (en) "Available: ${host.format(host.game.multipliers)} Multipliers" else "Доступно: ${host.format(host.game.multipliers)} множителей")
            if (!unlocked) {
                append("\n\n")
                append(if (en) "Requirement: perform the first Multiplication Prestige to unlock the laboratory." else "Требование: выполни первый престиж умножения, чтобы открыть лабораторию.")
            } else if (missingParentTitle != null) {
                append("\n\n")
                append(if (en) "Previous research required: $missingParentTitle." else "Сначала необходимо купить предыдущее улучшение: «$missingParentTitle».")
            }
            if (isMaxed) {
                append("\n\n")
                append(if (en) "Maximum level reached." else "Достигнут максимальный уровень.")
            }
        }

        val builder = AlertDialog.Builder(host.activity)
            .setTitle(title)
            .setMessage(details)
            .setNegativeButton(if (en) "CLOSE" else "ЗАКРЫТЬ", null)
        if (prerequisitesMet && !isMaxed && host.game.multipliers >= cost) {
            builder.setPositiveButton(if (en) "BUY" else "КУПИТЬ") { _, _ ->
                purchase(id, cost)
            }
        }
        builder.show()
    }

    private fun showKeepProgressNode() {
        val en = host.isEnglish()
        val cost = BigDecimal.valueOf(GameState.KEEP_PROGRESS_COST)
        if (host.game.keepProgressAfterPrestige) {
            host.showInfo(if (en) "Already purchased. Ordinary progress is preserved after prestige." else "Уже куплено. Обычный прогресс сохраняется после престижа.")
            return
        }
        val prerequisiteMet = host.game.multiplicationLabUnlocked && host.game.multiplierResonanceLevel > 0
        val message = buildString {
            append(if (en) {
                "Unique technology. Preserves ordinary upgrades and unlocked digits after Multiplication Prestige. Energy is still spent."
            } else {
                "Уникальная технология. Сохраняет обычные улучшения и открытые цифры после престижа умножения. Энергия при этом всё равно расходуется."
            })
            append("\n\n")
            append(if (en) "Cost: ${host.format(cost)} Multipliers." else "Стоимость: ${host.format(cost)} множителей.")
            append("\n")
            append(if (en) "Available: ${host.format(host.game.multipliers)} Multipliers." else "Доступно: ${host.format(host.game.multipliers)} множителей.")
            if (!prerequisiteMet) {
                append("\n\n")
                append(if (en) "Requirement: unlock the Multiplication Laboratory and purchase at least one Prestige Echo level." else "Требование: открыть лабораторию умножения и купить хотя бы один уровень «Эхо престижа». ")
            }
        }
        val builder = AlertDialog.Builder(host.activity)
            .setTitle(if (en) "Preserve Progress" else "Сохранение прогресса")
            .setMessage(message)
            .setNegativeButton(if (en) "CLOSE" else "ЗАКРЫТЬ", null)
        if (prerequisiteMet && host.game.multipliers >= cost) {
            builder.setPositiveButton(if (en) "BUY" else "КУПИТЬ") { _, _ ->
                host.game.multipliers = host.game.multipliers.subtract(cost)
                host.game.keepProgressAfterPrestige = true
                host.gameRepository.save(host.game)
                host.refresh()
            }
        }
        builder.show()
    }

    private fun purchase(id: String, cost: BigDecimal) {
        if (host.game.multipliers < cost) {
            host.showInfo(if (host.isEnglish()) "Not enough Multipliers." else "Недостаточно множителей.")
            return
        }
        host.game.multipliers = host.game.multipliers.subtract(cost)
        when (id) {
            "prestige_yield" -> host.game.prestigeYieldLevel++
            "multiplier_power" -> host.game.multiplierPowerLevel++
            "multiplier_resonance" -> host.game.multiplierResonanceLevel++
            "automation_efficiency" -> host.game.automationEfficiencyLevel++
        }
        host.gameRepository.save(host.game)
        host.refresh()
    }
}
