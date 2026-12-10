package com.example.formularosta.presentation.help

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.formularosta.FormulaRostaApp
import com.example.formularosta.R
import com.example.formularosta.domain.repository.SettingsRepository

class HelpActivity : Activity() {

    private lateinit var container: LinearLayout

    private val settings: SettingsRepository by lazy {
        (application as FormulaRostaApp).container.settingsRepository
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_help)

        val helpRoot = findViewById<android.view.View>(R.id.helpRoot)
        val helpLeft = helpRoot.paddingLeft
        val helpTop = helpRoot.paddingTop
        val helpRight = helpRoot.paddingRight
        val helpBottom = helpRoot.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(helpRoot) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                helpLeft + bars.left,
                helpTop + bars.top,
                helpRight + bars.right,
                helpBottom + bars.bottom
            )
            insets
        }

        container = findViewById(R.id.helpSectionsContainer)
        findViewById<Button>(R.id.helpBackButton).setOnClickListener { finish() }
        refresh()
    }

    override fun onResume() {
        super.onResume()
        if (::container.isInitialized) refresh()
    }

    private fun refresh() {
        val en = settings.isEnglish()
        findViewById<TextView>(R.id.helpTitle).text = if (en) "HELP & GUIDE" else "ПОМОЩЬ И ОБУЧЕНИЕ"
        findViewById<Button>(R.id.helpBackButton).text = if (en) "BACK TO GAME" else "НАЗАД К ИГРЕ"
        container.removeAllViews()

        val sections = if (en) listOf(
            "MAIN SCREEN" to "The top panel shows Energy and a short production summary. The central panel is the hexagon puzzle: numbers are printed inside the cells, while mathematical signs appear on the connections between neighbouring cells. The bottom navigation opens Settings, Tree, Achievements, Laboratories and Help.",
            "HEXAGON CONSTRUCTOR" to "Tap a hexagon with a number, choose an available mathematical sign, then tap a neighbouring hexagon. You cannot use the same cell twice in one formula or connect non-neighbouring cells. Press Run Formula to calculate the chain. After a successful formula, only the used cells receive new random numbers.",
            "OPERATIONS" to "Minus is available from the beginning. Addition is opened in the First Stage tree. Multiplication is opened in the Multiplication tree. Division, Powers and Roots are displayed as future branches and are currently locked.",
            "ENERGY AND PRODUCTION" to "A positive formula gives Energy. The base reward for a positive formula is multiplied by 10 in the current balance version. Each Auto Generator level produces 5 base Energy per second before Turbo and Efficiency bonuses. Production is calculated for time spent in the background or while the app is closed. Formula Amplifier increases the formula reward multiplier; Energy Core increases formula rewards by 20% per level; Generator Efficiency improves passive production by 20% per level.",
            "RESEARCH TREE" to "Open Tree to switch between First Stage, Multiplication, Division, Powers and Roots. Drag the map in any direction and pinch to zoom. Nodes are connected to their prerequisites: a child node cannot be purchased until its parent research has been purchased. Hexagons are one-time unlocks, circles are repeatable upgrades, diamonds are unique technologies. The Multiplication branch uses its own gold nucleus and split research paths.",
            "MULTIPLICATION PRESTIGE" to "When you have at least 256.00e308 Energy, open the Multiplication Laboratory and perform Prestige. The current Energy is converted into Multipliers. Unless Preserve Progress has been purchased, ordinary run upgrades are reset. Laboratory research and Multipliers remain.",
            "LABORATORIES" to "The Multiplication Laboratory is the only implemented laboratory branch; it unlocks after the first Multiplication Prestige. Division, Powers and Roots are currently locked and reserved for later updates. Multiplication research improves prestige rewards, permanent formula strength and prestige technologies.",
            "TASKS AND RESEARCH TOKENS" to "Completing a task awards Research Tokens instead of an extra Energy bonus. Spend Research Tokens in the separate Tasks & Trials tree tab to increase task rewards, trial rewards, trial time and token efficiency. The normal Energy reward for a valid positive formula remains unchanged.",
            "MULTIPLICATION TRIALS" to "The Multiplication branch contains six one-time trials. 1) Energy Drought: -40% formula Energy during the trial, then +15% formula Energy permanently. 2) Silent Generator: passive Energy production is disabled, then +20% passive production permanently. 3) Short Circuit: each formula must use exactly two cells, then formula Energy is increased by 20% permanently. 4) Limited Set: only digits 0–3 may be used, then formulas with at least three cells gain +15% Energy. 5) Long Route: every formula must use at least four cells, then Prestige Multiplier rewards increase by 15%. 6) Overload: only 45 seconds and -25% formula Energy, then Research Token rewards increase by 20%. First completion also awards Research Tokens.",
            "ACHIEVEMENTS AND SETTINGS" to "Achievement conditions are hidden until an achievement is unlocked. Settings let you change the language, number display format, save progress or reset the save. Reset requires five deliberate presses."
        ) else listOf(
            "ГЛАВНЫЙ ЭКРАН" to "В верхней панели показаны энергия и краткая сводка производства. В центре находится шестиугольный конструктор: цифры расположены внутри клеток, а математические знаки — на соединениях между соседними клетками. Внизу находятся Настройки, Дерево, Достижения, Лаборатории и Помощь.",
            "ШЕСТИУГОЛЬНЫЙ КОНСТРУКТОР" to "Нажми на шестиугольник с числом, выбери доступный математический знак, затем нажми на соседний шестиугольник. Одну клетку нельзя использовать дважды в одной формуле, а соединять можно только соседние клетки. Нажми «Запустить формулу», чтобы вычислить цепочку. После успешного вычисления новые случайные числа появляются только в использованных клетках.",
            "МАТЕМАТИЧЕСКИЕ ОПЕРАЦИИ" to "В начале доступно вычитание. Сложение открывается в дереве «Первый этап». Умножение открывается в дереве «Умножение». Деление, степени и корни пока показаны как будущие ветви и закрыты.",
            "ЭНЕРГИЯ И ПРОИЗВОДСТВО" to "За положительную формулу начисляется энергия. Начальная награда за вычисления увеличена для более плавного развития. Автогенератор производит энергию каждую секунду и учитывает производство, пока приложение находится в фоне или закрыто. Усилитель формул увеличивает награду, Энергетическое ядро повышает награду за формулы, а Эффективность генератора улучшает пассивное производство.",
            "ДЕРЕВО ИССЛЕДОВАНИЙ" to "Во вкладке «Дерево» можно переключаться между Первым этапом, Умножением, Делением, Степенями и Корнями. Карту можно перемещать в любом направлении и масштабировать двумя пальцами. Узлы связаны с необходимыми предыдущими исследованиями: дочерний узел нельзя купить, пока не приобретён родительский. Шестиугольники — одноразовые открытия, круги — многоуровневые улучшения, ромбы — уникальные технологии. Ветка умножения имеет собственное золотое ядро и разветвлённые пути исследований.",
            "ПРЕСТИЖ УМНОЖЕНИЯ" to "Когда накоплено не менее 256.00e308 энергии, открой лабораторию умножения и запусти престиж. Текущая энергия превратится в множители. Если технология «Сохранение прогресса» ещё не куплена, обычные улучшения текущего прохождения сбросятся. Лабораторные исследования и множители сохраняются.",
            "ЛАБОРАТОРИИ" to "Лаборатория умножения — единственная реализованная лабораторная ветвь; она открывается после первого престижа умножения. Деление, степени и корни пока закрыты и будут добавлены позже. Исследования умножения повышают награду за престиж, силу формул и открывают постоянные технологии.",
            "ЗАДАНИЯ И ЖЕТОНЫ ИССЛЕДОВАНИЙ" to "За выполнение задания выдаются жетоны исследований вместо дополнительной награды энергией. Потрать их в отдельной вкладке дерева «Задания и испытания»: там можно увеличить награду за задания, награду за испытания, время прохождения и эффективность жетонов. Обычная награда энергии за положительную формулу сохраняется.",
            "ИСПЫТАНИЯ УМНОЖЕНИЯ" to "В ветви «Умножение» находятся шесть одноразовых испытаний. 1) Энергетическая засуха: −40% энергии за формулы на время испытания, затем +15% к энергии за формулы навсегда. 2) Тишина генератора: пассивная энергия отключена, затем +20% к пассивному производству навсегда. 3) Короткое замыкание: каждая формула должна содержать ровно две клетки, затем +20% к награде энергии за формулы навсегда. 4) Ограниченный набор: разрешены только цифры 0–3, затем +15% энергии за формулы из трёх и более клеток. 5) Длинный маршрут: каждая формула должна содержать минимум четыре клетки, затем +15% к награде множителями за престиж. 6) Перегрузка: только 45 секунд и −25% энергии за формулы, затем +20% к получению жетонов исследований. Первое прохождение каждого испытания также выдаёт жетоны исследований.",
            "ДОСТИЖЕНИЯ И НАСТРОЙКИ" to "Условия достижений скрыты, пока достижение не получено. В настройках можно изменить язык и формат чисел, сохранить прогресс или сбросить сохранение. Для сброса требуется пять последовательных нажатий."
        )

        sections.forEachIndexed { index, section ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(14), dp(16), dp(14))
                background = GradientDrawable().apply {
                    setColor(Color.rgb(27, 36, 82))
                    cornerRadius = dp(16).toFloat()
                    setStroke(dp(1), Color.rgb(67, 78, 128))
                }
            }
            val heading = TextView(this).apply {
                text = section.first
                setTextColor(Color.rgb(240, 56, 255))
                textSize = 13f
                setTypeface(typeface, Typeface.BOLD)
            }
            val body = TextView(this).apply {
                text = section.second
                setTextColor(Color.rgb(217, 221, 245))
                textSize = 13f
                setLineSpacing(dp(3).toFloat(), 1f)
                setPadding(0, dp(7), 0, 0)
            }
            card.addView(heading)
            card.addView(body)
            container.addView(
                card,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = dp(10)
                }
            )
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
