package com.example.formularosta

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** Mathematical operations drawn on the links between neighbouring hexagons. */
enum class MathOperation(val symbol: String, val token: Char) {
    SUBTRACT("−", '-'),
    ADD("+", '+'),
    MULTIPLY("×", '*'),
    DIVIDE("÷", '/'),
    POWER("^", '^'),
    ROOT("√", '√')
}

/**
 * Hexagonal puzzle board.
 *
 * Drawing order is intentional:
 * 1. tile fills;
 * 2. connection lines and operator badges in the gaps;
 * 3. tile outlines;
 * 4. digit labels and selection indices last, so they can never be covered
 *    by a neighbouring tile or by a connection.
 */
class HexGridView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var onCellClick: ((Int) -> Unit)? = null

    private var cells: List<HexCell> = emptyList()
    private var selectedPath: List<Int> = emptyList()
    private var selectedOperations: List<MathOperation> = emptyList()

    private data class Point(val x: Float, val y: Float)
    private var centers: List<Point> = emptyList()

    /** Unit used for spacing. Hexagons are deliberately separated to leave room for signs. */
    private var unitSize = 0f
    private var hexRadius = 0f

    private val cellFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val cellOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
    }
    private val connectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val operatorFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val operatorOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val numberOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(20, 27, 65)
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(
            "sans-serif-medium",
            android.graphics.Typeface.BOLD
        )
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
    }
    private val numberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(
            "sans-serif-medium",
            android.graphics.Typeface.BOLD
        )
        style = Paint.Style.FILL
    }
    private val operatorTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(
            "sans-serif",
            android.graphics.Typeface.BOLD
        )
    }
    private val orderBadgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(240, 56, 255)
        style = Paint.Style.FILL
    }
    private val orderTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.DEFAULT_BOLD
    }

    private val bounds = RectF()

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

        drawCellFills(canvas)
        drawConnectionLines(canvas)
        drawOperatorBadges(canvas)
        drawCellOutlines(canvas)
        drawCellNumbers(canvas)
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
            Point(x, y)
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
            Point(
                width / 2f + (point.x - midX) * unitSize,
                height / 2f + (point.y - midY) * unitSize
            )
        }
    }

    private fun drawCellFills(canvas: Canvas) {
        cells.forEachIndexed { index, _ ->
            val center = centers[index]
            val selectedPosition = selectedPath.indexOf(index)
            val isSelected = selectedPosition >= 0
            val isLast = selectedPath.lastOrNull() == index

            // A soft outer glow is drawn only for selected cells.
            if (isSelected) {
                cellOutlinePaint.color = Color.argb(75, 240, 56, 255)
                cellOutlinePaint.strokeWidth = unitSize * 0.30f
                drawHexagon(canvas, center.x, center.y, hexRadius * 1.015f, cellOutlinePaint, Paint.Style.STROKE)
            }

            cellFillPaint.color = when {
                isLast -> Color.rgb(75, 43, 111)
                isSelected -> Color.rgb(48, 39, 91)
                else -> Color.rgb(35, 47, 91)
            }
            drawHexagon(canvas, center.x, center.y, hexRadius, cellFillPaint, Paint.Style.FILL)
        }
    }

    /** Draw each link only through the open gap, not over the number tiles. */
    private fun drawConnectionLines(canvas: Canvas) {
        if (selectedPath.size < 2) return

        for (pathIndex in 0 until selectedPath.lastIndex) {
            val firstIndex = selectedPath[pathIndex]
            val secondIndex = selectedPath[pathIndex + 1]
            if (firstIndex !in centers.indices || secondIndex !in centers.indices) continue

            val first = centers[firstIndex]
            val second = centers[secondIndex]
            val dx = second.x - first.x
            val dy = second.y - first.y
            val distance = hypot(dx.toDouble(), dy.toDouble()).toFloat()
            if (distance <= 0f) continue

            val directionX = dx / distance
            val directionY = dy / distance
            val angle = atan2(dy, dx)
            val edgeDistance = distanceToHexEdge(angle)
            val startX = first.x + directionX * edgeDistance
            val startY = first.y + directionY * edgeDistance
            val endX = second.x - directionX * edgeDistance
            val endY = second.y - directionY * edgeDistance

            connectionPaint.color = Color.argb(110, 240, 56, 255)
            connectionPaint.strokeWidth = unitSize * 0.17f
            canvas.drawLine(startX, startY, endX, endY, connectionPaint)

            connectionPaint.color = Color.rgb(240, 56, 255)
            connectionPaint.strokeWidth = max(2f, unitSize * 0.055f)
            canvas.drawLine(startX, startY, endX, endY, connectionPaint)
        }
    }

    /** Put mathematical signs in the gap between cells, above the connector line. */
    private fun drawOperatorBadges(canvas: Canvas) {
        if (selectedPath.size < 2) return

        for (pathIndex in 0 until selectedPath.lastIndex) {
            val firstIndex = selectedPath[pathIndex]
            val secondIndex = selectedPath[pathIndex + 1]
            val operation = selectedOperations.getOrNull(pathIndex) ?: continue
            if (firstIndex !in centers.indices || secondIndex !in centers.indices) continue

            val first = centers[firstIndex]
            val second = centers[secondIndex]
            val midX = (first.x + second.x) / 2f
            val midY = (first.y + second.y) / 2f
            val badgeWidth = unitSize * 0.58f
            val badgeHeight = unitSize * 0.58f

            bounds.set(
                midX - badgeWidth / 2f,
                midY - badgeHeight / 2f,
                midX + badgeWidth / 2f,
                midY + badgeHeight / 2f
            )
            operatorFillPaint.color = Color.rgb(20, 27, 65)
            canvas.drawRoundRect(bounds, badgeHeight / 2f, badgeHeight / 2f, operatorFillPaint)

            operatorOutlinePaint.color = Color.rgb(240, 56, 255)
            operatorOutlinePaint.strokeWidth = max(1.5f, unitSize * 0.045f)
            canvas.drawRoundRect(bounds, badgeHeight / 2f, badgeHeight / 2f, operatorOutlinePaint)

            operatorTextPaint.textSize = unitSize * 0.39f
            drawCenteredText(canvas, operation.symbol, midX, midY, operatorTextPaint)
        }
    }

    private fun drawCellOutlines(canvas: Canvas) {
        cells.forEachIndexed { index, _ ->
            val center = centers[index]
            val selectedPosition = selectedPath.indexOf(index)
            val isSelected = selectedPosition >= 0
            val isLast = selectedPath.lastOrNull() == index

            cellOutlinePaint.color = when {
                isLast -> Color.rgb(255, 150, 255)
                isSelected -> Color.rgb(240, 56, 255)
                else -> Color.rgb(104, 120, 183)
            }
            cellOutlinePaint.strokeWidth = if (isSelected) {
                max(2.5f, unitSize * 0.075f)
            } else {
                max(1.5f, unitSize * 0.045f)
            }
            drawHexagon(canvas, center.x, center.y, hexRadius, cellOutlinePaint, Paint.Style.STROKE)
        }
    }

    /** Digits are a separate final drawing pass and are always on top of every tile. */
    private fun drawCellNumbers(canvas: Canvas) {
        cells.forEachIndexed { index, cell ->
            val center = centers[index]
            val number = cell.value.toString()
            val selectedPosition = selectedPath.indexOf(index)

            numberOutlinePaint.textSize = unitSize * 0.72f
            numberOutlinePaint.strokeWidth = max(2f, unitSize * 0.075f)
            val numberWidth = numberOutlinePaint.measureText(number)
            val maxNumberWidth = hexRadius * 1.42f
            if (numberWidth > maxNumberWidth && numberWidth > 0f) {
                val scale = maxNumberWidth / numberWidth
                numberOutlinePaint.textSize *= scale
            }

            numberPaint.textSize = numberOutlinePaint.textSize
            drawCenteredText(canvas, number, center.x, center.y, numberOutlinePaint)
            drawCenteredText(canvas, number, center.x, center.y, numberPaint)

            if (selectedPosition >= 0) {
                val badgeRadius = unitSize * 0.15f
                val badgeX = center.x + hexRadius * 0.66f
                val badgeY = center.y - hexRadius * 0.62f
                canvas.drawCircle(badgeX, badgeY, badgeRadius, orderBadgePaint)
                orderTextPaint.textSize = unitSize * 0.18f
                drawCenteredText(
                    canvas,
                    (selectedPosition + 1).toString(),
                    badgeX,
                    badgeY,
                    orderTextPaint
                )
            }
        }
    }

    /** Distance from the center to the polygon edge in a particular direction. */
    private fun distanceToHexEdge(directionAngle: Float): Float {
        val apothem = hexRadius * (sqrt(3f) / 2f)
        var maximumProjection = 0f
        for (side in 0 until 6) {
            val normal = side * (PI.toFloat() / 3f)
            maximumProjection = max(maximumProjection, cos(directionAngle - normal))
        }
        return if (maximumProjection > 0f) apothem / maximumProjection else apothem
    }

    private fun drawCenteredText(
        canvas: Canvas,
        text: String,
        centerX: Float,
        centerY: Float,
        paint: Paint
    ) {
        val baseline = centerY - (paint.ascent() + paint.descent()) / 2f
        canvas.drawText(text, centerX, baseline, paint)
    }

    private fun drawHexagon(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        radius: Float,
        paint: Paint,
        style: Paint.Style
    ) {
        val oldStyle = paint.style
        paint.style = style
        val path = Path()
        for (vertex in 0 until 6) {
            val angle = Math.toRadians(60.0 * vertex - 30.0)
            val x = centerX + radius * cos(angle).toFloat()
            val y = centerY + radius * sin(angle).toFloat()
            if (vertex == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        canvas.drawPath(path, paint)
        paint.style = oldStyle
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
