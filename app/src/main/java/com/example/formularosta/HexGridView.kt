package com.example.formularosta

import android.content.Context
import android.util.AttributeSet
import com.example.formularosta.presentation.widget.HexBoardView

/**
 * Совместимость с существующей XML-разметкой: имя пользовательского view
 * сохранено, чтобы не менять `res/layout/activity_main.xml`.
 */
class HexGridView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : HexBoardView(context, attrs, defStyleAttr)
