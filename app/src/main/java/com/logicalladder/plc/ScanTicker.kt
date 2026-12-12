package com.logicalladder.plc

/**
 * Wall-clock delta for a scan loop. The first sample is one nominal scan
 * so a loop that has only just started still advances timers.
 */
internal class ScanTicker {
    private var lastTickNanos = 0L

    fun deltaMs(): Long {
        val now = System.nanoTime()
        val delta = if (lastTickNanos == 0L) {
            50L
        } else {
            ((now - lastTickNanos) / 1_000_000L).coerceIn(1L, 200L)
        }
        lastTickNanos = now
        return delta
    }
}
