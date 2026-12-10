package com.example.formularosta.presentation.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import com.example.formularosta.domain.model.tree.TreeNode
import kotlin.math.hypot

/** Двухмерное дерево исследований: свободное перемещение по X/Y и масштабирование жестом. */
class ResearchTreeView(
    context: Context,
    private val isEnglishProvider: () -> Boolean = { false }
) : View(context) {

    var onNodeClick: ((String) -> Unit)? = null
    private val renderer = ResearchTreeRenderer()
    private var nodes: List<TreeNode> = emptyList()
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
        renderer.drawNodes(canvas, nodes, isEnglishProvider())
        canvas.restoreToCount(save)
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
