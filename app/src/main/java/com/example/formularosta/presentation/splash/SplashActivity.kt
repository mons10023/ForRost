package com.example.formularosta.presentation.splash

import android.animation.ObjectAnimator
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.ProgressBar
import android.widget.TextView
import com.example.formularosta.FormulaRostaApp
import com.example.formularosta.R
import com.example.formularosta.domain.repository.SettingsRepository
import com.example.formularosta.presentation.main.MainActivity

class SplashActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private val splashDelay = 2_800L

    private val settings: SettingsRepository by lazy {
        (application as FormulaRostaApp).container.settingsRepository
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)
        val en = settings.isEnglish()
        findViewById<TextView>(R.id.splashTitle).text = if (en) "FORMULA GROWTH" else "ФОРМУЛА РОСТА"
        findViewById<TextView>(R.id.splashLoadingText).text = if (en) "Loading your formula…" else "Загружаем твою формулу…"
        findViewById<TextView>(R.id.splashTipText).text = if (en) "TIP: Upgrades unlock new ways to build expressions." else "СОВЕТ: улучшения открывают новые способы составлять формулы."
        val progress = findViewById<ProgressBar>(R.id.splashProgress)
        ObjectAnimator.ofInt(progress, "progress", 0, 100).apply {
            duration = splashDelay
            start()
        }
        handler.postDelayed({
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }, splashDelay)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
