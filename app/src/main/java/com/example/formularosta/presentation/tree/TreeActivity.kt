package com.example.formularosta.presentation.tree

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.formularosta.FormulaRostaApp
import com.example.formularosta.R
import com.example.formularosta.core.format.NumberFormatter
import com.example.formularosta.domain.economy.multipliersPerSecond
import com.example.formularosta.domain.model.GameState
import com.example.formularosta.domain.model.tree.TreeNode
import com.example.formularosta.domain.repository.AchievementsRepository
import com.example.formularosta.domain.repository.GameRepository
import com.example.formularosta.domain.repository.SettingsRepository
import com.example.formularosta.presentation.common.PassiveProductionTicker
import com.example.formularosta.presentation.tree.content.ContractTreeContent
import com.example.formularosta.presentation.tree.content.DivisionTreeContent
import com.example.formularosta.presentation.tree.content.FirstStageTreeContent
import com.example.formularosta.presentation.tree.content.FutureTreeContent
import com.example.formularosta.presentation.tree.content.MultiplicationTreeContent
import com.example.formularosta.presentation.widget.ResearchTreeView
import java.math.BigDecimal

class TreeActivity : Activity(), TreeContentHost {

    override val activity: Activity get() = this
    override lateinit var game: GameState
    override var currentNodes: List<TreeNode> = emptyList()
    override var selectedSection = SECTION_FIRST_STAGE

    private lateinit var tree: ResearchTreeView
    private lateinit var tabsContainer: LinearLayout
    private lateinit var titleText: TextView
    private lateinit var resourceText: TextView
    private lateinit var descriptionText: TextView
    private lateinit var treeContainer: FrameLayout
    private var productionTicker: PassiveProductionTicker? = null

    override val gameRepository: GameRepository
        get() = (application as FormulaRostaApp).container.gameRepository
    override val achievementsRepository: AchievementsRepository
        get() = (application as FormulaRostaApp).container.achievementsRepository
    private val settingsRepository: SettingsRepository
        get() = (application as FormulaRostaApp).container.settingsRepository

    private val firstStageContent by lazy { FirstStageTreeContent(this) }
    private val multiplicationContent by lazy { MultiplicationTreeContent(this) }
    private val contractContent by lazy { ContractTreeContent(this) }
    private val divisionContent by lazy { DivisionTreeContent(this) }
    private val futureContent by lazy { FutureTreeContent(this) }

    private val sections = listOf(
        SECTION_FIRST_STAGE,
        SECTION_MULTIPLICATION,
        SECTION_CONTRACTS,
        SECTION_DIVISION,
        SECTION_POWERS,
        SECTION_ROOTS
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tree)

        val treeRoot = findViewById<View>(R.id.treeRoot)
        val treeLeft = treeRoot.paddingLeft
        val treeTop = treeRoot.paddingTop
        val treeRight = treeRoot.paddingRight
        val treeBottom = treeRoot.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(treeRoot) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                treeLeft + bars.left,
                treeTop + bars.top,
                treeRight + bars.right,
                treeBottom + bars.bottom
            )
            insets
        }

        game = gameRepository.load()
        selectedSection = intent.getStringExtra(EXTRA_SECTION)
            ?.takeIf { it in sections }
            ?: SECTION_FIRST_STAGE
        tabsContainer = findViewById(R.id.treeTabsContainer)
        titleText = findViewById(R.id.treeTitle)
        resourceText = findViewById(R.id.treeResourceText)
        descriptionText = findViewById(R.id.treeDescription)
        treeContainer = findViewById(R.id.treeCanvasContainer)

        tree = ResearchTreeView(this) { settingsRepository.isEnglish() }
        treeContainer.addView(
            tree,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        tree.onNodeClick = ::onNodeClick

        findViewById<Button>(R.id.treeCenterButton).setOnClickListener {
            tree.resetView()
        }
        findViewById<Button>(R.id.treeBackButton).setOnClickListener {
            finish()
        }

        buildSectionTabs()
        refresh()
    }

    override fun onResume() {
        super.onResume()
        if (::tree.isInitialized) {
            game = gameRepository.load()
            gameRepository.applyOfflineProgress(game)
            refresh()

            productionTicker?.stop(saveProgress = false)
            productionTicker = PassiveProductionTicker(
                gameRepository = gameRepository,
                settingsRepository = settingsRepository,
                currentGame = { game },
                onProductionUpdated = { refreshResourceText() }
            ).also { it.start() }
        }
    }

    override fun onPause() {
        productionTicker?.stop(saveProgress = true)
        productionTicker = null
        super.onPause()
    }

    private fun buildSectionTabs() {
        tabsContainer.removeAllViews()
        sections.forEach { section ->
            val button = Button(this).apply {
                text = sectionTitle(section)
                isAllCaps = false
                textSize = 11f
                setTextColor(Color.WHITE)
                minimumHeight = dp(42)
                setPadding(dp(12), 0, dp(12), 0)
                background = tabBackground(section == selectedSection)
                setOnClickListener {
                    selectedSection = section
                    refresh()
                }
            }
            tabsContainer.addView(
                button,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    dp(42)
                ).apply {
                    marginEnd = dp(7)
                }
            )
        }
    }

    private fun refreshResourceText() {
        if (!::resourceText.isInitialized || !::game.isInitialized) return
        val en = isEnglish()
        resourceText.text = when (selectedSection) {
            SECTION_FIRST_STAGE -> if (en) {
                "Energy: ${format(game.energy)}"
            } else {
                "Энергия: ${format(game.energy)}"
            }
            SECTION_CONTRACTS -> if (en) {
                "Research Tokens: ${format(game.researchTokens)}"
            } else {
                "Жетоны исследований: ${format(game.researchTokens)}"
            }
            else -> if (en) {
                "Multipliers: ${format(game.multipliers)}" +
                    if (game.multipliersPerSecond > BigDecimal.ZERO) " · +${format(game.multipliersPerSecond)}/sec" else ""
            } else {
                "Множители: ${format(game.multipliers)}" +
                    if (game.multipliersPerSecond > BigDecimal.ZERO) " · +${format(game.multipliersPerSecond)}/сек" else ""
            }
        }
    }

    override fun refresh() {
        val en = isEnglish()
        buildSectionTabs()

        titleText.text = sectionTitle(selectedSection).uppercase(
            if (en) java.util.Locale.US else java.util.Locale("ru", "RU")
        )
        refreshResourceText()

        when (selectedSection) {
            SECTION_FIRST_STAGE -> {
                descriptionText.text = if (en) {
                    "First stage research. Buy upgrades with Energy. Circles can be upgraded several times; hexagons are one-time unlocks."
                } else {
                    "Исследования первого этапа. Покупай улучшения за энергию: они расширяют поле, открывают цифры и усиливают награду за формулы. Круглые узлы можно улучшать несколько раз, шестиугольники открывают возможность один раз."
                }
                setTreeNodes(nodeBuilder().firstStageNodes())
            }
            SECTION_MULTIPLICATION -> {
                descriptionText.text = if (en) {
                    if (game.multiplicationLabUnlocked) {
                        "Multiplication research is purchased with Multipliers. These permanent technologies improve prestige yield and formula Energy. Trials are now opened from a separate button inside the Multiplication Laboratory."
                    } else {
                        "This branch becomes available after your first Multiplication Prestige. You can inspect the nodes now, but purchases remain locked."
                    }
                } else {
                    if (game.multiplicationLabUnlocked) {
                        "Исследования умножения покупаются за множители. Они усиливают доход престижа и энергию за формулы. Испытания теперь находятся отдельной кнопкой внутри лаборатории умножения."
                    } else {
                        "Эта ветвь откроется после первого престижа умножения. Пока можно посмотреть узлы, но покупки закрыты."
                    }
                }
                setTreeNodes(nodeBuilder().multiplicationNodes())
            }
            SECTION_CONTRACTS -> {
                descriptionText.text = if (en) {
                    "Tasks and trials earn Research Tokens. Spend them here to improve task rewards, trial rewards and trial time."
                } else {
                    "За задания и испытания выдаются жетоны исследований. Трать их здесь, чтобы улучшать награды заданий, награды испытаний и время на прохождение."
                }
                setTreeNodes(nodeBuilder().contractNodes())
            }
            SECTION_DIVISION -> {
                descriptionText.text = if (en) {
                    "Division is temporarily unavailable. Its research nodes are shown for preview and cannot be purchased yet."
                } else {
                    "Деление пока закрыто. Узлы показаны для ознакомления, но открыть операцию и купить исследования пока нельзя."
                }
                setTreeNodes(nodeBuilder().divisionNodes())
            }
            SECTION_POWERS -> {
                descriptionText.text = if (en) {
                    "Unlock the power operation in this branch to use ^ between neighbouring hexagons."
                } else {
                    "Открой операцию степени в этой ветви, чтобы использовать знак ^ между соседними шестиугольниками."
                }
                setTreeNodes(nodeBuilder().futureLabNodes(SECTION_POWERS))
            }
            SECTION_ROOTS -> {
                descriptionText.text = if (en) {
                    "Unlock the root operation in this branch to use √ between neighbouring hexagons."
                } else {
                    "Открой операцию корня в этой ветви, чтобы использовать знак √ между соседними шестиугольниками."
                }
                setTreeNodes(nodeBuilder().futureLabNodes(SECTION_ROOTS))
            }
        }
    }

    private fun nodeBuilder() = TreeNodeBuilder(game, isEnglish(), selectedSection)

    private fun setTreeNodes(nodes: List<TreeNode>) {
        currentNodes = nodes
        tree.setNodes(nodes)
    }

    private fun isTreeNodePurchased(id: String): Boolean = nodeBuilder().isTreeNodePurchased(id)

    private fun onNodeClick(nodeId: String) {
        val en = isEnglish()
        val clickedNode = currentNodes.firstOrNull { it.id == nodeId }
        val missingParent = clickedNode?.parentIds
            ?.firstOrNull { !isTreeNodePurchased(it) }

        // В ветке умножения не скрываем карточку улучшения из-за зависимости:
        // игрок должен видеть описание, эффект, уровень и стоимость даже у закрытого узла.
        // Покупка при этом всё равно будет запрещена, пока родитель не открыт.
        if (missingParent != null && selectedSection != SECTION_MULTIPLICATION) {
            val parentTitle = currentNodes.firstOrNull { it.id == missingParent }?.title
                ?: missingParent
            showInfo(
                if (en) "Unlock '$parentTitle' first. This node depends on it."
                else "Сначала открой узел «$parentTitle». Следующее улучшение зависит от него."
            )
            return
        }

        when (selectedSection) {
            SECTION_FIRST_STAGE -> firstStageContent.showNode(nodeId)
            SECTION_MULTIPLICATION -> multiplicationContent.showNode(nodeId)
            SECTION_CONTRACTS -> contractContent.showNode(nodeId)
            SECTION_DIVISION -> divisionContent.showNode()
            SECTION_POWERS, SECTION_ROOTS -> futureContent.showNode(nodeId)
        }
    }

    override fun unlockTreeAchievement(id: String): Boolean {
        val unlockedNow = achievementsRepository.unlock(id)
        if (unlockedNow) {
            game.unlockedAchievementIds = achievementsRepository.unlocked().toSet()
        }
        return unlockedNow
    }

    private fun tabBackground(selected: Boolean) = GradientDrawable().apply {
        setColor(if (selected) Color.rgb(64, 42, 105) else Color.rgb(32, 41, 84))
        cornerRadius = dp(14).toFloat()
        setStroke(dp(1), if (selected) Color.rgb(240, 56, 255) else Color.rgb(64, 75, 120))
    }

    override fun showInfo(message: String) {
        AlertDialog.Builder(this)
            .setMessage(message)
            .setPositiveButton(if (isEnglish()) "OK" else "ПОНЯТНО", null)
            .show()
    }

    override fun sectionTitle(section: String): String {
        val en = isEnglish()
        return when (section) {
            SECTION_FIRST_STAGE -> if (en) "First stage" else "Первый этап"
            SECTION_MULTIPLICATION -> if (en) "× Multiplication" else "× Умножение"
            SECTION_CONTRACTS -> if (en) "◆ Tasks & Trials" else "◆ Задания и испытания"
            SECTION_DIVISION -> if (en) "÷ Division" else "÷ Деление"
            SECTION_POWERS -> if (en) "xʸ Powers" else "xʸ Степени"
            SECTION_ROOTS -> if (en) "√ Roots" else "√ Корни"
            else -> section
        }
    }

    override fun format(value: BigDecimal): String = NumberFormatter.format(value, this)
    override fun isEnglish() = settingsRepository.isEnglish()
    override fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        const val EXTRA_SECTION = "extra_section"
        const val SECTION_FIRST_STAGE = "first"
        const val SECTION_MULTIPLICATION = "multiplication"
        const val SECTION_CONTRACTS = "contracts"
        const val SECTION_DIVISION = "division"
        const val SECTION_POWERS = "powers"
        const val SECTION_ROOTS = "roots"
    }
}
