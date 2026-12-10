package com.example.formularosta.presentation.legacy

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.example.formularosta.presentation.tree.TreeActivity

/**
 * Совместимость со старыми переходами: прежний экран улучшений
 * теперь перенаправляет игрока в общее дерево исследований.
 */
class UpgradesActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startActivity(Intent(this, TreeActivity::class.java))
        finish()
    }
}
