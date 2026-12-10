package com.example.formularosta.presentation.laboratory

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.formularosta.FormulaRostaApp
import com.example.formularosta.R
import com.example.formularosta.core.format.NumberFormatter
import com.example.formularosta.domain.economy.completedMultiplicationTrialsCount
import com.example.formularosta.domain.economy.multipliersPerSecond
import com.example.formularosta.domain.model.GameState
import com.example.formularosta.domain.repository.GameRepository
import com.example.formularosta.domain.repository.SettingsRepository
import com.example.formularosta.presentation.common.PassiveProductionTicker
import com.example.formularosta.presentation.tree.TreeActivity
import com.example.formularosta.presentation.trials.MultiplicationTrialsActivity
import com.example.formularosta.presentation.widget.ResearchTreeView
import java.math.BigDecimal

class LaboratoryActivity : Activity(), LabSectionHost {

    override val activity: Activity get() = this
    override lateinit var game: GameState
    override lateinit var tree: ResearchTreeView
    override lateinit var resourceText: TextView
    override lateinit var infoText: TextView
    override lateinit var actionHint: TextView
    override lateinit var actionButton: Button

    private lateinit var title: TextView
    private lateinit var treeTitle: TextView
    private lateinit var treeHint: TextView
    private var labId: String = "multiplication"
    private var productionTicker: PassiveProductionTicker? = null

    private val multiplicationSection by lazy { MultiplicationLabSection(this) }
    private val divisionSection by lazy { DivisionLabSection(this) }

    override val gameRepository: GameRepository
        get() = (application as FormulaRostaApp).container.gameRepository
    override val settingsRepository: SettingsRepository
        get() = (application as FormulaRostaApp).container.settingsRepository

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
        game = gameRepository.load()

        title = findViewById(R.id.labTitle)
        resourceText = findViewById(R.id.labResourceText)
        infoText = findViewById(R.id.labInfoText)
        actionHint = findViewById(R.id.labActionHint)
        actionButton = findViewById(R.id.labActionButton)
        treeTitle = findViewById(R.id.labTreeTitle)
        treeHint = findViewById(R.id.labTreeHint)

        findViewById<Button>(R.id.labBackButton).setOnClickListener { finish() }
        tree = ResearchTreeView(this) { isEnglish() }
        findViewById<FrameLayout>(R.id.labTreeContainer).addView(
            tree,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        )
        tree.onNodeClick = { nodeId -> onResearchNodeClick(nodeId) }
        findViewById<Button>(R.id.btnCenterTree).setOnClickListener { tree.resetView() }
        actionButton.setOnClickListener { confirmPrestige() }
        findViewById<Button>(R.id.labTrialsButton).setOnClickListener {
            startActivity(Intent(this, MultiplicationTrialsActivity::class.java))
        }
        findViewById<Button>(R.id.labOpenTreeButton).setOnClickListener {
            val section = if (labId == "multiplication") "multiplication" else "division"
            startActivity(
                Intent(this, TreeActivity::class.java)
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
            game = gameRepository.load()
            gameRepository.applyOfflineProgress(game)
            refresh()

            productionTicker?.stop(saveProgress = false)
            productionTicker = PassiveProductionTicker(
                gameRepository = gameRepository,
                settingsRepository = settingsRepository,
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

    override fun refresh() {
        val en = isEnglish()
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
            if (en) "Multipliers: ${format(game.multipliers)}  ·  Prestiges: ${game.multiplicationPrestiges}"
            else "Множители: ${format(game.multipliers)}  ·  Престижей: ${game.multiplicationPrestiges}"
        } else {
            if (en) "Multipliers: ${format(game.multipliers)}  ·  ${format(game.multipliersPerSecond)}/sec"
            else "Множители: ${format(game.multipliers)}  ·  ${format(game.multipliersPerSecond)}/сек"
        }

        if (isMultiplication) {
            treeTitle.text = if (en) "MULTIPLICATION RESEARCH TREE" else "ДЕРЕВО ИССЛЕДОВАНИЙ УМНОЖЕНИЯ"
            treeHint.text = if (en) "Drag in any direction to move the tree. Pinch to zoom. The diamond is a unique technology." else "Перетаскивай дерево в любом направлении. Масштаб меняется двумя пальцами. Ромб обозначает уникальную технологию."
            findViewById<Button>(R.id.btnCenterTree).text = if (en) "CENTER VIEW" else "К ЦЕНТРУ"
            multiplicationSection.refresh()
        } else {
            treeTitle.text = if (en) "DIVISION RESEARCH TREE" else "ДЕРЕВО ИССЛЕДОВАНИЙ ДЕЛЕНИЯ"
            treeHint.text = if (en) "The diamond node unlocks automatic multiplier production. Pan and zoom the research map." else "Ромб открывает автоматическое производство множителей. Карту исследований можно перемещать и масштабировать."
            findViewById<Button>(R.id.btnCenterTree).text = if (en) "CENTER VIEW" else "К ЦЕНТРУ"
            divisionSection.refresh()
        }
    }

    private fun onResearchNodeClick(nodeId: String) {
        if (labId == "multiplication") {
            multiplicationSection.onNodeClick(nodeId)
        } else {
            divisionSection.onNodeClick(nodeId)
        }
    }

    private fun confirmPrestige() {
        multiplicationSection.confirmPrestige()
    }

    override fun showInfo(message: String) {
        AlertDialog.Builder(this)
            .setMessage(message)
            .setPositiveButton(if (isEnglish()) "OK" else "ПОНЯТНО", null)
            .show()
    }

    override fun format(value: BigDecimal): String = NumberFormatter.format(value, this)
    override fun isEnglish(): Boolean = settingsRepository.isEnglish()

    companion object {
        const val EXTRA_LAB_ID = "lab_id"
    }
}
