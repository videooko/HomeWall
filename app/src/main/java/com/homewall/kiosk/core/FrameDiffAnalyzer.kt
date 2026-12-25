package com.homewall.kiosk.core

import kotlin.math.abs

/**
 * Pure JVM-testable luminance frame-difference motion analyzer.
 * Designed for low CPU overhead on older tablets (e.g. Snapdragon 425).
 */
class FrameDiffAnalyzer(
    private val sampleStep: Int = 4,
    private val changedPixelFractionThreshold: Double = 0.06
) {
    private var previousFrame: ByteArray? = null

    fun reset() {
        previousFrame = null
    }

    /**
     * Analyzes a grayscale (Y-plane) frame and returns true if motion is detected.
     *
     * @param frame luminance bytes (0..255 unsigned)
     * @param sensitivity 1 (least sensitive) to 100 (most sensitive)
     */
    fun analyze(frame: ByteArray, sensitivity: Int): Boolean {
        if (frame.isEmpty()) return false
        val prev = previousFrame
        previousFrame = frame.copyOf()
        if (prev == null || prev.size != frame.size) return false

        val clamped = sensitivity.coerceIn(1, 100)
        // Maps sensitivity 1..100 -> pixel luminance delta threshold 55..8
        val pixelDeltaThreshold = 55 - ((clamped - 1) * 47.0 / 99.0)
        // Maps sensitivity 1..100 -> mean frame diff threshold 24..3
        val meanDiffThreshold = 24.0 - ((clamped - 1) * 21.0 / 99.0)

        var sampledCount = 0
        var changedCount = 0
        var totalDiff = 0L

        val step = sampleStep.coerceAtLeast(1)
        var i = 0
        while (i < frame.size) {
            val cur = frame[i].toInt() and 0xFF
            val old = prev[i].toInt() and 0xFF
            val diff = abs(cur - old)
            totalDiff += diff
            if (diff >= pixelDeltaThreshold) {
                changedCount++
            }
            sampledCount++
            i += step
        }

        if (sampledCount == 0) return false
        val meanDiff = totalDiff.toDouble() / sampledCount
        val changedFraction = changedCount.toDouble() / sampledCount
        return changedFraction >= changedPixelFractionThreshold && meanDiff >= meanDiffThreshold
    }
}
