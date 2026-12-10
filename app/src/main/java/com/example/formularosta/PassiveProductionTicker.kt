package com.example.formularosta

import android.content.Context
import android.os.Handler
import android.os.Looper
import java.math.BigDecimal

/**
 * Обновляет пассивные генераторы, пока соответствующий экран находится на переднем плане.
 * При уходе с экрана накопленное сохраняется; после закрытия приложения доход
 * рассчитывается через GameStorage.applyOfflineProgress при следующем запуске.
 */
class PassiveProductionTicker(
    context: Context,
    private val currentGame: () -> GameState,
    private val onProductionUpdated: () -> Unit
) {
    private val appContext = context.applicationContext
    private val handler = Handler(Looper.getMainLooper())
    private var lastTickTime = 0L
    private var running = false

    private val tick = object : Runnable {
        override fun run() {
            if (!running) return

            val now = System.currentTimeMillis()
            if (lastTickTime == 0L) lastTickTime = now

            val elapsedSeconds = ((now - lastTickTime) / 1_000L).coerceAtLeast(0L)
            if (elapsedSeconds > 0L) {
                val game = currentGame()
                val seconds = BigDecimal.valueOf(elapsedSeconds)
                val passiveRate = if (AppSettings.activeMultiplicationTrialId(appContext) == 1) {
                    0L
                } else {
                    game.passiveIncomePerSecond
                }
                val energyGain = BigDecimal.valueOf(passiveRate).multiply(seconds)
                val multiplierGain = game.multipliersPerSecond.multiply(seconds)

                if (energyGain > BigDecimal.ZERO) game.addEnergy(energyGain)
                if (multiplierGain > BigDecimal.ZERO) game.addMultipliers(multiplierGain)

                // Сдвигаем локальную отметку даже при нулевой скорости,
                // чтобы покупка генератора не начисляла доход задним числом.
                lastTickTime += elapsedSeconds * 1_000L

                if (energyGain > BigDecimal.ZERO || multiplierGain > BigDecimal.ZERO) {
                    GameStorage.save(appContext, game)
                    onProductionUpdated()
                }
            }

            handler.postDelayed(this, TICK_INTERVAL_MS)
        }
    }

    fun start() {
        if (running) return
        running = true
        lastTickTime = System.currentTimeMillis()
        handler.removeCallbacks(tick)
        handler.postDelayed(tick, TICK_INTERVAL_MS)
    }

    fun stop(saveProgress: Boolean = true) {
        if (!running) return
        running = false
        handler.removeCallbacks(tick)
        if (saveProgress) GameStorage.save(appContext, currentGame())
    }

    companion object {
        private const val TICK_INTERVAL_MS = 1_000L
    }
}
