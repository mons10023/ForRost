package com.example.formularosta.presentation.widget

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.example.formularosta.domain.model.HexCell
import com.example.formularosta.domain.model.MathOperation
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

internal data class BoardPoint(val x: Float, val y: Float)

/**
 * Рисует шестиугольное поле. Порядок намеренный:
 * 1. заливки клеток;
 * 2. линии связей и бейджи операций в промежутках;
 * 3. обводки клеток;
 * 4. цифры и номера выбора последними, чтобы их не перекрывали соседние клетки.
 */
internal class HexBoardRenderer {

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

    fun draw(
        canvas: Canvas,
        cells: List<HexCell>,
        selectedPath: List<Int>,
        selectedOperations: List<MathOperation>,
        centers: List<BoardPoint>,
        unitSize: Float,
        hexRadius: Float
    ) {
        drawCellFills(canvas, cells, selectedPath, centers, unitSize, hexRadius)
        drawConnectionLines(canvas, selectedPath, centers, unitSize, hexRadius)
        drawOperatorBadges(canvas, selectedPath, selectedOperations, centers, unitSize)
        drawCellOutlines(canvas, cells, selectedPath, centers, unitSize, hexRadius)
        drawCellNumbers(canvas, cells, selectedPath, centers, unitSize, hexRadius)
    }

    private fun drawCellFills(
        canvas: Canvas,
        cells: List<HexCell>,
        selectedPath: List<Int>,
        centers: List<BoardPoint>,
        unitSize: Float,
        hexRadius: Float
    ) {
        cells.forEachIndexed { index, _ ->
            val center = centers[index]
            val selectedPosition = selectedPath.indexOf(index)
            val isSelected = selectedPosition >= 0
            val isLast = selectedPath.lastOrNull() == index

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

    private fun drawConnectionLines(
        canvas: Canvas,
        selectedPath: List<Int>,
        centers: List<BoardPoint>,
        unitSize: Float,
        hexRadius: Float
    ) {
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
            val edgeDistance = distanceToHexEdge(angle, hexRadius)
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

    private fun drawOperatorBadges(
        canvas: Canvas,
        selectedPath: List<Int>,
        selectedOperations: List<MathOperation>,
        centers: List<BoardPoint>,
        unitSize: Float
    ) {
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

    private fun drawCellOutlines(
        canvas: Canvas,
        cells: List<HexCell>,
        selectedPath: List<Int>,
        centers: List<BoardPoint>,
        unitSize: Float,
        hexRadius: Float
    ) {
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

    private fun drawCellNumbers(
        canvas: Canvas,
        cells: List<HexCell>,
        selectedPath: List<Int>,
        centers: List<BoardPoint>,
        unitSize: Float,
        hexRadius: Float
    ) {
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

    private fun distanceToHexEdge(directionAngle: Float, hexRadius: Float): Float {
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
}
