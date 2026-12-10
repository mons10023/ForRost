package com.example.formularosta.presentation.achievements

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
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
import com.example.formularosta.domain.catalog.AchievementCatalog
import com.example.formularosta.domain.repository.AchievementsRepository
import com.example.formularosta.domain.repository.SettingsRepository

class AchievementsActivity : Activity() {
    private lateinit var container: LinearLayout
    private lateinit var countText: TextView

    private val settings: SettingsRepository by lazy {
        (application as FormulaRostaApp).container.settingsRepository
    }
    private val achievements: AchievementsRepository by lazy {
        (application as FormulaRostaApp).container.achievementsRepository
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_achievements)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.achievementsRoot)) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        container = findViewById(R.id.achievementsContainer)
        countText = findViewById(R.id.achievementsCountText)
        findViewById<Button>(R.id.achievementsBackButton).setOnClickListener { finish() }
        refresh()
    }

    override fun onResume() {
        super.onResume()
        if (::container.isInitialized) refresh()
    }

    private fun refresh() {
        val en = settings.isEnglish()
        val unlocked = achievements.unlocked()
        countText.text = if (en) {
            "Unlocked: ${unlocked.size} / ${AchievementCatalog.all.size}"
        } else {
            "Получено: ${unlocked.size} из ${AchievementCatalog.all.size}"
        }
        findViewById<TextView>(R.id.achievementsTitle).text = if (en) "ACHIEVEMENTS" else "ДОСТИЖЕНИЯ"
        findViewById<Button>(R.id.achievementsBackButton).text = if (en) "BACK TO GAME" else "НАЗАД К ИГРЕ"
        container.removeAllViews()

        AchievementCatalog.all.forEach { achievement ->
            val isUnlocked = achievement.id in unlocked
            val title = if (en) achievement.titleEn else achievement.titleRu
            val stage = if (en) achievement.stageEn else achievement.stageRu
            val status = when {
                isUnlocked && en -> "UNLOCKED · BUFF ACTIVE"
                isUnlocked -> "ПОЛУЧЕНО · БОНУС АКТИВЕН"
                en -> "LOCKED · CONDITION HIDDEN"
                else -> "ЗАКРЫТО · УСЛОВИЕ СКРЫТО"
            }
            val card = TextView(this).apply {
                text = "${achievement.emoji}  $title\n$stage  ·  $status"
                setTextColor(Color.WHITE)
                textSize = 14f
                setLineSpacing(dp(3).toFloat(), 1f)
                setPadding(dp(16), dp(14), dp(16), dp(14))
                background = GradientDrawable().apply {
                    setColor(Color.rgb(27, 36, 82))
                    cornerRadius = dp(16).toFloat()
                    setStroke(
                        dp(1),
                        if (isUnlocked) Color.rgb(84, 221, 163) else Color.rgb(83, 91, 145)
                    )
                }
                isClickable = true
                isFocusable = true
                setOnClickListener { showRewardDialog(achievement.id) }
            }
            container.addView(
                card,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(10) }
            )
        }
    }

    private fun showRewardDialog(id: String) {
        val achievement = AchievementCatalog.find(id) ?: return
        val en = settings.isEnglish()
        val isUnlocked = id in achievements.unlocked()
        val title = if (en) achievement.titleEn else achievement.titleRu
        val stage = if (en) achievement.stageEn else achievement.stageRu
        val reward = if (en) achievement.rewardEn else achievement.rewardRu
        val message = buildString {
            append(if (en) "Stage: " else "Этап: ")
            append(stage)
            append("\n\n")
            append(if (en) "Reward:" else "Награда:")
            append("\n")
            append(reward)
            append("\n\n")
            append(
                when {
                    isUnlocked && en -> "This permanent buff is already active. The unlock condition remains hidden."
                    isUnlocked -> "Этот постоянный бонус уже действует. Условие получения остаётся скрытым."
                    en -> "This permanent buff will activate after the achievement is earned. The unlock condition is hidden."
                    else -> "Этот постоянный бонус активируется после получения достижения. Условие получения скрыто."
                }
            )
        }

        AlertDialog.Builder(this)
            .setTitle("${achievement.emoji} $title")
            .setMessage(message)
            .setPositiveButton(if (en) "CLOSE" else "ЗАКРЫТЬ", null)
            .show()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
