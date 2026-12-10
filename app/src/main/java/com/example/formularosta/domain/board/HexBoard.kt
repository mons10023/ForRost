package com.example.formularosta.domain.board

import com.example.formularosta.domain.model.HexCell
import kotlin.random.Random

/** Модель аксиальной шестиугольной сетки и сохранение её текущих значений. */
object HexBoard {
    const val MIN_RADIUS = 1
    const val MAX_RADIUS = 3

    fun positions(radius: Int): List<Pair<Int, Int>> {
        val safeRadius = radius.coerceIn(MIN_RADIUS, MAX_RADIUS)
        val result = mutableListOf<Pair<Int, Int>>()
        for (q in -safeRadius..safeRadius) {
            for (r in -safeRadius..safeRadius) {
                if (maxOf(kotlin.math.abs(q), kotlin.math.abs(r), kotlin.math.abs(q + r)) <= safeRadius) {
                    result += q to r
                }
            }
        }
        return result.sortedWith(compareBy<Pair<Int, Int>> { it.second }.thenBy { it.first })
    }

    fun createNew(radius: Int, maxDigit: Int): MutableList<HexCell> {
        val safeRadius = radius.coerceIn(MIN_RADIUS, MAX_RADIUS)
        val safeMaxDigit = maxDigit.coerceIn(1, 9)
        val result = positions(safeRadius).map { (q, r) ->
            HexCell(q, r, Random.nextInt(0, safeMaxDigit + 1))
        }.toMutableList()

        // Стартовый маршрут из трёх соседних клеток: 1 -> 0 -> 1.
        // Игрок сразу может собрать 1-0=1 или 1-0-1=0.
        if (safeRadius == MIN_RADIUS && safeMaxDigit == 1) {
            result.indices.forEach { index ->
                val cell = result[index]
                when (cell.q to cell.r) {
                    (-1 to 0) -> result[index] = cell.copy(value = 1)
                    (0 to 0) -> result[index] = cell.copy(value = 0)
                    (1 to 0) -> result[index] = cell.copy(value = 1)
                }
            }
        }
        return result
    }

    fun mergeWithBoard(
        radius: Int,
        maxDigit: Int,
        existing: List<HexCell>
    ): MutableList<HexCell> {
        val oldByPosition = existing.associateBy { it.q to it.r }
        return positions(radius).map { (q, r) ->
            oldByPosition[q to r]?.let { old ->
                old.copy(value = old.value.coerceIn(0, maxDigit.coerceIn(1, 9)))
            } ?: HexCell(q, r, Random.nextInt(0, maxDigit.coerceIn(1, 9) + 1))
        }.toMutableList()
    }

    fun areAdjacent(first: HexCell, second: HexCell): Boolean {
        val dq = first.q - second.q
        val dr = first.r - second.r
        return maxOf(kotlin.math.abs(dq), kotlin.math.abs(dr), kotlin.math.abs(dq + dr)) == 1
    }

    fun encode(cells: List<HexCell>): String = cells.joinToString(";") {
        "${it.q},${it.r},${it.value}"
    }

    fun decode(encoded: String?): MutableList<HexCell> {
        if (encoded.isNullOrBlank()) return mutableListOf()
        return encoded.split(';').mapNotNull { item ->
            val parts = item.split(',')
            if (parts.size != 3) return@mapNotNull null
            val q = parts[0].toIntOrNull() ?: return@mapNotNull null
            val r = parts[1].toIntOrNull() ?: return@mapNotNull null
            val value = parts[2].toIntOrNull() ?: return@mapNotNull null
            if (value !in 0..9) return@mapNotNull null
            HexCell(q, r, value)
        }.toMutableList()
    }
}
