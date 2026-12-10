package com.example.formularosta.presentation.tree.content

import com.example.formularosta.presentation.tree.TreeContentHost

/** Ветвь «Деление» пока только для предпросмотра. */
internal class DivisionTreeContent(private val host: TreeContentHost) {

    fun showNode() {
        host.showInfo(
            if (host.isEnglish()) {
                "The Division branch is reserved for a future update. The operation and all research nodes are currently locked."
            } else {
                "Ветка «Деление» будет добавлена в одном из следующих обновлений. Операция ÷ и все исследования пока закрыты."
            }
        )
    }
}
