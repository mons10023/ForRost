package com.example.formularosta.presentation.widget

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import com.example.formularosta.domain.model.tree.TreeNode
import com.example.formularosta.domain.model.tree.TreeNodeShape
import com.example.formularosta.domain.model.tree.TreeNodeState

/** Рисует карту исследований: связи, узлы и подписи. */
class ResearchTreeRenderer {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    fun drawNodes(canvas: Canvas, nodes: List<TreeNode>, english: Boolean) {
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
            val stateLabel = when (node.state) {
                TreeNodeState.LOCKED -> if (english) "LOCKED" else "ЗАКРЫТО"
                TreeNodeState.AVAILABLE -> if (english) "AVAILABLE" else "ДОСТУПНО"
                TreeNodeState.PURCHASED -> if (english) "OWNED" else "КУПЛЕНО"
                TreeNodeState.MAXED -> if (english) "MAX" else "МАКС."
            }
            canvas.drawText(stateLabel, node.x, node.y + 137f, paint)
        }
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
}
