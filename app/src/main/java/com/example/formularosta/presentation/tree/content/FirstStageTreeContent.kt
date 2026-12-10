package com.example.formularosta.presentation.tree.content

import android.app.AlertDialog
import android.widget.Toast
import com.example.formularosta.presentation.tree.TreeContentHost
import com.example.formularosta.presentation.tree.TreeNodeBuilder

/** Карточки и покупки ветви «Первый этап». */
internal class FirstStageTreeContent(private val host: TreeContentHost) {

    private fun builder() = TreeNodeBuilder(host.game, host.isEnglish(), host.selectedSection)

    fun showNode(id: String) {
        val en = host.isEnglish()
        if (id == "core") {
            host.showInfo(
                if (en) "The First Stage tree contains the starting upgrades paid for with Energy. These upgrades are reset by Multiplication Prestige unless Preserve Progress has been purchased."
                else "В дереве первого этапа находятся начальные улучшения за энергию. Они сбрасываются при престиже умножения, если не куплена технология «Сохранение прогресса»."
            )
            return
        }
        val tree = builder()
        val level = tree.firstStageLevel(id)
        val maxLevel = tree.firstStageMaxLevel(id)
        val cost = tree.firstStageCost(id)
        val title = tree.firstStageTitle(id)
        val description = tree.firstStageDescription(id)
        val alreadyOwned = when (id) {
            "addition" -> host.game.additionUnlocked
            else -> level >= maxLevel
        }
        val purchaseable = id in TreeNodeBuilder.FIRST_STAGE_PURCHASES &&
            !alreadyOwned && host.game.energy >= cost
        val message = buildString {
            append(description)
            append("\n\n")
            if (id in TreeNodeBuilder.FIRST_STAGE_PURCHASES) {
                append(if (en) "Level: " else "Уровень: ")
                append(level)
                append("/")
                append(maxLevel)
                append("\n")
                append(if (en) "Cost: " else "Стоимость: ")
                append(host.format(cost))
                append(if (en) " energy" else " энергии")
            } else {
                append(if (en) "This node is unlocked through the laboratory prestige." else "Этот узел открывается через престиж лаборатории.")
            }
        }

        val dialog = AlertDialog.Builder(host.activity)
            .setTitle(title)
            .setMessage(message)
            .setNegativeButton(if (en) "CLOSE" else "ЗАКРЫТЬ", null)

        if (purchaseable) {
            dialog.setPositiveButton(if (en) "BUY" else "КУПИТЬ") { _, _ ->
                purchase(id)
            }
        }
        dialog.show()
    }

    private fun purchase(id: String) {
        val tree = builder()
        val price = tree.firstStageCost(id)
        if (id !in TreeNodeBuilder.FIRST_STAGE_PURCHASES || price <= java.math.BigDecimal.ZERO || host.game.energy < price) return

        host.game.energy = host.game.energy.subtract(price)
        when (id) {
            "digit" -> host.game.maxUnlockedDigit = (host.game.maxUnlockedDigit + 1).coerceAtMost(9)
            "length" -> host.game.maxNumberDigits = (host.game.maxNumberDigits + 1).coerceAtMost(9)
            "power" -> host.game.powerLevel++
            "auto" -> host.game.autoLevel++
            "generator" -> host.game.generatorBoostLevel++
            "bonus" -> host.game.operationBonusLevel++
            "energy_core" -> host.game.energyCoreLevel++
            "formula_resonance" -> host.game.formulaResonanceLevel++
            "generator_efficiency" -> host.game.generatorEfficiencyLevel++
            "field_expansion" -> host.game.expandHexField()
            "addition" -> host.game.additionUnlocked = true
            "cell_synergy" -> host.game.cellSynergyLevel++
            "formula_focus" -> host.game.formulaFocusLevel++
            "generator_reserve" -> host.game.generatorReserveLevel++
            "growth_discount" -> host.game.growthDiscountLevel++
        }

        host.gameRepository.save(host.game)
        if (host.unlockTreeAchievement("first_upgrade")) {
            val title = if (host.isEnglish()) "Shop therapy" else "Купил — значит надо"
            Toast.makeText(
                host.activity,
                if (host.isEnglish()) "Achievement unlocked: 🛠️ $title" else "Достижение получено: 🛠️ $title",
                Toast.LENGTH_LONG
            ).show()
        }
        if (id == "digit" && host.game.maxUnlockedDigit >= 9 &&
            host.unlockTreeAchievement("all_digits")
        ) {
            Toast.makeText(
                host.activity,
                if (host.isEnglish()) "Achievement unlocked: 🔓 Full digit alphabet"
                else "Достижение получено: 🔓 Весь алфавит открыт",
                Toast.LENGTH_LONG
            ).show()
        }
        host.refresh()
    }
}
