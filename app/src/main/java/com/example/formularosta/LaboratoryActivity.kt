package com.example.formularosta

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.math.BigDecimal

class LaboratoryActivity : Activity() {
    private lateinit var game: GameState
    private lateinit var tree: ResearchTreeView
    private lateinit var title: TextView
    private lateinit var resourceText: TextView
    private lateinit var infoText: TextView
    private lateinit var actionHint: TextView
    private lateinit var actionButton: Button
    private lateinit var treeTitle: TextView
    private lateinit var treeHint: TextView
    private var labId: String = "multiplication"
    private var productionTicker: PassiveProductionTicker? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_lab_detail)
        val labDetailRoot = findViewById<View>(R.id.labDetailRoot)
        val labDetailLeft = labDetailRoot.paddingLeft
        val labDetailTop = labDetailRoot.paddingTop
        val labDetailRight = labDetailRoot.paddingRight
        val labDetailBottom = labDetailRoot.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(labDetailRoot) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                labDetailLeft + bars.left,
                labDetailTop + bars.top,
                labDetailRight + bars.right,
                labDetailBottom + bars.bottom
            )
            insets
        }
        labId = intent.getStringExtra(EXTRA_LAB_ID) ?: "multiplication"
        game = GameStorage.load(this)

        title = findViewById(R.id.labTitle)
        resourceText = findViewById(R.id.labResourceText)
        infoText = findViewById(R.id.labInfoText)
        actionHint = findViewById(R.id.labActionHint)
        actionButton = findViewById(R.id.labActionButton)
        treeTitle = findViewById(R.id.labTreeTitle)
        treeHint = findViewById(R.id.labTreeHint)

        findViewById<Button>(R.id.labBackButton).setOnClickListener { finish() }
        tree = ResearchTreeView(this)
        findViewById<FrameLayout>(R.id.labTreeContainer).addView(
            tree,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        )
        tree.onNodeClick = { nodeId -> onResearchNodeClick(nodeId) }
        findViewById<Button>(R.id.btnCenterTree).setOnClickListener { tree.resetView() }
        actionButton.setOnClickListener { confirmPrestige() }
        findViewById<Button>(R.id.labTrialsButton).setOnClickListener {
            startActivity(android.content.Intent(this, MultiplicationTrialsActivity::class.java))
        }
        findViewById<Button>(R.id.labOpenTreeButton).setOnClickListener {
            val section = if (labId == "multiplication") "multiplication" else "division"
            startActivity(
                android.content.Intent(this, TreeActivity::class.java)
                    .putExtra(TreeActivity.EXTRA_SECTION, section)
            )
        }
        // Полное дерево исследований находится на общей вкладке «Дерево».
        findViewById<View>(R.id.labTreeTitle).visibility = View.GONE
        findViewById<View>(R.id.labTreeHint).visibility = View.GONE
        findViewById<View>(R.id.btnCenterTree).visibility = View.GONE
        findViewById<View>(R.id.labTreeContainer).visibility = View.GONE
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
                onProductionUpdated = { refresh() }
            ).also { it.start() }
        }
    }

    override fun onPause() {
        productionTicker?.stop(saveProgress = true)
        productionTicker = null
        super.onPause()
    }

    private fun refresh() {
        val en = AppSettings.isEnglish(this)
        val isMultiplication = labId == "multiplication"
        title.text = if (isMultiplication) {
            if (en) "MULTIPLICATION LABORATORY" else "ЛАБОРАТОРИЯ УМНОЖЕНИЯ"
        } else {
            if (en) "DIVISION LABORATORY" else "ЛАБОРАТОРИЯ ДЕЛЕНИЯ"
        }
        findViewById<Button>(R.id.labOpenTreeButton).text =
            if (en) "OPEN RESEARCH TREE" else "ОТКРЫТЬ ДЕРЕВО ИССЛЕДОВАНИЙ"
        val trialsButton = findViewById<Button>(R.id.labTrialsButton)
        trialsButton.visibility = if (isMultiplication) View.VISIBLE else View.GONE
        trialsButton.text = if (en) {
            "MULTIPLICATION TRIALS · ${game.completedMultiplicationTrialsCount}/6"
        } else {
            "ИСПЫТАНИЯ УМНОЖЕНИЯ · ${game.completedMultiplicationTrialsCount}/6"
        }
        val trialsUnlocked = game.multiplicationPrestiges > 0L && game.multiplicationLabUnlocked
        trialsButton.isEnabled = trialsUnlocked
        trialsButton.alpha = if (trialsUnlocked) 1f else 0.5f
        resourceText.text = if (isMultiplication) {
            if (en) "Multipliers: ${NumberFormatter.format(game.multipliers, this)}  ·  Prestiges: ${game.multiplicationPrestiges}"
            else "Множители: ${NumberFormatter.format(game.multipliers, this)}  ·  Престижей: ${game.multiplicationPrestiges}"
        } else {
            if (en) "Multipliers: ${NumberFormatter.format(game.multipliers, this)}  ·  ${NumberFormatter.format(game.multipliersPerSecond, this)}/sec"
            else "Множители: ${NumberFormatter.format(game.multipliers, this)}  ·  ${NumberFormatter.format(game.multipliersPerSecond, this)}/сек"
        }

        if (isMultiplication) {
            val reward = game.prestigeReward()
            val ready = game.energy >= GameState.PRESTIGE_ENERGY_COST
            infoText.text = if (en) {
                "Prestige converts your current energy into Multipliers. Energy is always spent. Before buying the preservation technology, the normal run upgrades are reset too. After buying it, those upgrades remain."
            } else {
                "Престиж превращает накопленную энергию в множители. Энергия расходуется всегда. До покупки технологии сохранения сбрасываются также обычные улучшения текущего прохождения. После её покупки эти улучшения сохраняются."
            }
            actionHint.text = if (en) {
                "Current energy: ${NumberFormatter.format(game.energy, this)}\nRequired: ${GameState.PRESTIGE_ENERGY_LABEL}\nPrestige reward: +${NumberFormatter.format(reward, this)} multipliers"
            } else {
                "Текущая энергия: ${NumberFormatter.format(game.energy, this)}\nНеобходимо: ${GameState.PRESTIGE_ENERGY_LABEL}\nНаграда за престиж: +${NumberFormatter.format(reward, this)} множителей"
            }
            actionButton.visibility = View.VISIBLE
            actionButton.isEnabled = ready
            actionButton.alpha = if (ready) 1f else 0.55f
            actionButton.text = if (en) "PERFORM MULTIPLICATION PRESTIGE" else "ВЫПОЛНИТЬ ПРЕСТИЖ УМНОЖЕНИЯ"
            treeTitle.text = if (en) "MULTIPLICATION RESEARCH TREE" else "ДЕРЕВО ИССЛЕДОВАНИЙ УМНОЖЕНИЯ"
            treeHint.text = if (en) "Drag in any direction to move the tree. Pinch to zoom. The diamond is a unique technology." else "Перетаскивай дерево в любом направлении. Масштаб меняется двумя пальцами. Ромб обозначает уникальную технологию."
            findViewById<Button>(R.id.btnCenterTree).text = if (en) "CENTER VIEW" else "К ЦЕНТРУ"
            updateMultiplicationTree()
        } else {
            infoText.text = if (en) {
                "The Division Laboratory studies precision and unlocks automatic multiplier production. The automation technology is deliberately very expensive. Once purchased, it produces every second the same amount of Multipliers that the current prestige formula would award."
            } else {
                "Лаборатория деления исследует точность и открывает автоматическое производство множителей. Технология автоматизации намеренно очень дорогая. После покупки каждую секунду она производит столько множителей, сколько сейчас выдала бы формула престижа."
            }
            actionHint.text = if (en) {
                "Best recorded energy run: ${NumberFormatter.format(game.bestPrestigeEnergy.max(game.highestRunEnergy), this)}\nCurrent automatic production: ${NumberFormatter.format(game.multipliersPerSecond, this)} multipliers/sec"
            } else {
                "Лучшая накопленная энергия: ${NumberFormatter.format(game.bestPrestigeEnergy.max(game.highestRunEnergy), this)}\nТекущее автоматическое производство: ${NumberFormatter.format(game.multipliersPerSecond, this)} множителей/сек"
            }
            actionButton.visibility = View.GONE
            treeTitle.text = if (en) "DIVISION RESEARCH TREE" else "ДЕРЕВО ИССЛЕДОВАНИЙ ДЕЛЕНИЯ"
            treeHint.text = if (en) "The diamond node unlocks automatic multiplier production. Pan and zoom the research map." else "Ромб открывает автоматическое производство множителей. Карту исследований можно перемещать и масштабировать."
            findViewById<Button>(R.id.btnCenterTree).text = if (en) "CENTER VIEW" else "К ЦЕНТРУ"
            updateDivisionTree()
        }
    }

    private fun updateMultiplicationTree() {
        val state = when {
            game.keepProgressAfterPrestige -> TreeNodeState.MAXED
            game.multipliers >= BigDecimal.valueOf(GameState.KEEP_PROGRESS_COST) -> TreeNodeState.AVAILABLE
            else -> TreeNodeState.LOCKED
        }
        tree.setNodes(
            listOf(
                TreeNode("core", if (AppSettings.isEnglish(this)) "MULTIPLY" else "УМНОЖЕНИЕ", 0f, 0f, TreeNodeShape.HEXAGON, TreeNodeState.PURCHASED, ""),
                TreeNode("keep_progress", if (AppSettings.isEnglish(this)) "PRESERVE" else "СОХРАНЕНИЕ", 110f, -145f, TreeNodeShape.DIAMOND, state, "")
            )
        )
    }

    private fun updateDivisionTree() {
        val state = when {
            game.divisionAutomationUnlocked -> TreeNodeState.MAXED
            game.multipliers >= BigDecimal.valueOf(GameState.DIVISION_AUTOMATION_COST) -> TreeNodeState.AVAILABLE
            else -> TreeNodeState.LOCKED
        }
        tree.setNodes(
            listOf(
                TreeNode("core", if (AppSettings.isEnglish(this)) "DIVISION" else "ДЕЛЕНИЕ", 0f, 0f, TreeNodeShape.HEXAGON, TreeNodeState.PURCHASED, ""),
                TreeNode("auto_multipliers", if (AppSettings.isEnglish(this)) "AUTO MULTIPLIERS" else "АВТОМНОЖИТЕЛИ", 110f, 145f, TreeNodeShape.DIAMOND, state, "")
            )
        )
    }

    private fun onResearchNodeClick(nodeId: String) {
        val en = AppSettings.isEnglish(this)
        when (nodeId) {
            "keep_progress" -> {
                if (game.keepProgressAfterPrestige) {
                    showInfo(if (en) "Already purchased. Normal upgrades will no longer reset after multiplication prestige. Energy is still spent to perform prestige." else "Уже куплено. Обычные улучшения больше не сбрасываются после престижа умножения. Сама энергия по-прежнему расходуется.")
                    return
                }
                val cost = BigDecimal.valueOf(GameState.KEEP_PROGRESS_COST)
                if (game.multipliers < cost) {
                    showInfo(if (en) "Unique technology: Preserve Progress. Cost: ${NumberFormatter.format(cost, this)} multipliers. You have ${NumberFormatter.format(game.multipliers, this)}." else "Уникальная технология «Сохранение прогресса». Стоимость: ${NumberFormatter.format(cost, this)} множителей. У тебя: ${NumberFormatter.format(game.multipliers, this)}.")
                    return
                }
                AlertDialog.Builder(this)
                    .setTitle(if (en) "Preserve Progress" else "Сохранение прогресса")
                    .setMessage(if (en) "Spend ${NumberFormatter.format(cost, this)} Multipliers? After this, normal upgrades and unlocked digits will remain after Multiplication Prestige. Energy will still be spent." else "Потратить ${NumberFormatter.format(cost, this)} множителей? После покупки обычные улучшения и открытые цифры будут сохраняться после престижа умножения. Энергия всё равно будет расходоваться.")
                    .setNegativeButton(if (en) "CANCEL" else "ОТМЕНА", null)
                    .setPositiveButton(if (en) "BUY" else "КУПИТЬ") { _, _ ->
                        game.multipliers = game.multipliers.subtract(cost)
                        game.keepProgressAfterPrestige = true
                        GameStorage.save(this, game)
                        refresh()
                    }.show()
            }
            "auto_multipliers" -> {
                if (game.divisionAutomationUnlocked) {
                    showInfo(if (en) "Automatic multiplier production is already active: ${NumberFormatter.format(game.multipliersPerSecond, this)}/sec." else "Автоматическое производство уже работает: ${NumberFormatter.format(game.multipliersPerSecond, this)}/сек.")
                    return
                }
                val cost = BigDecimal.valueOf(GameState.DIVISION_AUTOMATION_COST)
                if (game.multipliers < cost) {
                    showInfo(if (en) "Automatic Reproduction is a costly unique technology. Cost: ${NumberFormatter.format(cost, this)} multipliers. You have ${NumberFormatter.format(game.multipliers, this)}." else "«Автоматическое воспроизводство» — дорогая уникальная технология. Стоимость: ${NumberFormatter.format(cost, this)} множителей. У тебя: ${NumberFormatter.format(game.multipliers, this)}.")
                    return
                }
                AlertDialog.Builder(this)
                    .setTitle(if (en) "Automatic Reproduction" else "Автоматическое воспроизводство")
                    .setMessage(if (en) "Spend ${NumberFormatter.format(cost, this)} Multipliers to unlock automatic production? The production rate will equal the current prestige reward per second." else "Потратить ${NumberFormatter.format(cost, this)} множителей и открыть автоматическое производство? Скорость производства будет равна текущей награде за престиж в секунду.")
                    .setNegativeButton(if (en) "CANCEL" else "ОТМЕНА", null)
                    .setPositiveButton(if (en) "UNLOCK" else "ОТКРЫТЬ") { _, _ ->
                        game.multipliers = game.multipliers.subtract(cost)
                        game.divisionAutomationUnlocked = true
                        GameStorage.save(this, game)
                        refresh()
                    }.show()
            }
        }
    }

    private fun confirmPrestige() {
        val en = AppSettings.isEnglish(this)
        val reward = game.prestigeReward()
        if (reward <= BigDecimal.ZERO) return
        val resetDescription = if (game.keepProgressAfterPrestige) {
            if (en) "Energy will be spent, but your normal upgrades and unlocked digits will be preserved." else "Энергия будет потрачена, но обычные улучшения и открытые цифры сохранятся."
        } else {
            if (en) "Energy and normal run upgrades will be reset. Your Multipliers, laboratory research and achievements will remain." else "Энергия и обычные улучшения текущего прохождения будут сброшены. Множители, исследования лабораторий и достижения сохранятся."
        }
        AlertDialog.Builder(this)
            .setTitle(if (en) "Start Multiplication Prestige?" else "Запустить престиж умножения?")
            .setMessage(
                (if (en) "You will receive ${NumberFormatter.format(reward, this)} Multipliers.\n\n" else "Ты получишь ${NumberFormatter.format(reward, this)} множителей.\n\n") + resetDescription
            )
            .setNegativeButton(if (en) "CANCEL" else "ОТМЕНА", null)
            .setPositiveButton(if (en) "PRESTIGE" else "ПРЕСТИЖ") { _, _ ->
                game.completeMultiplicationPrestige(reward)
                GameStorage.save(this, game)
                Toast.makeText(
                    this,
                    if (en) "+${NumberFormatter.format(reward, this)} Multipliers received" else "Получено множителей: +${NumberFormatter.format(reward, this)}",
                    Toast.LENGTH_LONG
                ).show()
                refresh()
            }.show()
    }

    private fun showInfo(message: String) {
        AlertDialog.Builder(this)
            .setMessage(message)
            .setPositiveButton(if (AppSettings.isEnglish(this)) "OK" else "ПОНЯТНО", null)
            .show()
    }

    companion object {
        const val EXTRA_LAB_ID = "lab_id"
    }
}
