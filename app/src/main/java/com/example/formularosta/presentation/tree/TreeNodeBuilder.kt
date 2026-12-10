package com.example.formularosta.presentation.tree

import android.graphics.Color
import com.example.formularosta.domain.board.HexBoard
import com.example.formularosta.domain.economy.automationEfficiencyUpgradeCost
import com.example.formularosta.domain.economy.cellSynergyUpgradeCost
import com.example.formularosta.domain.economy.energyCoreUpgradeCost
import com.example.formularosta.domain.economy.fieldExpansionCost
import com.example.formularosta.domain.economy.formulaFocusUpgradeCost
import com.example.formularosta.domain.economy.formulaResonanceUpgradeCost
import com.example.formularosta.domain.economy.generatorBoostUpgradeCost
import com.example.formularosta.domain.economy.generatorEfficiencyUpgradeCost
import com.example.formularosta.domain.economy.generatorReserveUpgradeCost
import com.example.formularosta.domain.economy.growthDiscountUpgradeCost
import com.example.formularosta.domain.economy.multiplierPowerUpgradeCost
import com.example.formularosta.domain.economy.multiplierResonanceUpgradeCost
import com.example.formularosta.domain.economy.numberLengthUpgradeCost
import com.example.formularosta.domain.economy.operationBonusUpgradeCost
import com.example.formularosta.domain.economy.powerUpgradeCost
import com.example.formularosta.domain.economy.prestigeYieldUpgradeCost
import com.example.formularosta.domain.economy.taskTokenUpgradeCost
import com.example.formularosta.domain.economy.tokenEfficiencyUpgradeCost
import com.example.formularosta.domain.economy.trialTimeUpgradeCost
import com.example.formularosta.domain.economy.trialTokenUpgradeCost
import com.example.formularosta.domain.economy.digitUpgradeCost
import com.example.formularosta.domain.economy.additionUpgradeCost
import com.example.formularosta.domain.economy.autoUpgradeCost
import com.example.formularosta.domain.model.GameState
import com.example.formularosta.domain.model.tree.TreeNode
import com.example.formularosta.domain.model.tree.TreeNodeShape
import com.example.formularosta.domain.model.tree.TreeNodeState
import java.math.BigDecimal
import java.math.RoundingMode

/** Строит узлы и цены дерева исследований для текущей ветви и состояния игры. */
internal class TreeNodeBuilder(
    private val game: GameState,
    private val isEnglish: Boolean,
    private val selectedSection: String
) {

    /** Первое дерево содержит ровно 15 покупаемых улучшений + центральное ядро. */
    fun firstStageNodes(): List<TreeNode> {
        val accent = Color.rgb(240, 56, 255)
        val energy = game.energy
        val nodes = mutableListOf<TreeNode>()

        nodes += node(
            "core",
            if (isEnglish) "FIRST STAGE" else "ПЕРВЫЙ ЭТАП",
            0f, 0f,
            TreeNodeShape.HEXAGON,
            TreeNodeState.PURCHASED,
            accent,
            parentIds = emptyList()
        )

        // Ветка конструктора: расширение поля -> цифры -> разрядность -> синергия клеток.
        nodes += repeatNode(
            "field_expansion", if (isEnglish) "FIELD EXPANSION" else "РАСШИРЕНИЕ ПОЛЯ",
            -235f, -175f, TreeNodeShape.CIRCLE,
            (game.fieldRadius - 1).coerceAtLeast(0), HexBoard.MAX_RADIUS - 1,
            firstStageCost("field_expansion"), energy, accent,
            parentIds = listOf("core")
        )
        nodes += repeatNode(
            "digit", if (isEnglish) "NEW DIGITS" else "НОВЫЕ ЦИФРЫ",
            -455f, -300f, TreeNodeShape.CIRCLE,
            (game.maxUnlockedDigit - 1).coerceAtLeast(0), 8,
            firstStageCost("digit"), energy, accent,
            parentIds = listOf("field_expansion")
        )
        nodes += repeatNode(
            "length", if (isEnglish) "NUMBER CAPACITY" else "РАЗРЯДНОСТЬ ЧИСЕЛ",
            -675f, -175f, TreeNodeShape.CIRCLE,
            (game.maxNumberDigits - 2).coerceAtLeast(0), 7,
            firstStageCost("length"), energy, accent,
            parentIds = listOf("digit")
        )
        nodes += repeatNode(
            "cell_synergy", if (isEnglish) "CELL SYNERGY" else "СИНЕРГИЯ КЛЕТОК",
            -895f, -300f, TreeNodeShape.CIRCLE,
            game.cellSynergyLevel, 5,
            firstStageCost("cell_synergy"), energy, accent,
            parentIds = listOf("length")
        )

        // Ветка математики: сложение -> награда -> сложность -> резонанс -> фокус формул.
        nodes += oneTimeNode(
            "addition", if (isEnglish) "ADDITION +" else "СЛОЖЕНИЕ +",
            235f, -175f, !game.additionUnlocked,
            firstStageCost("addition"), energy, accent,
            parentIds = listOf("core")
        )
        nodes += repeatNode(
            "power", if (isEnglish) "REWARD BOOST" else "УСИЛИТЕЛЬ НАГРАДЫ",
            455f, -300f, TreeNodeShape.CIRCLE,
            game.powerLevel, 20,
            firstStageCost("power"), energy, accent,
            parentIds = listOf("addition")
        )
        nodes += repeatNode(
            "bonus", if (isEnglish) "COMPLEXITY" else "СЛОЖНОСТЬ ФОРМУЛ",
            675f, -175f, TreeNodeShape.CIRCLE,
            game.operationBonusLevel, 20,
            firstStageCost("bonus"), energy, accent,
            parentIds = listOf("power")
        )
        nodes += repeatNode(
            "formula_resonance", if (isEnglish) "RESONANCE" else "РЕЗОНАНС ФОРМУЛ",
            895f, -300f, TreeNodeShape.CIRCLE,
            game.formulaResonanceLevel, 10,
            firstStageCost("formula_resonance"), energy, accent,
            parentIds = listOf("bonus")
        )
        nodes += repeatNode(
            "formula_focus", if (isEnglish) "FORMULA FOCUS" else "ФОКУС ФОРМУЛ",
            1115f, -175f, TreeNodeShape.CIRCLE,
            game.formulaFocusLevel, 10,
            firstStageCost("formula_focus"), energy, accent,
            parentIds = listOf("formula_resonance")
        )

        // Ветка производства: генератор -> турбо -> эффективность -> энергоядро -> резерв.
        nodes += repeatNode(
            "auto", if (isEnglish) "GENERATOR" else "ГЕНЕРАТОР",
            235f, 190f, TreeNodeShape.CIRCLE,
            game.autoLevel, 20,
            firstStageCost("auto"), energy, accent,
            parentIds = listOf("core")
        )
        nodes += repeatNode(
            "generator", if (isEnglish) "TURBO" else "ТУРБОГЕНЕРАТОР",
            455f, 315f, TreeNodeShape.CIRCLE,
            game.generatorBoostLevel, 20,
            firstStageCost("generator"), energy, accent,
            parentIds = listOf("auto")
        )
        nodes += repeatNode(
            "generator_efficiency", if (isEnglish) "EFFICIENCY" else "ЭФФЕКТИВНОСТЬ",
            675f, 190f, TreeNodeShape.CIRCLE,
            game.generatorEfficiencyLevel, 10,
            firstStageCost("generator_efficiency"), energy, accent,
            parentIds = listOf("generator")
        )
        nodes += repeatNode(
            "energy_core", if (isEnglish) "ENERGY CORE" else "ЭНЕРГОЯДРО",
            895f, 315f, TreeNodeShape.CIRCLE,
            game.energyCoreLevel, 10,
            firstStageCost("energy_core"), energy, accent,
            parentIds = listOf("generator_efficiency")
        )
        nodes += repeatNode(
            "generator_reserve", if (isEnglish) "GENERATOR RESERVE" else "РЕЗЕРВ ГЕНЕРАТОРА",
            1115f, 190f, TreeNodeShape.CIRCLE,
            game.generatorReserveLevel, 10,
            firstStageCost("generator_reserve"), energy, accent,
            parentIds = listOf("energy_core")
        )

        // Экономическая ветвь доступна сразу и постепенно удешевляет остальные покупки.
        nodes += repeatNode(
            "growth_discount", if (isEnglish) "COST REDUCTION" else "ЭКОНОМИЯ ЭНЕРГИИ",
            -235f, 205f, TreeNodeShape.CIRCLE,
            game.growthDiscountLevel, 5,
            firstStageCost("growth_discount"), energy, accent,
            parentIds = listOf("core")
        )

        return nodes
    }

    fun multiplicationNodes(): List<TreeNode> {
        // Отдельная золотая ветвь лаборатории. Все исследовательские узлы
        // здесь покупаются за валюту «Множители», испытания вынесены на экран лаборатории.
        val accent = Color.rgb(255, 190, 80)
        val unlocked = game.multiplicationLabUnlocked
        return listOf(
            node(
                "multiplication_core",
                if (isEnglish) "MULTIPLICATION" else "УМНОЖЕНИЕ",
                0f, 0f, TreeNodeShape.CORE,
                if (unlocked) TreeNodeState.PURCHASED else TreeNodeState.LOCKED,
                accent,
                parentIds = emptyList()
            ),
            node(
                "multiplication_operation",
                if (isEnglish) "UNLOCK ×" else "ОТКРЫТЬ ×",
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
                "prestige_yield", if (isEnglish) "PRESTIGE YIELD" else "ДОХОД ПРЕСТИЖА",
                465f, -185f, game.prestigeYieldLevel, 20,
                game.prestigeYieldUpgradeCost(), unlocked, accent,
                parentIds = listOf("multiplication_operation")
            ),
            researchLevelNode(
                "multiplier_power", if (isEnglish) "ENERGY LINK" else "ЭНЕРГОСВЯЗЬ",
                465f, 185f, game.multiplierPowerLevel, 20,
                game.multiplierPowerUpgradeCost(), unlocked, accent,
                parentIds = listOf("multiplication_operation")
            ),
            researchLevelNode(
                "multiplier_resonance", if (isEnglish) "PRESTIGE ECHO" else "ЭХО ПРЕСТИЖА",
                700f, 0f, game.multiplierResonanceLevel, 10,
                game.multiplierResonanceUpgradeCost(), unlocked, accent,
                parentIds = listOf("prestige_yield", "multiplier_power")
            ),
            node(
                "keep_progress", if (isEnglish) "PRESERVE" else "СОХРАНЕНИЕ",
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

    fun contractNodes(): List<TreeNode> {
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
                if (isEnglish) "RESEARCH ARCHIVE" else "АРХИВ ИССЛЕДОВАНИЙ",
                0f, 0f, TreeNodeShape.CORE,
                TreeNodeState.PURCHASED, accent,
                parentIds = emptyList()
            ),
            node(
                "task_token_reward",
                if (isEnglish) "TASK REWARDS" else "НАГРАДЫ ЗАДАНИЙ",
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
                if (isEnglish) "TRIAL REWARDS" else "НАГРАДЫ ИСПЫТАНИЙ",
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
                if (isEnglish) "EXTRA TIME" else "ЗАПАС ВРЕМЕНИ",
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
                if (isEnglish) "TOKEN EFFICIENCY" else "ЭФФЕКТИВНОСТЬ ЖЕТОНОВ",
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

    fun divisionNodes(): List<TreeNode> {
        val accent = Color.rgb(53, 200, 255)
        return listOf(
            node(
                "division_core",
                if (isEnglish) "DIVISION" else "ДЕЛЕНИЕ",
                0f, 0f, TreeNodeShape.HEXAGON,
                TreeNodeState.LOCKED,
                accent,
                parentIds = emptyList()
            ),
            node(
                "division_operation",
                if (isEnglish) "UNLOCK ÷" else "ОТКРЫТЬ ÷",
                -230f, -160f, TreeNodeShape.HEXAGON,
                TreeNodeState.LOCKED,
                accent,
                parentIds = listOf("division_core")
            ),
            node(
                "auto_multipliers",
                if (isEnglish) "AUTO MULTIPLIERS" else "АВТОМНОЖИТЕЛИ",
                -460f, -280f, TreeNodeShape.DIAMOND,
                TreeNodeState.LOCKED,
                accent,
                parentIds = listOf("division_operation")
            ),
            node(
                "automation_efficiency",
                if (isEnglish) "AUTOMATION" else "АВТОМАТИЗАЦИЯ",
                -690f, -160f, TreeNodeShape.CIRCLE,
                TreeNodeState.LOCKED,
                accent,
                parentIds = listOf("auto_multipliers")
            )
        )
    }

    fun futureLabNodes(section: String): List<TreeNode> {
        val powers = section == TreeActivity.SECTION_POWERS
        val accent = if (powers) Color.rgb(173, 140, 255) else Color.rgb(84, 221, 163)
        val label = if (powers) {
            if (isEnglish) "POWERS" else "СТЕПЕНИ"
        } else {
            if (isEnglish) "ROOTS" else "КОРНИ"
        }
        val unlocked = if (powers) game.powersUnlocked else game.rootsUnlocked
        val prerequisiteUnlocked = if (powers) {
            game.additionUnlocked && game.multiplicationUnlocked && game.divisionUnlocked
        } else {
            game.additionUnlocked && game.multiplicationUnlocked && game.divisionUnlocked && game.powersUnlocked
        }
        val operationCost = if (powers) POWERS_OPERATION_COST else ROOTS_OPERATION_COST
        val operationTitle = if (powers) {
            if (isEnglish) "UNLOCK ^" else "ОТКРЫТЬ ^"
        } else {
            if (isEnglish) "UNLOCK √" else "ОТКРЫТЬ √"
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

    fun isTreeNodePurchased(id: String): Boolean = when (selectedSection) {
        TreeActivity.SECTION_FIRST_STAGE -> when (id) {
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
        TreeActivity.SECTION_MULTIPLICATION -> when (id) {
            "multiplication_core" -> game.multiplicationLabUnlocked
            "multiplication_operation" -> game.multiplicationUnlocked
            "prestige_yield" -> game.prestigeYieldLevel > 0
            "multiplier_power" -> game.multiplierPowerLevel > 0
            "multiplier_resonance" -> game.multiplierResonanceLevel > 0
            "keep_progress" -> game.keepProgressAfterPrestige
            else -> false
        }
        TreeActivity.SECTION_CONTRACTS -> when (id) {
            "contracts_core" -> true
            "task_token_reward" -> game.taskTokenUpgradeLevel > 0
            "trial_token_reward" -> game.trialTokenUpgradeLevel > 0
            "trial_time" -> game.trialTimeUpgradeLevel > 0
            "token_efficiency" -> game.tokenEfficiencyUpgradeLevel > 0
            else -> false
        }
        TreeActivity.SECTION_DIVISION -> when (id) {
            "division_core" -> game.divisionLabUnlocked
            "division_operation" -> game.divisionUnlocked
            "auto_multipliers" -> game.divisionAutomationUnlocked
            "automation_efficiency" -> game.automationEfficiencyLevel > 0
            else -> false
        }
        TreeActivity.SECTION_POWERS -> when (id) {
            "future_core" -> true
            "powers_operation" -> game.powersUnlocked
            else -> false
        }
        TreeActivity.SECTION_ROOTS -> when (id) {
            "future_core" -> true
            "roots_operation" -> game.rootsUnlocked
            else -> false
        }
        else -> false
    }

    /** Базовая цена узла первого этапа до применения скидки. */
    fun firstStageBaseCost(id: String): BigDecimal = when (id) {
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
    fun firstStageCost(id: String): BigDecimal {
        val base = firstStageBaseCost(id)
        if (id == "growth_discount" || base == BigDecimal.ZERO) return base
        val discountPercent = (game.growthDiscountLevel.coerceIn(0, 5) * 4).coerceAtMost(20)
        val remainingPercent = 100 - discountPercent
        return base.multiply(BigDecimal.valueOf(remainingPercent.toLong()))
            .divide(BigDecimal.valueOf(100L), 0, RoundingMode.CEILING)
    }

    fun firstStageLevel(id: String): Int = when (id) {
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

    fun firstStageMaxLevel(id: String): Int = when (id) {
        "digit" -> 8
        "length" -> 7
        "energy_core", "formula_resonance", "generator_efficiency", "formula_focus", "generator_reserve" -> 10
        "power", "auto", "generator", "bonus" -> 20
        "field_expansion" -> HexBoard.MAX_RADIUS - 1
        "cell_synergy", "growth_discount" -> 5
        else -> 1
    }

    fun firstStageTitle(id: String): String = when (id) {
        "digit" -> if (isEnglish) "Digit expansion" else "Расширение набора цифр"
        "length" -> if (isEnglish) "Number capacity" else "Разрядность чисел"
        "power" -> if (isEnglish) "Reward amplifier" else "Усилитель награды"
        "auto" -> if (isEnglish) "Auto generator" else "Автогенератор"
        "generator" -> if (isEnglish) "Turbo generator" else "Турбогенератор"
        "bonus" -> if (isEnglish) "Complexity bonus" else "Бонус за сложность"
        "energy_core" -> if (isEnglish) "Energy Core" else "Энергетическое ядро"
        "formula_resonance" -> if (isEnglish) "Formula Resonance" else "Резонанс формул"
        "generator_efficiency" -> if (isEnglish) "Generator Efficiency" else "Эффективность генератора"
        "field_expansion" -> if (isEnglish) "Hex Field Expansion" else "Расширение шестиугольного поля"
        "addition" -> if (isEnglish) "Addition Operation" else "Операция сложения"
        "cell_synergy" -> if (isEnglish) "Cell Synergy" else "Синергия клеток"
        "formula_focus" -> if (isEnglish) "Formula Focus" else "Фокус формул"
        "generator_reserve" -> if (isEnglish) "Generator Reserve" else "Резерв генератора"
        "growth_discount" -> if (isEnglish) "Upgrade Cost Reduction" else "Экономия энергии"
        else -> if (isEnglish) "Research node" else "Узел исследования"
    }

    fun firstStageDescription(id: String): String = when (id) {
        "digit" -> if (isEnglish) "Unlocks the next digit for constructing formulas. Maximum: digit 9." else "Открывает следующую цифру для составления формул. Максимум — цифра 9."
        "length" -> if (isEnglish) "Increases the maximum number length by one digit." else "Увеличивает максимальную длину числа на один разряд."
        "power" -> if (isEnglish) "Each level adds +1 to energy earned from successful hexagon formulas." else "Каждый уровень увеличивает множитель энергии за успешные формулы на шестиугольном поле."
        "auto" -> if (isEnglish) "Adds 5 base energy per second for each level." else "Каждый уровень добавляет 5 базовых энергий в секунду."
        "generator" -> if (isEnglish) "Increases the passive generator output." else "Увеличивает пассивное производство автогенератора."
        "bonus" -> if (isEnglish) "Increases the extra reward granted for each operation in a formula." else "Увеличивает дополнительную награду за каждый знак операции в формуле."
        "energy_core" -> if (isEnglish) "Each level increases formula rewards by 20%." else "Каждый уровень увеличивает награду за формулы на 20%."
        "formula_resonance" -> if (isEnglish) "Each level adds 2 extra energy per operation in a formula." else "Каждый уровень добавляет 2 единицы дополнительной энергии за каждый знак операции."
        "generator_efficiency" -> if (isEnglish) "Each level increases passive generator output by 20%." else "Каждый уровень увеличивает пассивное производство энергии на 20%."
        "field_expansion" -> if (isEnglish) "Each level adds one ring of six hexagons around the current field. The field can grow to 37 cells." else "Каждый уровень добавляет внешний ряд шестиугольных клеток. Максимальный размер поля — 37 клеток."
        "addition" -> if (isEnglish) "Unlocks the + sign for connecting neighbouring hexagonal cells." else "Открывает знак + для соединения соседних шестиугольных клеток."
        "cell_synergy" -> if (isEnglish) "Each level adds 8% formula Energy for every selected cell after the second one. Maximum: 5 levels." else "Каждый уровень добавляет 8% к награде за формулу за каждую выбранную клетку после второй. Максимум — 5 уровней."
        "formula_focus" -> if (isEnglish) "Each level increases the base Energy reward from formulas by 12%. Maximum: 10 levels." else "Каждый уровень увеличивает базовую награду энергии за формулы на 12%. Максимум — 10 уровней."
        "generator_reserve" -> if (isEnglish) "Each level increases passive generator production by 15%. The bonus also applies to offline production. Maximum: 10 levels." else "Каждый уровень увеличивает пассивное производство генератора на 15%. Бонус также действует на офлайн-доход. Максимум — 10 уровней."
        "growth_discount" -> if (isEnglish) "Each level reduces the cost of all other First Stage upgrades by 4%. Maximum discount: 20%. This upgrade does not discount itself." else "Каждый уровень снижает стоимость остальных улучшений первого этапа на 4%. Максимальная скидка — 20%. На собственную стоимость улучшение не влияет."
        else -> ""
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

    companion object {
        // Снижено для более быстрого доступа к умножению после первого престижа.
        val MULTIPLICATION_OPERATION_COST: BigDecimal = BigDecimal("5")
        val POWERS_OPERATION_COST: BigDecimal = BigDecimal("2500")
        val ROOTS_OPERATION_COST: BigDecimal = BigDecimal("5000")

        val FIRST_STAGE_PURCHASES = setOf(
            "digit", "length", "power", "auto", "generator", "bonus",
            "energy_core", "formula_resonance", "generator_efficiency",
            "field_expansion", "addition", "cell_synergy", "formula_focus",
            "generator_reserve", "growth_discount"
        )
    }
}
