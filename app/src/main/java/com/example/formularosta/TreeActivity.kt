package com.example.formularosta

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.math.BigDecimal
import java.math.RoundingMode

class TreeActivity : Activity() {

    private lateinit var game: GameState
    private lateinit var tree: ResearchTreeView
    private lateinit var tabsContainer: LinearLayout
    private lateinit var titleText: TextView
    private lateinit var resourceText: TextView
    private lateinit var descriptionText: TextView
    private lateinit var treeContainer: FrameLayout
    private var currentNodes: List<TreeNode> = emptyList()
    private var productionTicker: PassiveProductionTicker? = null

    private var selectedSection = SECTION_FIRST_STAGE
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

        game = GameStorage.load(this)
        selectedSection = intent.getStringExtra(EXTRA_SECTION)
            ?.takeIf { it in sections }
            ?: SECTION_FIRST_STAGE
        tabsContainer = findViewById(R.id.treeTabsContainer)
        titleText = findViewById(R.id.treeTitle)
        resourceText = findViewById(R.id.treeResourceText)
        descriptionText = findViewById(R.id.treeDescription)
        treeContainer = findViewById(R.id.treeCanvasContainer)

        tree = ResearchTreeView(this)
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
            game = GameStorage.load(this)
            GameStorage.applyOfflineProgress(this, game)
            refresh()

            productionTicker?.stop(saveProgress = false)
            productionTicker = PassiveProductionTicker(
                context = this,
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

    private fun refresh() {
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
                setTreeNodes(firstStageNodes())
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
                setTreeNodes(multiplicationNodes())
            }
            SECTION_CONTRACTS -> {
                descriptionText.text = if (en) {
                    "Tasks and trials earn Research Tokens. Spend them here to improve task rewards, trial rewards and trial time."
                } else {
                    "За задания и испытания выдаются жетоны исследований. Трать их здесь, чтобы улучшать награды заданий, награды испытаний и время на прохождение."
                }
                setTreeNodes(contractNodes())
            }
            SECTION_DIVISION -> {
                descriptionText.text = if (en) {
                    "Division is temporarily unavailable. Its research nodes are shown for preview and cannot be purchased yet."
                } else {
                    "Деление пока закрыто. Узлы показаны для ознакомления, но открыть операцию и купить исследования пока нельзя."
                }
                setTreeNodes(divisionNodes())
            }
            SECTION_POWERS -> {
                descriptionText.text = if (en) {
                    "Unlock the power operation in this branch to use ^ between neighbouring hexagons."
                } else {
                    "Открой операцию степени в этой ветви, чтобы использовать знак ^ между соседними шестиугольниками."
                }
                setTreeNodes(futureLabNodes(SECTION_POWERS))
            }
            SECTION_ROOTS -> {
                descriptionText.text = if (en) {
                    "Unlock the root operation in this branch to use √ between neighbouring hexagons."
                } else {
                    "Открой операцию корня в этой ветви, чтобы использовать знак √ между соседними шестиугольниками."
                }
                setTreeNodes(futureLabNodes(SECTION_ROOTS))
            }
        }
    }

    /** Первое дерево содержит ровно 15 покупаемых улучшений + центральное ядро. */
    private fun firstStageNodes(): List<TreeNode> {
        val accent = Color.rgb(240, 56, 255)
        val energy = game.energy
        val nodes = mutableListOf<TreeNode>()

        nodes += node(
            "core",
            if (isEnglish()) "FIRST STAGE" else "ПЕРВЫЙ ЭТАП",
            0f, 0f,
            TreeNodeShape.HEXAGON,
            TreeNodeState.PURCHASED,
            accent,
            parentIds = emptyList()
        )

        // Ветка конструктора: расширение поля -> цифры -> разрядность -> синергия клеток.
        nodes += repeatNode(
            "field_expansion", if (isEnglish()) "FIELD EXPANSION" else "РАСШИРЕНИЕ ПОЛЯ",
            -235f, -175f, TreeNodeShape.CIRCLE,
            (game.fieldRadius - 1).coerceAtLeast(0), HexBoardData.MAX_RADIUS - 1,
            firstStageCost("field_expansion"), energy, accent,
            parentIds = listOf("core")
        )
        nodes += repeatNode(
            "digit", if (isEnglish()) "NEW DIGITS" else "НОВЫЕ ЦИФРЫ",
            -455f, -300f, TreeNodeShape.CIRCLE,
            (game.maxUnlockedDigit - 1).coerceAtLeast(0), 8,
            firstStageCost("digit"), energy, accent,
            parentIds = listOf("field_expansion")
        )
        nodes += repeatNode(
            "length", if (isEnglish()) "NUMBER CAPACITY" else "РАЗРЯДНОСТЬ ЧИСЕЛ",
            -675f, -175f, TreeNodeShape.CIRCLE,
            (game.maxNumberDigits - 2).coerceAtLeast(0), 7,
            firstStageCost("length"), energy, accent,
            parentIds = listOf("digit")
        )
        nodes += repeatNode(
            "cell_synergy", if (isEnglish()) "CELL SYNERGY" else "СИНЕРГИЯ КЛЕТОК",
            -895f, -300f, TreeNodeShape.CIRCLE,
            game.cellSynergyLevel, 5,
            firstStageCost("cell_synergy"), energy, accent,
            parentIds = listOf("length")
        )

        // Ветка математики: сложение -> награда -> сложность -> резонанс -> фокус формул.
        nodes += oneTimeNode(
            "addition", if (isEnglish()) "ADDITION +" else "СЛОЖЕНИЕ +",
            235f, -175f, !game.additionUnlocked,
            firstStageCost("addition"), energy, accent,
            parentIds = listOf("core")
        )
        nodes += repeatNode(
            "power", if (isEnglish()) "REWARD BOOST" else "УСИЛИТЕЛЬ НАГРАДЫ",
            455f, -300f, TreeNodeShape.CIRCLE,
            game.powerLevel, 20,
            firstStageCost("power"), energy, accent,
            parentIds = listOf("addition")
        )
        nodes += repeatNode(
            "bonus", if (isEnglish()) "COMPLEXITY" else "СЛОЖНОСТЬ ФОРМУЛ",
            675f, -175f, TreeNodeShape.CIRCLE,
            game.operationBonusLevel, 20,
            firstStageCost("bonus"), energy, accent,
            parentIds = listOf("power")
        )
        nodes += repeatNode(
            "formula_resonance", if (isEnglish()) "RESONANCE" else "РЕЗОНАНС ФОРМУЛ",
            895f, -300f, TreeNodeShape.CIRCLE,
            game.formulaResonanceLevel, 10,
            firstStageCost("formula_resonance"), energy, accent,
            parentIds = listOf("bonus")
        )
        nodes += repeatNode(
            "formula_focus", if (isEnglish()) "FORMULA FOCUS" else "ФОКУС ФОРМУЛ",
            1115f, -175f, TreeNodeShape.CIRCLE,
            game.formulaFocusLevel, 10,
            firstStageCost("formula_focus"), energy, accent,
            parentIds = listOf("formula_resonance")
        )

        // Ветка производства: генератор -> турбо -> эффективность -> энергоядро -> резерв.
        nodes += repeatNode(
            "auto", if (isEnglish()) "GENERATOR" else "ГЕНЕРАТОР",
            235f, 190f, TreeNodeShape.CIRCLE,
            game.autoLevel, 20,
            firstStageCost("auto"), energy, accent,
            parentIds = listOf("core")
        )
        nodes += repeatNode(
            "generator", if (isEnglish()) "TURBO" else "ТУРБОГЕНЕРАТОР",
            455f, 315f, TreeNodeShape.CIRCLE,
            game.generatorBoostLevel, 20,
            firstStageCost("generator"), energy, accent,
            parentIds = listOf("auto")
        )
        nodes += repeatNode(
            "generator_efficiency", if (isEnglish()) "EFFICIENCY" else "ЭФФЕКТИВНОСТЬ",
            675f, 190f, TreeNodeShape.CIRCLE,
            game.generatorEfficiencyLevel, 10,
            firstStageCost("generator_efficiency"), energy, accent,
            parentIds = listOf("generator")
        )
        nodes += repeatNode(
            "energy_core", if (isEnglish()) "ENERGY CORE" else "ЭНЕРГОЯДРО",
            895f, 315f, TreeNodeShape.CIRCLE,
            game.energyCoreLevel, 10,
            firstStageCost("energy_core"), energy, accent,
            parentIds = listOf("generator_efficiency")
        )
        nodes += repeatNode(
            "generator_reserve", if (isEnglish()) "GENERATOR RESERVE" else "РЕЗЕРВ ГЕНЕРАТОРА",
            1115f, 190f, TreeNodeShape.CIRCLE,
            game.generatorReserveLevel, 10,
            firstStageCost("generator_reserve"), energy, accent,
            parentIds = listOf("energy_core")
        )

        // Экономическая ветвь доступна сразу и постепенно удешевляет остальные покупки.
        nodes += repeatNode(
            "growth_discount", if (isEnglish()) "COST REDUCTION" else "ЭКОНОМИЯ ЭНЕРГИИ",
            -235f, 205f, TreeNodeShape.CIRCLE,
            game.growthDiscountLevel, 5,
            firstStageCost("growth_discount"), energy, accent,
            parentIds = listOf("core")
        )

        return nodes
    }

    private fun multiplicationNodes(): List<TreeNode> {
        // Отдельная золотая ветвь лаборатории. Все исследовательские узлы
        // здесь покупаются за валюту «Множители», испытания вынесены на экран лаборатории.
        val accent = Color.rgb(255, 190, 80)
        val unlocked = game.multiplicationLabUnlocked
        return listOf(
            node(
                "multiplication_core",
                if (isEnglish()) "MULTIPLICATION" else "УМНОЖЕНИЕ",
                0f, 0f, TreeNodeShape.CORE,
                if (unlocked) TreeNodeState.PURCHASED else TreeNodeState.LOCKED,
                accent,
                parentIds = emptyList()
            ),
            node(
                "multiplication_operation",
                if (isEnglish()) "UNLOCK ×" else "ОТКРЫТЬ ×",
                235f, 0f, TreeNodeShape.HEXAGON,
                when {
                    game.multiplicationUnlocked -> TreeNodeState.MAXED
                    !unlocked || !game.additionUnlocked -> TreeNodeState.LOCKED
                    game.multipliers >= MULTIPLICATION_OPERATION_COST -> TreeNodeState.AVAILABLE
                    else -> TreeNodeState.LOCKED
                },
                accent,
                parentIds = listOf("multiplication_core")
            ),
            researchLevelNode(
                "prestige_yield", if (isEnglish()) "PRESTIGE YIELD" else "ДОХОД ПРЕСТИЖА",
                465f, -185f, game.prestigeYieldLevel, 20,
                game.prestigeYieldUpgradeCost(), unlocked, accent,
                parentIds = listOf("multiplication_operation")
            ),
            researchLevelNode(
                "multiplier_power", if (isEnglish()) "ENERGY LINK" else "ЭНЕРГОСВЯЗЬ",
                465f, 185f, game.multiplierPowerLevel, 20,
                game.multiplierPowerUpgradeCost(), unlocked, accent,
                parentIds = listOf("multiplication_operation")
            ),
            researchLevelNode(
                "multiplier_resonance", if (isEnglish()) "PRESTIGE ECHO" else "ЭХО ПРЕСТИЖА",
                700f, 0f, game.multiplierResonanceLevel, 10,
                game.multiplierResonanceUpgradeCost(), unlocked, accent,
                parentIds = listOf("prestige_yield", "multiplier_power")
            ),
            node(
                "keep_progress", if (isEnglish()) "PRESERVE" else "СОХРАНЕНИЕ",
                935f, 0f, TreeNodeShape.DIAMOND,
                when {
                    game.keepProgressAfterPrestige -> TreeNodeState.MAXED
                    !unlocked || game.multiplierResonanceLevel <= 0 -> TreeNodeState.LOCKED
                    game.multipliers >= BigDecimal.valueOf(GameState.KEEP_PROGRESS_COST) -> TreeNodeState.AVAILABLE
                    else -> TreeNodeState.LOCKED
                },
                accent,
                parentIds = listOf("multiplier_resonance")
            )
        )
    }

    private fun contractNodes(): List<TreeNode> {
        val accent = Color.rgb(78, 221, 175)
        val taskCost = game.taskTokenUpgradeCost()
        val trialCost = game.trialTokenUpgradeCost()
        val timeCost = game.trialTimeUpgradeCost()
        val efficiencyCost = game.tokenEfficiencyUpgradeCost()
        val taskPrerequisite = game.taskTokenUpgradeLevel > 0
        val trialPrerequisite = game.trialTokenUpgradeLevel > 0
        val tokenAmount = game.researchTokens

        return listOf(
            node(
                "contracts_core",
                if (isEnglish()) "RESEARCH ARCHIVE" else "АРХИВ ИССЛЕДОВАНИЙ",
                0f, 0f, TreeNodeShape.CORE,
                TreeNodeState.PURCHASED, accent,
                parentIds = emptyList()
            ),
            node(
                "task_token_reward",
                if (isEnglish()) "TASK REWARDS" else "НАГРАДЫ ЗАДАНИЙ",
                -245f, -170f, TreeNodeShape.CIRCLE,
                when {
                    game.taskTokenUpgradeLevel >= 5 -> TreeNodeState.MAXED
                    tokenAmount >= taskCost -> TreeNodeState.AVAILABLE
                    else -> TreeNodeState.LOCKED
                }, accent,
                parentIds = listOf("contracts_core")
            ),
            node(
                "trial_token_reward",
                if (isEnglish()) "TRIAL REWARDS" else "НАГРАДЫ ИСПЫТАНИЙ",
                245f, -170f, TreeNodeShape.CIRCLE,
                when {
                    game.trialTokenUpgradeLevel >= 5 -> TreeNodeState.MAXED
                    tokenAmount >= trialCost -> TreeNodeState.AVAILABLE
                    else -> TreeNodeState.LOCKED
                }, accent,
                parentIds = listOf("contracts_core")
            ),
            node(
                "trial_time",
                if (isEnglish()) "EXTRA TIME" else "ЗАПАС ВРЕМЕНИ",
                485f, -335f, TreeNodeShape.CIRCLE,
                when {
                    game.trialTimeUpgradeLevel >= 3 -> TreeNodeState.MAXED
                    !trialPrerequisite -> TreeNodeState.LOCKED
                    tokenAmount >= timeCost -> TreeNodeState.AVAILABLE
                    else -> TreeNodeState.LOCKED
                }, accent,
                parentIds = listOf("trial_token_reward")
            ),
            node(
                "token_efficiency",
                if (isEnglish()) "TOKEN EFFICIENCY" else "ЭФФЕКТИВНОСТЬ ЖЕТОНОВ",
                0f, 270f, TreeNodeShape.DIAMOND,
                when {
                    game.tokenEfficiencyUpgradeLevel >= 5 -> TreeNodeState.MAXED
                    !taskPrerequisite || !trialPrerequisite -> TreeNodeState.LOCKED
                    tokenAmount >= efficiencyCost -> TreeNodeState.AVAILABLE
                    else -> TreeNodeState.LOCKED
                }, accent,
                parentIds = listOf("task_token_reward", "trial_token_reward")
            )
        )
    }

    private fun divisionNodes(): List<TreeNode> {
        val accent = Color.rgb(53, 200, 255)
        return listOf(
            node(
                "division_core",
                if (isEnglish()) "DIVISION" else "ДЕЛЕНИЕ",
                0f, 0f, TreeNodeShape.HEXAGON,
                TreeNodeState.LOCKED,
                accent,
                parentIds = emptyList()
            ),
            node(
                "division_operation",
                if (isEnglish()) "UNLOCK ÷" else "ОТКРЫТЬ ÷",
                -230f, -160f, TreeNodeShape.HEXAGON,
                TreeNodeState.LOCKED,
                accent,
                parentIds = listOf("division_core")
            ),
            node(
                "auto_multipliers",
                if (isEnglish()) "AUTO MULTIPLIERS" else "АВТОМНОЖИТЕЛИ",
                -460f, -280f, TreeNodeShape.DIAMOND,
                TreeNodeState.LOCKED,
                accent,
                parentIds = listOf("division_operation")
            ),
            node(
                "automation_efficiency",
                if (isEnglish()) "AUTOMATION" else "АВТОМАТИЗАЦИЯ",
                -690f, -160f, TreeNodeShape.CIRCLE,
                TreeNodeState.LOCKED,
                accent,
                parentIds = listOf("auto_multipliers")
            )
        )
    }

    private fun futureLabNodes(section: String): List<TreeNode> {
        val powers = section == SECTION_POWERS
        val accent = if (powers) Color.rgb(173, 140, 255) else Color.rgb(84, 221, 163)
        val label = if (powers) {
            if (isEnglish()) "POWERS" else "СТЕПЕНИ"
        } else {
            if (isEnglish()) "ROOTS" else "КОРНИ"
        }
        val unlocked = if (powers) game.powersUnlocked else game.rootsUnlocked
        val prerequisiteUnlocked = if (powers) {
            game.additionUnlocked && game.multiplicationUnlocked && game.divisionUnlocked
        } else {
            game.additionUnlocked && game.multiplicationUnlocked && game.divisionUnlocked && game.powersUnlocked
        }
        val operationCost = if (powers) POWERS_OPERATION_COST else ROOTS_OPERATION_COST
        val operationTitle = if (powers) {
            if (isEnglish()) "UNLOCK ^" else "ОТКРЫТЬ ^"
        } else {
            if (isEnglish()) "UNLOCK √" else "ОТКРЫТЬ √"
        }
        val operationId = if (powers) "powers_operation" else "roots_operation"
        return listOf(
            node(
                "future_core", label,
                0f, 0f, TreeNodeShape.HEXAGON,
                TreeNodeState.PURCHASED, accent,
                parentIds = emptyList()
            ),
            node(
                operationId,
                operationTitle,
                230f, -165f, TreeNodeShape.DIAMOND,
                when {
                    unlocked && prerequisiteUnlocked -> TreeNodeState.MAXED
                    !prerequisiteUnlocked -> TreeNodeState.LOCKED
                    game.multipliers >= operationCost -> TreeNodeState.AVAILABLE
                    else -> TreeNodeState.LOCKED
                },
                accent,
                parentIds = listOf("future_core")
            )
        )
    }

    private fun repeatNode(
        id: String,
        title: String,
        x: Float,
        y: Float,
        shape: TreeNodeShape,
        level: Int,
        maxLevel: Int,
        cost: BigDecimal,
        currency: BigDecimal,
        accent: Int,
        parentIds: List<String> = listOf("core")
    ): TreeNode {
        val prerequisitesMet = parentIds.all(::isTreeNodePurchased)
        val state = when {
            level >= maxLevel -> TreeNodeState.MAXED
            !prerequisitesMet -> TreeNodeState.LOCKED
            currency >= cost -> TreeNodeState.AVAILABLE
            else -> TreeNodeState.LOCKED
        }
        return node(id, title, x, y, shape, state, accent, parentIds)
    }

    private fun oneTimeNode(
        id: String,
        title: String,
        x: Float,
        y: Float,
        notPurchased: Boolean,
        cost: BigDecimal,
        currency: BigDecimal,
        accent: Int,
        parentIds: List<String> = listOf("core")
    ): TreeNode {
        val prerequisitesMet = parentIds.all(::isTreeNodePurchased)
        val state = when {
            !notPurchased -> TreeNodeState.MAXED
            !prerequisitesMet -> TreeNodeState.LOCKED
            currency >= cost -> TreeNodeState.AVAILABLE
            else -> TreeNodeState.LOCKED
        }
        return node(id, title, x, y, TreeNodeShape.HEXAGON, state, accent, parentIds)
    }

    private fun researchLevelNode(
        id: String,
        title: String,
        x: Float,
        y: Float,
        level: Int,
        maxLevel: Int,
        cost: BigDecimal,
        branchUnlocked: Boolean,
        accent: Int,
        parentIds: List<String> = listOf("core")
    ): TreeNode {
        val prerequisitesMet = branchUnlocked && parentIds.all(::isTreeNodePurchased)
        val state = when {
            level >= maxLevel -> TreeNodeState.MAXED
            !prerequisitesMet -> TreeNodeState.LOCKED
            game.multipliers >= cost -> TreeNodeState.AVAILABLE
            else -> TreeNodeState.LOCKED
        }
        return node(id, title, x, y, TreeNodeShape.CIRCLE, state, accent, parentIds)
    }

    private fun node(
        id: String,
        title: String,
        x: Float,
        y: Float,
        shape: TreeNodeShape,
        state: TreeNodeState,
        accent: Int,
        parentIds: List<String> = listOf("core")
    ) = TreeNode(id, title, x, y, shape, state, "", accent, parentIds)

    private fun setTreeNodes(nodes: List<TreeNode>) {
        currentNodes = nodes
        tree.setNodes(nodes)
    }

    /** Проверяет, действительно ли игрок приобрёл родительский узел. */
    private fun isTreeNodePurchased(id: String): Boolean = when (selectedSection) {
        SECTION_FIRST_STAGE -> when (id) {
            "core" -> true
            "field_expansion" -> game.fieldRadius > 1
            "digit" -> game.maxUnlockedDigit > 1
            "length" -> game.maxNumberDigits > 2
            "addition" -> game.additionUnlocked
            "power" -> game.powerLevel > 0
            "bonus" -> game.operationBonusLevel > 0
            "formula_resonance" -> game.formulaResonanceLevel > 0
            "auto" -> game.autoLevel > 0
            "generator" -> game.generatorBoostLevel > 0
            "generator_efficiency" -> game.generatorEfficiencyLevel > 0
            "energy_core" -> game.energyCoreLevel > 0
            "cell_synergy" -> game.cellSynergyLevel > 0
            "formula_focus" -> game.formulaFocusLevel > 0
            "generator_reserve" -> game.generatorReserveLevel > 0
            "growth_discount" -> game.growthDiscountLevel > 0
            else -> false
        }
        SECTION_MULTIPLICATION -> when (id) {
            "multiplication_core" -> game.multiplicationLabUnlocked
            "multiplication_operation" -> game.multiplicationUnlocked
            "prestige_yield" -> game.prestigeYieldLevel > 0
            "multiplier_power" -> game.multiplierPowerLevel > 0
            "multiplier_resonance" -> game.multiplierResonanceLevel > 0
            "keep_progress" -> game.keepProgressAfterPrestige
            else -> false
        }
        SECTION_CONTRACTS -> when (id) {
            "contracts_core" -> true
            "task_token_reward" -> game.taskTokenUpgradeLevel > 0
            "trial_token_reward" -> game.trialTokenUpgradeLevel > 0
            "trial_time" -> game.trialTimeUpgradeLevel > 0
            "token_efficiency" -> game.tokenEfficiencyUpgradeLevel > 0
            else -> false
        }
        SECTION_DIVISION -> when (id) {
            "division_core" -> game.divisionLabUnlocked
            "division_operation" -> game.divisionUnlocked
            "auto_multipliers" -> game.divisionAutomationUnlocked
            "automation_efficiency" -> game.automationEfficiencyLevel > 0
            else -> false
        }
        SECTION_POWERS -> when (id) {
            "future_core" -> true
            "powers_operation" -> game.powersUnlocked
            else -> false
        }
        SECTION_ROOTS -> when (id) {
            "future_core" -> true
            "roots_operation" -> game.rootsUnlocked
            else -> false
        }
        else -> false
    }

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
            SECTION_FIRST_STAGE -> showFirstStageNode(nodeId)
            SECTION_MULTIPLICATION -> showMultiplicationNode(nodeId)
            SECTION_CONTRACTS -> showContractNode(nodeId)
            SECTION_DIVISION -> showDivisionNode(nodeId)
            SECTION_POWERS, SECTION_ROOTS -> showFutureNode(nodeId)
        }
    }

    /** Базовая цена узла первого этапа до применения скидки. */
    private fun firstStageBaseCost(id: String): BigDecimal = when (id) {
        "digit" -> BigDecimal.valueOf(game.digitUpgradeCost())
        "length" -> BigDecimal.valueOf(game.numberLengthUpgradeCost())
        "power" -> BigDecimal.valueOf(game.powerUpgradeCost())
        "auto" -> BigDecimal.valueOf(game.autoUpgradeCost())
        "generator" -> BigDecimal.valueOf(game.generatorBoostUpgradeCost())
        "bonus" -> BigDecimal.valueOf(game.operationBonusUpgradeCost())
        "energy_core" -> BigDecimal.valueOf(game.energyCoreUpgradeCost())
        "formula_resonance" -> BigDecimal.valueOf(game.formulaResonanceUpgradeCost())
        "generator_efficiency" -> BigDecimal.valueOf(game.generatorEfficiencyUpgradeCost())
        "field_expansion" -> BigDecimal.valueOf(game.fieldExpansionCost())
        "addition" -> BigDecimal.valueOf(game.additionUpgradeCost())
        "cell_synergy" -> BigDecimal.valueOf(game.cellSynergyUpgradeCost())
        "formula_focus" -> BigDecimal.valueOf(game.formulaFocusUpgradeCost())
        "generator_reserve" -> BigDecimal.valueOf(game.generatorReserveUpgradeCost())
        "growth_discount" -> BigDecimal.valueOf(game.growthDiscountUpgradeCost())
        else -> BigDecimal.ZERO
    }

    /** Экономия энергии уменьшает цену остальных узлов на 4% за уровень (до 20%). */
    private fun firstStageCost(id: String): BigDecimal {
        val base = firstStageBaseCost(id)
        if (id == "growth_discount" || base == BigDecimal.ZERO) return base
        val discountPercent = (game.growthDiscountLevel.coerceIn(0, 5) * 4).coerceAtMost(20)
        val remainingPercent = 100 - discountPercent
        return base.multiply(BigDecimal.valueOf(remainingPercent.toLong()))
            .divide(BigDecimal.valueOf(100L), 0, RoundingMode.CEILING)
    }

    private fun showFirstStageNode(id: String) {
        val en = isEnglish()
        if (id == "core") {
            showInfo(
                if (en) "The First Stage tree contains the starting upgrades paid for with Energy. These upgrades are reset by Multiplication Prestige unless Preserve Progress has been purchased."
                else "В дереве первого этапа находятся начальные улучшения за энергию. Они сбрасываются при престиже умножения, если не куплена технология «Сохранение прогресса»."
            )
            return
        }
        val level = when (id) {
            "digit" -> (game.maxUnlockedDigit - 1).coerceAtLeast(0)
            "length" -> (game.maxNumberDigits - 2).coerceAtLeast(0)
            "power" -> game.powerLevel
            "auto" -> game.autoLevel
            "generator" -> game.generatorBoostLevel
            "bonus" -> game.operationBonusLevel
            "energy_core" -> game.energyCoreLevel
            "formula_resonance" -> game.formulaResonanceLevel
            "generator_efficiency" -> game.generatorEfficiencyLevel
            "field_expansion" -> (game.fieldRadius - 1).coerceAtLeast(0)
            "cell_synergy" -> game.cellSynergyLevel
            "formula_focus" -> game.formulaFocusLevel
            "generator_reserve" -> game.generatorReserveLevel
            "growth_discount" -> game.growthDiscountLevel
            else -> 0
        }
        val maxLevel = when (id) {
            "digit" -> 8
            "length" -> 7
            "energy_core", "formula_resonance", "generator_efficiency", "formula_focus", "generator_reserve" -> 10
            "power", "auto", "generator", "bonus" -> 20
            "field_expansion" -> HexBoardData.MAX_RADIUS - 1
            "cell_synergy", "growth_discount" -> 5
            else -> 1
        }
        val cost = firstStageCost(id)
        val title = firstStageTitle(id)
        val description = firstStageDescription(id)
        val alreadyOwned = when (id) {
            "addition" -> game.additionUnlocked
            else -> level >= maxLevel
        }
        val purchaseable = id in FIRST_STAGE_PURCHASES &&
            !alreadyOwned && game.energy >= cost
        val message = buildString {
            append(description)
            append("\n\n")
            if (id in FIRST_STAGE_PURCHASES) {
                append(if (en) "Level: " else "Уровень: ")
                append(level)
                append("/")
                append(maxLevel)
                append("\n")
                append(if (en) "Cost: " else "Стоимость: ")
                append(format(cost))
                append(if (en) " energy" else " энергии")
            } else {
                append(if (en) "This node is unlocked through the laboratory prestige." else "Этот узел открывается через престиж лаборатории.")
            }
        }

        val builder = AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setNegativeButton(if (en) "CLOSE" else "ЗАКРЫТЬ", null)

        if (purchaseable) {
            builder.setPositiveButton(if (en) "BUY" else "КУПИТЬ") { _, _ ->
                purchaseFirstStage(id)
            }
        }
        builder.show()
    }

    private fun purchaseFirstStage(id: String) {
        val price = firstStageCost(id)
        if (id !in FIRST_STAGE_PURCHASES || price <= BigDecimal.ZERO || game.energy < price) return

        game.energy = game.energy.subtract(price)
        when (id) {
            "digit" -> game.maxUnlockedDigit = (game.maxUnlockedDigit + 1).coerceAtMost(9)
            "length" -> game.maxNumberDigits = (game.maxNumberDigits + 1).coerceAtMost(9)
            "power" -> game.powerLevel++
            "auto" -> game.autoLevel++
            "generator" -> game.generatorBoostLevel++
            "bonus" -> game.operationBonusLevel++
            "energy_core" -> game.energyCoreLevel++
            "formula_resonance" -> game.formulaResonanceLevel++
            "generator_efficiency" -> game.generatorEfficiencyLevel++
            "field_expansion" -> game.expandHexField()
            "addition" -> game.additionUnlocked = true
            "cell_synergy" -> game.cellSynergyLevel++
            "formula_focus" -> game.formulaFocusLevel++
            "generator_reserve" -> game.generatorReserveLevel++
            "growth_discount" -> game.growthDiscountLevel++
        }

        GameStorage.save(this, game)
        if (unlockTreeAchievement("first_upgrade")) {
            val title = if (isEnglish()) "Shop therapy" else "Купил — значит надо"
            android.widget.Toast.makeText(
                this,
                if (isEnglish()) "Achievement unlocked: 🛠️ $title" else "Достижение получено: 🛠️ $title",
                android.widget.Toast.LENGTH_LONG
            ).show()
        }
        if (id == "digit" && game.maxUnlockedDigit >= 9 &&
            unlockTreeAchievement("all_digits")
        ) {
            android.widget.Toast.makeText(
                this,
                if (isEnglish()) "Achievement unlocked: 🔓 Full digit alphabet"
                else "Достижение получено: 🔓 Весь алфавит открыт",
                android.widget.Toast.LENGTH_LONG
            ).show()
        }
        refresh()
    }

    private fun unlockTreeAchievement(id: String): Boolean {
        val unlockedNow = GameStorage.unlockAchievement(this, id)
        if (unlockedNow) {
            game.unlockedAchievementIds = GameStorage.unlockedAchievements(this).toSet()
        }
        return unlockedNow
    }

    private fun showContractNode(id: String) {
        val en = isEnglish()
        val level: Int
        val maxLevel: Int
        val cost: BigDecimal
        val title: String
        val description: String
        when (id) {
            "contracts_core" -> {
                showInfo(if (en) "Tasks and Multiplication Trials award Research Tokens. Spend them on this tree." else "За задания и испытания умножения выдаются жетоны исследований. Трать их на улучшения этой ветви.")
                return
            }
            "task_token_reward" -> {
                level = game.taskTokenUpgradeLevel; maxLevel = 5; cost = game.taskTokenUpgradeCost()
                title = if (en) "Task Rewards" else "Награды заданий"
                description = if (en) "+1 Research Token for each completed task per level." else "Каждый уровень добавляет +1 жетон исследований за каждое выполненное задание."
            }
            "trial_token_reward" -> {
                level = game.trialTokenUpgradeLevel; maxLevel = 5; cost = game.trialTokenUpgradeCost()
                title = if (en) "Trial Rewards" else "Награды испытаний"
                description = if (en) "+1 Research Token for each completed Multiplication Trial per level." else "Каждый уровень добавляет +1 жетон исследований за каждое пройденное испытание умножения."
            }
            "trial_time" -> {
                level = game.trialTimeUpgradeLevel; maxLevel = 3; cost = game.trialTimeUpgradeCost()
                title = if (en) "Extra Time" else "Запас времени"
                description = if (en) "+5 seconds to the time limit of every Multiplication Trial per level." else "Каждый уровень добавляет 5 секунд ко времени на каждое испытание умножения."
            }
            "token_efficiency" -> {
                level = game.tokenEfficiencyUpgradeLevel; maxLevel = 5; cost = game.tokenEfficiencyUpgradeCost()
                title = if (en) "Token Efficiency" else "Эффективность жетонов"
                description = if (en) "+10% Research Tokens from tasks and trials per level." else "Каждый уровень увеличивает получение жетонов исследований за задания и испытания на 10%."
            }
            else -> return
        }

        if (level >= maxLevel) {
            showInfo(if (en) "$title is at maximum level." else "Улучшение «$title» достигло максимального уровня.")
            return
        }
        val message = "$description\n\n" +
            (if (en) "Level: $level/$maxLevel\nCost: ${format(cost)} Research Tokens\nBalance: ${format(game.researchTokens)}"
             else "Уровень: $level/$maxLevel\nСтоимость: ${format(cost)} жетонов исследований\nБаланс: ${format(game.researchTokens)}")
        val builder = AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setNegativeButton(if (en) "CLOSE" else "ЗАКРЫТЬ", null)
        if (game.researchTokens >= cost) {
            builder.setPositiveButton(if (en) "BUY" else "КУПИТЬ") { _, _ ->
                purchaseContractResearch(id, cost)
            }
        }
        builder.show()
    }

    private fun purchaseContractResearch(id: String, cost: BigDecimal) {
        if (game.researchTokens < cost) {
            showInfo(if (isEnglish()) "Not enough Research Tokens." else "Недостаточно жетонов исследований.")
            return
        }
        game.researchTokens = game.researchTokens.subtract(cost)
        when (id) {
            "task_token_reward" -> game.taskTokenUpgradeLevel++
            "trial_token_reward" -> game.trialTokenUpgradeLevel++
            "trial_time" -> game.trialTimeUpgradeLevel++
            "token_efficiency" -> game.tokenEfficiencyUpgradeLevel++
        }
        GameStorage.save(this, game)
        refresh()
    }


    private fun showMultiplicationNode(id: String) {
        val en = isEnglish()
        val unlocked = game.multiplicationLabUnlocked
        val level: Int
        val max: Int
        val cost: BigDecimal
        val title: String
        val description: String

        when (id) {
            "prestige_yield" -> {
                level = game.prestigeYieldLevel
                max = 20
                cost = game.prestigeYieldUpgradeCost()
                title = if (en) "Prestige Yield" else "Доход престижа"
                description = if (en) "+15% Multipliers from each prestige level." else "Каждый уровень увеличивает награду за престиж на 15%."
            }
            "multiplier_power" -> {
                level = game.multiplierPowerLevel
                max = 20
                cost = game.multiplierPowerUpgradeCost()
                title = if (en) "Energy Link" else "Энергосвязь"
                description = if (en) "+2 to the permanent formula energy multiplier per level." else "Каждый уровень добавляет +2 к постоянному множителю энергии за формулы."
            }
            "multiplier_resonance" -> {
                level = game.multiplierResonanceLevel
                max = 10
                cost = game.multiplierResonanceUpgradeCost()
                title = if (en) "Prestige Echo" else "Эхо престижа"
                description = if (en) "Each level adds +2% to prestige yield for every prestige already completed (up to 50 counted prestiges)." else "Каждый уровень добавляет +2% к награде за престиж за каждый уже выполненный престиж (учитывается до 50 престижей)."
            }
            "keep_progress" -> {
                showKeepProgressNode()
                return
            }
            "multiplication_operation" -> {
                val operationCost = MULTIPLICATION_OPERATION_COST
                val prerequisiteMet = unlocked && game.additionUnlocked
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
                    (if (game.multiplicationUnlocked) {
                        if (en) "Already unlocked." else "Операция уже открыта."
                    } else if (en) {
                        "Cost: ${format(operationCost)} Multipliers.\nYou have: ${format(game.multipliers)}"
                    } else {
                        "Стоимость: ${format(operationCost)} множителей.\nУ тебя: ${format(game.multipliers)}"
                    })
                val builder = AlertDialog.Builder(this)
                    .setTitle(if (en) "Unlock Multiplication" else "Открытие умножения")
                    .setMessage(message)
                    .setNegativeButton(if (en) "CLOSE" else "ЗАКРЫТЬ", null)
                if (prerequisiteMet && !game.multiplicationUnlocked && game.multipliers >= operationCost) {
                    builder.setPositiveButton(if (en) "UNLOCK" else "ОТКРЫТЬ") { _, _ ->
                        game.multipliers = game.multipliers.subtract(operationCost)
                        game.multiplicationUnlocked = true
                        GameStorage.save(this, game)
                        refresh()
                    }
                }
                builder.show()
                return
            }
            "multiplication_core" -> {
                showInfo(if (unlocked) {
                    if (en) "The Multiplication Laboratory is unlocked." else "Лаборатория умножения открыта."
                } else {
                    if (en) "Perform your first Multiplication Prestige to unlock this branch." else "Выполни первый престиж умножения, чтобы открыть эту ветвь."
                })
                return
            }
            else -> return
        }

        val clickedNode = currentNodes.firstOrNull { it.id == id }
        val missingParentId = clickedNode?.parentIds?.firstOrNull { !isTreeNodePurchased(it) }
        val missingParentTitle = missingParentId?.let { parentId ->
            currentNodes.firstOrNull { it.id == parentId }?.title ?: parentId
        }
        val prerequisitesMet = unlocked && missingParentId == null
        val isMaxed = level >= max

        val details = buildString {
            append(description)
            append("\n\n")
            append(if (en) "Level: $level/$max" else "Уровень: $level/$max")
            append("\n")
            append(if (en) "Next level cost: ${format(cost)} Multipliers" else "Стоимость следующего уровня: ${format(cost)} множителей")
            append("\n")
            append(if (en) "Available: ${format(game.multipliers)} Multipliers" else "Доступно: ${format(game.multipliers)} множителей")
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

        val builder = AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(details)
            .setNegativeButton(if (en) "CLOSE" else "ЗАКРЫТЬ", null)
        if (prerequisitesMet && !isMaxed && game.multipliers >= cost) {
            builder.setPositiveButton(if (en) "BUY" else "КУПИТЬ") { _, _ ->
                purchaseMultiplierResearch(id, cost)
            }
        }
        builder.show()
    }

    private fun showKeepProgressNode() {
        val en = isEnglish()
        val cost = BigDecimal.valueOf(GameState.KEEP_PROGRESS_COST)
        if (game.keepProgressAfterPrestige) {
            showInfo(if (en) "Already purchased. Ordinary progress is preserved after prestige." else "Уже куплено. Обычный прогресс сохраняется после престижа.")
            return
        }
        val prerequisiteMet = game.multiplicationLabUnlocked && game.multiplierResonanceLevel > 0
        val message = buildString {
            append(if (en) {
                "Unique technology. Preserves ordinary upgrades and unlocked digits after Multiplication Prestige. Energy is still spent."
            } else {
                "Уникальная технология. Сохраняет обычные улучшения и открытые цифры после престижа умножения. Энергия при этом всё равно расходуется."
            })
            append("\n\n")
            append(if (en) "Cost: ${format(cost)} Multipliers." else "Стоимость: ${format(cost)} множителей.")
            append("\n")
            append(if (en) "Available: ${format(game.multipliers)} Multipliers." else "Доступно: ${format(game.multipliers)} множителей.")
            if (!prerequisiteMet) {
                append("\n\n")
                append(if (en) "Requirement: unlock the Multiplication Laboratory and purchase at least one Prestige Echo level." else "Требование: открыть лабораторию умножения и купить хотя бы один уровень «Эхо престижа». ")
            }
        }
        val builder = AlertDialog.Builder(this)
            .setTitle(if (en) "Preserve Progress" else "Сохранение прогресса")
            .setMessage(message)
            .setNegativeButton(if (en) "CLOSE" else "ЗАКРЫТЬ", null)
        if (prerequisiteMet && game.multipliers >= cost) {
            builder.setPositiveButton(if (en) "BUY" else "КУПИТЬ") { _, _ ->
                game.multipliers = game.multipliers.subtract(cost)
                game.keepProgressAfterPrestige = true
                GameStorage.save(this, game)
                refresh()
            }
        }
        builder.show()
    }

    private fun showDivisionNode(id: String) {
        showInfo(
            if (isEnglish()) {
                "The Division branch is reserved for a future update. The operation and all research nodes are currently locked."
            } else {
                "Ветка «Деление» будет добавлена в одном из следующих обновлений. Операция ÷ и все исследования пока закрыты."
            }
        )
    }

    private fun showOperationUnlockNode(
        title: String,
        description: String,
        cost: BigDecimal,
        isUnlocked: Boolean,
        unlock: () -> Unit
    ) {
        val en = isEnglish()
        if (isUnlocked) {
            showInfo(if (en) "$title is already unlocked." else "$title уже открыто.")
            return
        }
        val message = "$description\n\n" + if (en) {
            "Cost: ${format(cost)} multipliers."
        } else {
            "Стоимость: ${format(cost)} множителей."
        }
        val builder = AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setNegativeButton(if (en) "CLOSE" else "ЗАКРЫТЬ", null)
        if (game.multipliers >= cost) {
            builder.setPositiveButton(if (en) "UNLOCK" else "ОТКРЫТЬ") { _, _ ->
                game.multipliers = game.multipliers.subtract(cost)
                unlock()
                GameStorage.save(this, game)
                refresh()
            }
        }
        builder.show()
    }

    private fun showFutureNode(id: String) {
        val powers = selectedSection == SECTION_POWERS
        val en = isEnglish()
        val unlocked = if (powers) game.powersUnlocked else game.rootsUnlocked
        val prerequisiteUnlocked = if (powers) {
            game.additionUnlocked && game.multiplicationUnlocked && game.divisionUnlocked
        } else {
            game.additionUnlocked && game.multiplicationUnlocked && game.divisionUnlocked && game.powersUnlocked
        }
        val cost = if (powers) POWERS_OPERATION_COST else ROOTS_OPERATION_COST
        val title = if (powers) {
            if (en) "Unlock Powers" else "Открытие степеней"
        } else {
            if (en) "Unlock Roots" else "Открытие корней"
        }
        val symbol = if (powers) "^" else "√"
        if (id == "future_core") {
            showInfo(if (en) "${sectionTitle(selectedSection)} research branch." else "Ветвь исследований: ${sectionTitle(selectedSection)}.")
            return
        }
        if (!prerequisiteUnlocked) {
            val prerequisite = if (powers) {
                if (en) "Unlock Division first." else "Сначала открой деление (÷) в дереве деления."
            } else {
                if (en) "Unlock Powers first." else "Сначала открой степени в соответствующем дереве."
            }
            showInfo(prerequisite)
            return
        }
        showOperationUnlockNode(
            title = title,
            description = if (en) "Unlocks the $symbol operation for connecting neighbouring hexagons." else "Открывает операцию $symbol для соединения соседних шестиугольных клеток.",
            cost = cost,
            isUnlocked = unlocked
        ) {
            if (powers) game.powersUnlocked = true else game.rootsUnlocked = true
        }
    }

    private fun purchaseMultiplierResearch(id: String, cost: BigDecimal) {
        if (game.multipliers < cost) {
            showInfo(if (isEnglish()) "Not enough Multipliers." else "Недостаточно множителей.")
            return
        }
        game.multipliers = game.multipliers.subtract(cost)
        when (id) {
            "prestige_yield" -> game.prestigeYieldLevel++
            "multiplier_power" -> game.multiplierPowerLevel++
            "multiplier_resonance" -> game.multiplierResonanceLevel++
            "automation_efficiency" -> game.automationEfficiencyLevel++
        }
        GameStorage.save(this, game)
        refresh()
    }

    private fun firstStageTitle(id: String): String {
        val en = isEnglish()
        return when (id) {
            "digit" -> if (en) "Digit expansion" else "Расширение набора цифр"
            "length" -> if (en) "Number capacity" else "Разрядность чисел"
            "power" -> if (en) "Reward amplifier" else "Усилитель награды"
            "auto" -> if (en) "Auto generator" else "Автогенератор"
            "generator" -> if (en) "Turbo generator" else "Турбогенератор"
            "bonus" -> if (en) "Complexity bonus" else "Бонус за сложность"
            "energy_core" -> if (en) "Energy Core" else "Энергетическое ядро"
            "formula_resonance" -> if (en) "Formula Resonance" else "Резонанс формул"
            "generator_efficiency" -> if (en) "Generator Efficiency" else "Эффективность генератора"
            "field_expansion" -> if (en) "Hex Field Expansion" else "Расширение шестиугольного поля"
            "addition" -> if (en) "Addition Operation" else "Операция сложения"
            "cell_synergy" -> if (en) "Cell Synergy" else "Синергия клеток"
            "formula_focus" -> if (en) "Formula Focus" else "Фокус формул"
            "generator_reserve" -> if (en) "Generator Reserve" else "Резерв генератора"
            "growth_discount" -> if (en) "Upgrade Cost Reduction" else "Экономия энергии"
            else -> if (en) "Research node" else "Узел исследования"
        }
    }

    private fun firstStageDescription(id: String): String {
        val en = isEnglish()
        return when (id) {
            "digit" -> if (en) "Unlocks the next digit for constructing formulas. Maximum: digit 9." else "Открывает следующую цифру для составления формул. Максимум — цифра 9."
            "length" -> if (en) "Increases the maximum number length by one digit." else "Увеличивает максимальную длину числа на один разряд."
            "power" -> if (en) "Each level adds +1 to energy earned from successful hexagon formulas." else "Каждый уровень увеличивает множитель энергии за успешные формулы на шестиугольном поле."
            "auto" -> if (en) "Adds 5 base energy per second for each level." else "Каждый уровень добавляет 5 базовых энергий в секунду."
            "generator" -> if (en) "Increases the passive generator output." else "Увеличивает пассивное производство автогенератора."
            "bonus" -> if (en) "Increases the extra reward granted for each operation in a formula." else "Увеличивает дополнительную награду за каждый знак операции в формуле."
            "energy_core" -> if (en) "Each level increases formula rewards by 20%." else "Каждый уровень увеличивает награду за формулы на 20%."
            "formula_resonance" -> if (en) "Each level adds 2 extra energy per operation in a formula." else "Каждый уровень добавляет 2 единицы дополнительной энергии за каждый знак операции."
            "generator_efficiency" -> if (en) "Each level increases passive generator output by 20%." else "Каждый уровень увеличивает пассивное производство энергии на 20%."
            "field_expansion" -> if (en) "Each level adds one ring of six hexagons around the current field. The field can grow to 37 cells." else "Каждый уровень добавляет внешний ряд шестиугольных клеток. Максимальный размер поля — 37 клеток."
            "addition" -> if (en) "Unlocks the + sign for connecting neighbouring hexagonal cells." else "Открывает знак + для соединения соседних шестиугольных клеток."
            "cell_synergy" -> if (en) "Each level adds 8% formula Energy for every selected cell after the second one. Maximum: 5 levels." else "Каждый уровень добавляет 8% к награде за формулу за каждую выбранную клетку после второй. Максимум — 5 уровней."
            "formula_focus" -> if (en) "Each level increases the base Energy reward from formulas by 12%. Maximum: 10 levels." else "Каждый уровень увеличивает базовую награду энергии за формулы на 12%. Максимум — 10 уровней."
            "generator_reserve" -> if (en) "Each level increases passive generator production by 15%. The bonus also applies to offline production. Maximum: 10 levels." else "Каждый уровень увеличивает пассивное производство генератора на 15%. Бонус также действует на офлайн-доход. Максимум — 10 уровней."
            "growth_discount" -> if (en) "Each level reduces the cost of all other First Stage upgrades by 4%. Maximum discount: 20%. This upgrade does not discount itself." else "Каждый уровень снижает стоимость остальных улучшений первого этапа на 4%. Максимальная скидка — 20%. На собственную стоимость улучшение не влияет."
            else -> ""
        }
    }

    private fun tabBackground(selected: Boolean) = GradientDrawable().apply {
        setColor(if (selected) Color.rgb(64, 42, 105) else Color.rgb(32, 41, 84))
        cornerRadius = dp(14).toFloat()
        setStroke(dp(1), if (selected) Color.rgb(240, 56, 255) else Color.rgb(64, 75, 120))
    }

    private fun showInfo(message: String) {
        AlertDialog.Builder(this)
            .setMessage(message)
            .setPositiveButton(if (isEnglish()) "OK" else "ПОНЯТНО", null)
            .show()
    }

    private fun sectionTitle(section: String): String {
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

    private fun format(value: BigDecimal): String = NumberFormatter.format(value, this)
    private fun isEnglish() = AppSettings.isEnglish(this)
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        const val EXTRA_SECTION = "extra_section"
        const val SECTION_FIRST_STAGE = "first"
        const val SECTION_MULTIPLICATION = "multiplication"
        const val SECTION_CONTRACTS = "contracts"
        const val SECTION_DIVISION = "division"
        const val SECTION_POWERS = "powers"
        const val SECTION_ROOTS = "roots"

        private val MULTIPLICATION_OPERATION_COST = BigDecimal("100")
        private val DIVISION_OPERATION_COST = BigDecimal("500")
        private val POWERS_OPERATION_COST = BigDecimal("2500")
        private val ROOTS_OPERATION_COST = BigDecimal("5000")

        private val FIRST_STAGE_PURCHASES = setOf(
            "digit", "length", "power", "auto", "generator", "bonus",
            "energy_core", "formula_resonance", "generator_efficiency",
            "field_expansion", "addition", "cell_synergy", "formula_focus",
            "generator_reserve", "growth_discount"
        )
    }
}
