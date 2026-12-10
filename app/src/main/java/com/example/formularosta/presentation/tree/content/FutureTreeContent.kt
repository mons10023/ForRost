package com.example.formularosta.presentation.tree.content

import android.app.AlertDialog
import com.example.formularosta.presentation.tree.TreeContentHost
import com.example.formularosta.presentation.tree.TreeNodeBuilder
import java.math.BigDecimal

/** Предпросмотр будущих ветвей «Степени» и «Корни». */
internal class FutureTreeContent(private val host: TreeContentHost) {

    fun showNode(id: String) {
        val powers = host.selectedSection == com.example.formularosta.presentation.tree.TreeActivity.SECTION_POWERS
        val en = host.isEnglish()
        val unlocked = if (powers) host.game.powersUnlocked else host.game.rootsUnlocked
        val prerequisiteUnlocked = if (powers) {
            host.game.additionUnlocked && host.game.multiplicationUnlocked && host.game.divisionUnlocked
        } else {
            host.game.additionUnlocked && host.game.multiplicationUnlocked && host.game.divisionUnlocked && host.game.powersUnlocked
        }
        val cost = if (powers) TreeNodeBuilder.POWERS_OPERATION_COST else TreeNodeBuilder.ROOTS_OPERATION_COST
        val title = if (powers) {
            if (en) "Unlock Powers" else "Открытие степеней"
        } else {
            if (en) "Unlock Roots" else "Открытие корней"
        }
        val symbol = if (powers) "^" else "√"
        if (id == "future_core") {
            host.showInfo(
                if (en) "${host.sectionTitle(host.selectedSection)} research branch."
                else "Ветвь исследований: ${host.sectionTitle(host.selectedSection)}."
            )
            return
        }
        if (!prerequisiteUnlocked) {
            val prerequisite = if (powers) {
                if (en) "Unlock Division first." else "Сначала открой деление (÷) в дереве деления."
            } else {
                if (en) "Unlock Powers first." else "Сначала открой степени в соответствующем дереве."
            }
            host.showInfo(prerequisite)
            return
        }
        showOperationUnlockNode(
            title = title,
            description = if (en) "Unlocks the $symbol operation for connecting neighbouring hexagons." else "Открывает операцию $symbol для соединения соседних шестиугольных клеток.",
            cost = cost,
            isUnlocked = unlocked
        ) {
            if (powers) host.game.powersUnlocked = true else host.game.rootsUnlocked = true
        }
    }

    private fun showOperationUnlockNode(
        title: String,
        description: String,
        cost: BigDecimal,
        isUnlocked: Boolean,
        unlock: () -> Unit
    ) {
        val en = host.isEnglish()
        if (isUnlocked) {
            host.showInfo(if (en) "$title is already unlocked." else "$title уже открыто.")
            return
        }
        val message = "$description\n\n" + if (en) {
            "Cost: ${host.format(cost)} multipliers."
        } else {
            "Стоимость: ${host.format(cost)} множителей."
        }
        val builder = AlertDialog.Builder(host.activity)
            .setTitle(title)
            .setMessage(message)
            .setNegativeButton(if (en) "CLOSE" else "ЗАКРЫТЬ", null)
        if (host.game.multipliers >= cost) {
            builder.setPositiveButton(if (en) "UNLOCK" else "ОТКРЫТЬ") { _, _ ->
                host.game.multipliers = host.game.multipliers.subtract(cost)
                unlock()
                host.gameRepository.save(host.game)
                host.refresh()
            }
        }
        builder.show()
    }
}
