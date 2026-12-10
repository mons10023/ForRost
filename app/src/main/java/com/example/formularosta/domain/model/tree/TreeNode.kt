package com.example.formularosta.domain.model.tree

data class TreeNode(
    val id: String,
    val title: String,
    val x: Float,
    val y: Float,
    val shape: TreeNodeShape,
    val state: TreeNodeState,
    val detail: String,
    /** ARGB-цвет акцента по умолчанию совпадает с прежним Color.rgb(240, 56, 255). */
    val accentColor: Int = 0xFFF038FF.toInt(),
    /** Узлы, которые должны быть открыты до покупки этой ноды. */
    val parentIds: List<String> = emptyList()
)
