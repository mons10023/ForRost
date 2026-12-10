package com.example.formularosta.domain.model

import java.math.BigDecimal

/** Результат начисления ресурсов за время, когда экран игры не был активен. */
data class OfflineProductionResult(
    val elapsedSeconds: Long = 0L,
    val energyGained: BigDecimal = BigDecimal.ZERO,
    val multipliersGained: BigDecimal = BigDecimal.ZERO
)
