package com.example.formularosta.presentation.tree

import android.app.Activity
import com.example.formularosta.domain.model.GameState
import com.example.formularosta.domain.model.tree.TreeNode
import com.example.formularosta.domain.repository.AchievementsRepository
import com.example.formularosta.domain.repository.GameRepository
import java.math.BigDecimal

/** Всё, что нужно ветвям дерева от экрана. */
interface TreeContentHost {
    val activity: Activity
    val game: GameState
    val currentNodes: List<TreeNode>
    val selectedSection: String
    val gameRepository: GameRepository
    val achievementsRepository: AchievementsRepository

    fun isEnglish(): Boolean
    fun format(value: BigDecimal): String
    fun refresh()
    fun showInfo(message: String)
    fun dp(value: Int): Int
    fun sectionTitle(section: String): String
    fun unlockTreeAchievement(id: String): Boolean
}
