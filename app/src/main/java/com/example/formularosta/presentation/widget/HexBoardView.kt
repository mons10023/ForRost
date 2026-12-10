package com.example.formularosta.presentation.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.example.formularosta.domain.model.HexCell
import com.example.formularosta.domain.model.MathOperation
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sqrt

/** Шестиугольное поле с выбором пути и математическими знаками между клетками. */
open class HexBoardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var onCellClick: ((Int) -> Unit)? = null

    private val renderer = HexBoardRenderer()

    private var cells: List<HexCell> = emptyList()
    private var selectedPath: List<Int> = emptyList()
    private var selectedOperations: List<MathOperation> = emptyList()

    private var centers: List<BoardPoint> = emptyList()

    /** Unit used for spacing. Hexagons are deliberately separated to leave room for signs. */
    private var unitSize = 0f
    private var hexRadius = 0f

    init {
        setWillNotDraw(false)
        isClickable = true
        isFocusable = true
        // The parent card provides the background. The board itself stays transparent.
        setBackgroundColor(Color.TRANSPARENT)
    }

    fun setBoard(
        newCells: List<HexCell>,
        path: List<Int>,
        operations: List<MathOperation>
    ) {
        cells = newCells.toList()
        selectedPath = path.toList()
        selectedOperations = operations.toList()
        calculateCenters()
        contentDescription = "Поле из ${cells.size} шестиугольных клеток"
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        calculateCenters()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (cells.isEmpty() || width <= 0 || height <= 0) return
        if (centers.size != cells.size) calculateCenters()
        if (centers.size != cells.size) return

        renderer.draw(canvas, cells, selectedPath, selectedOperations, centers, unitSize, hexRadius)
    }

    /** Centers are spaced farther apart than a tightly packed honeycomb. */
    private fun calculateCenters() {
        if (cells.isEmpty() || width <= 0 || height <= 0) {
            centers = emptyList()
            return
        }

        val spacing = 1.15f
        val radiusRatio = 0.76f
        val raw = cells.map { cell ->
            val x = sqrt(3.0).toFloat() * (cell.q + cell.r / 2f) * spacing
            val y = 1.5f * cell.r * spacing
            BoardPoint(x, y)
        }

        val minX = raw.minOf { it.x }
        val maxX = raw.maxOf { it.x }
        val minY = raw.minOf { it.y }
        val maxY = raw.maxOf { it.y }

        val availableWidth = (maxX - minX + 2f * radiusRatio).coerceAtLeast(1f)
        val availableHeight = (maxY - minY + 2f * radiusRatio).coerceAtLeast(1f)
        unitSize = min(width / availableWidth, height / availableHeight) * 0.94f
        hexRadius = unitSize * radiusRatio

        val midX = (minX + maxX) / 2f
        val midY = (minY + maxY) / 2f
        centers = raw.map { point ->
            BoardPoint(
                width / 2f + (point.x - midX) * unitSize,
                height / 2f + (point.y - midY) * unitSize
            )
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> return true
            MotionEvent.ACTION_UP -> {
                if (centers.size != cells.size) calculateCenters()
                val hit = centers.mapIndexedNotNull { index, center ->
                    val distance = hypot(
                        (event.x - center.x).toDouble(),
                        (event.y - center.y).toDouble()
                    )
                    if (distance <= hexRadius * 1.08f) index to distance else null
                }.minByOrNull { it.second }

                hit?.let { onCellClick?.invoke(it.first) }
                performClick()
                return true
            }
            MotionEvent.ACTION_CANCEL -> return true
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}
