package com.example.formularosta.presentation.tree.content

import android.app.AlertDialog
import com.example.formularosta.domain.economy.taskTokenUpgradeCost
import com.example.formularosta.domain.economy.tokenEfficiencyUpgradeCost
import com.example.formularosta.domain.economy.trialTimeUpgradeCost
import com.example.formularosta.domain.economy.trialTokenUpgradeCost
import com.example.formularosta.presentation.tree.TreeContentHost
import java.math.BigDecimal

/** Карточки и покупки ветви «Задания и испытания». */
internal class ContractTreeContent(private val host: TreeContentHost) {

    fun showNode(id: String) {
        val en = host.isEnglish()
        val level: Int
        val maxLevel: Int
        val cost: BigDecimal
        val title: String
        val description: String
        when (id) {
            "contracts_core" -> {
                host.showInfo(if (en) "Tasks and Multiplication Trials award Research Tokens. Spend them on this tree." else "За задания и испытания умножения выдаются жетоны исследований. Трать их на улучшения этой ветви.")
                return
            }
            "task_token_reward" -> {
                level = host.game.taskTokenUpgradeLevel; maxLevel = 5; cost = host.game.taskTokenUpgradeCost()
                title = if (en) "Task Rewards" else "Награды заданий"
                description = if (en) "+1 Research Token for each completed task per level." else "Каждый уровень добавляет +1 жетон исследований за каждое выполненное задание."
            }
            "trial_token_reward" -> {
                level = host.game.trialTokenUpgradeLevel; maxLevel = 5; cost = host.game.trialTokenUpgradeCost()
                title = if (en) "Trial Rewards" else "Награды испытаний"
                description = if (en) "+1 Research Token for each completed Multiplication Trial per level." else "Каждый уровень добавляет +1 жетон исследований за каждое пройденное испытание умножения."
            }
            "trial_time" -> {
                level = host.game.trialTimeUpgradeLevel; maxLevel = 3; cost = host.game.trialTimeUpgradeCost()
                title = if (en) "Extra Time" else "Запас времени"
                description = if (en) "+5 seconds to the time limit of every Multiplication Trial per level." else "Каждый уровень добавляет 5 секунд ко времени на каждое испытание умножения."
            }
            "token_efficiency" -> {
                level = host.game.tokenEfficiencyUpgradeLevel; maxLevel = 5; cost = host.game.tokenEfficiencyUpgradeCost()
                title = if (en) "Token Efficiency" else "Эффективность жетонов"
                description = if (en) "+10% Research Tokens from tasks and trials per level." else "Каждый уровень увеличивает получение жетонов исследований за задания и испытания на 10%."
            }
            else -> return
        }

        if (level >= maxLevel) {
            host.showInfo(if (en) "$title is at maximum level." else "Улучшение «$title» достигло максимального уровня.")
            return
        }
        val message = "$description\n\n" +
            (if (en) "Level: $level/$maxLevel\nCost: ${host.format(cost)} Research Tokens\nBalance: ${host.format(host.game.researchTokens)}"
             else "Уровень: $level/$maxLevel\nСтоимость: ${host.format(cost)} жетонов исследований\nБаланс: ${host.format(host.game.researchTokens)}")
        val builder = AlertDialog.Builder(host.activity)
            .setTitle(title)
            .setMessage(message)
            .setNegativeButton(if (en) "CLOSE" else "ЗАКРЫТЬ", null)
        if (host.game.researchTokens >= cost) {
            builder.setPositiveButton(if (en) "BUY" else "КУПИТЬ") { _, _ ->
                purchase(id, cost)
            }
        }
        builder.show()
    }

    private fun purchase(id: String, cost: BigDecimal) {
        if (host.game.researchTokens < cost) {
            host.showInfo(if (host.isEnglish()) "Not enough Research Tokens." else "Недостаточно жетонов исследований.")
            return
        }
        host.game.researchTokens = host.game.researchTokens.subtract(cost)
        when (id) {
            "task_token_reward" -> host.game.taskTokenUpgradeLevel++
            "trial_token_reward" -> host.game.trialTokenUpgradeLevel++
            "trial_time" -> host.game.trialTimeUpgradeLevel++
            "token_efficiency" -> host.game.tokenEfficiencyUpgradeLevel++
        }
        host.gameRepository.save(host.game)
        host.refresh()
    }
}
