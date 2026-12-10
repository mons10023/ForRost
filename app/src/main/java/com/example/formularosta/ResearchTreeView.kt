package com.example.formularosta

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import kotlin.math.hypot

enum class TreeNodeShape { HEXAGON, CIRCLE, DIAMOND, CORE }
enum class TreeNodeState { LOCKED, AVAILABLE, PURCHASED, MAXED }

data class TreeNode(
    val id: String,
    val title: String,
    val x: Float,
    val y: Float,
    val shape: TreeNodeShape,
    val state: TreeNodeState,
    val detail: String,
    val accentColor: Int = Color.rgb(240, 56, 255),
    /** Узлы, которые должны быть открыты до покупки этой ноды. */
    val parentIds: List<String> = emptyList()
)

/** Двухмерное дерево исследований: свободное перемещение по X/Y и масштабирование жестом. */
class ResearchTreeView(context: Context) : View(context) {
    var onNodeClick: ((String) -> Unit)? = null
    private var nodes: List<TreeNode> = emptyList()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var offsetX = 0f
    private var offsetY = 0f
    private var zoom = 0.78f
    private var lastX = 0f
    private var lastY = 0f
    private var downX = 0f
    private var downY = 0f
    private var moved = false

    private val scaleDetector = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            zoom = (zoom * detector.scaleFactor).coerceIn(0.42f, 1.65f)
            invalidate()
            return true
        }
    })

    fun setNodes(value: List<TreeNode>) {
        nodes = value
        invalidate()
    }

    fun resetView() {
        offsetX = 0f
        offsetY = 0f
        zoom = 0.78f
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.rgb(20, 27, 65))
        val save = canvas.save()
        canvas.translate(width / 2f + offsetX, height / 2f + offsetY)
        canvas.scale(zoom, zoom)

        // Связи рисуются под узлами и идут от реальных родителей,
        // а не от центрального узла ко всем элементам сразу.
        val nodesById = nodes.associateBy { it.id }
        paint.strokeWidth = 5f
        paint.style = Paint.Style.STROKE
        for (child in nodes) {
            for (parentId in child.parentIds) {
                val parent = nodesById[parentId] ?: continue
                paint.color = when {
                    child.state == TreeNodeState.LOCKED -> Color.rgb(68, 76, 110)
                    child.state == TreeNodeState.PURCHASED || child.state == TreeNodeState.MAXED -> Color.rgb(46, 145, 132)
                    else -> child.accentColor
                }
                canvas.drawLine(parent.x, parent.y, child.x, child.y, paint)
            }
        }
        paint.style = Paint.Style.FILL

        nodes.forEach { node ->
            val color = when {
                // The Multiplication root keeps its own gold identity even after purchase.
                node.shape == TreeNodeShape.CORE && node.state != TreeNodeState.LOCKED -> node.accentColor
                node.state == TreeNodeState.LOCKED -> Color.rgb(78, 84, 119)
                node.state == TreeNodeState.AVAILABLE -> node.accentColor
                node.state == TreeNodeState.PURCHASED -> Color.rgb(64, 210, 170)
                else -> Color.rgb(245, 196, 81)
            }
            paint.color = Color.argb(48, Color.red(color), Color.green(color), Color.blue(color))
            paint.style = Paint.Style.FILL
            drawShape(canvas, node, 76f, paint)
            paint.color = color
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = if (node.state == TreeNodeState.AVAILABLE) 7f else 5f
            drawShape(canvas, node, 76f, paint)
            paint.style = Paint.Style.FILL
            paint.color = Color.WHITE
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = 25f
            paint.isFakeBoldText = true
            val symbol = when (node.shape) {
                TreeNodeShape.HEXAGON -> "⬡"
                TreeNodeShape.CIRCLE -> "↻"
                TreeNodeShape.DIAMOND -> "◇"
                TreeNodeShape.CORE -> "✦"
            }
            canvas.drawText(symbol, node.x, node.y + 9f, paint)
            paint.textSize = 22f
            paint.isFakeBoldText = false
            canvas.drawText(node.title, node.x, node.y + 112f, paint)
            paint.textSize = 15f
            paint.color = Color.rgb(180, 190, 225)
            val english = context.getSharedPreferences("formula_growth_app_settings", Context.MODE_PRIVATE)
                .getString("language", "ru") == "en"
            val stateLabel = when (node.state) {
                TreeNodeState.LOCKED -> if (english) "LOCKED" else "ЗАКРЫТО"
                TreeNodeState.AVAILABLE -> if (english) "AVAILABLE" else "ДОСТУПНО"
                TreeNodeState.PURCHASED -> if (english) "OWNED" else "КУПЛЕНО"
                TreeNodeState.MAXED -> if (english) "MAX" else "МАКС."
            }
            canvas.drawText(stateLabel, node.x, node.y + 137f, paint)
        }
        canvas.restoreToCount(save)
    }

    private fun drawShape(canvas: Canvas, node: TreeNode, radius: Float, target: Paint) {
        when (node.shape) {
            TreeNodeShape.CIRCLE -> canvas.drawCircle(node.x, node.y, radius, target)
            TreeNodeShape.DIAMOND -> {
                val path = Path().apply {
                    moveTo(node.x, node.y - radius)
                    lineTo(node.x + radius, node.y)
                    lineTo(node.x, node.y + radius)
                    lineTo(node.x - radius, node.y)
                    close()
                }
                canvas.drawPath(path, target)
            }
            TreeNodeShape.HEXAGON -> {
                val path = Path()
                for (i in 0..5) {
                    val angle = Math.toRadians((60.0 * i - 30.0))
                    val x = node.x + (radius * kotlin.math.cos(angle)).toFloat()
                    val y = node.y + (radius * kotlin.math.sin(angle)).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                canvas.drawPath(path, target)
            }
            TreeNodeShape.CORE -> {
                // A many-pointed nucleus is used only by the Multiplication branch.
                // It gives that branch a distinct visual identity without changing
                // the standard meanings of circles, hexagons and diamonds.
                val path = Path()
                for (i in 0 until 12) {
                    val angle = Math.toRadians(-90.0 + i * 30.0)
                    val pointRadius = if (i % 2 == 0) radius else radius * 0.72f
                    val x = node.x + (pointRadius * kotlin.math.cos(angle)).toFloat()
                    val y = node.y + (pointRadius * kotlin.math.sin(angle)).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                canvas.drawPath(path, target)
                val oldStyle = target.style
                target.style = Paint.Style.STROKE
                target.strokeWidth = 3f
                canvas.drawCircle(node.x, node.y, radius * 0.48f, target)
                target.style = oldStyle
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastX = event.x
                lastY = event.y
                downX = event.x
                downY = event.y
                moved = false
                return true
            }
            MotionEvent.ACTION_POINTER_DOWN -> return true
            MotionEvent.ACTION_MOVE -> {
                if (event.pointerCount == 1 && !scaleDetector.isInProgress) {
                    val dx = event.x - lastX
                    val dy = event.y - lastY
                    if (hypot((event.x - downX).toDouble(), (event.y - downY).toDouble()) > 10.0) moved = true
                    offsetX += dx
                    offsetY += dy
                    invalidate()
                }
                lastX = event.x
                lastY = event.y
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (!moved && !scaleDetector.isInProgress) {
                    val x = (event.x - width / 2f - offsetX) / zoom
                    val y = (event.y - height / 2f - offsetY) / zoom
                    val hit = nodes.firstOrNull { hypot((x - it.x).toDouble(), (y - it.y).toDouble()) <= 90.0 }
                    hit?.let { onNodeClick?.invoke(it.id) }
                }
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
