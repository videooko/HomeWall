package com.homewall.kiosk

import com.homewall.kiosk.core.FrameDiffAnalyzer
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FrameDiffAnalyzerTest {

    @Test
    fun firstFrameNeverTriggersMotion() {
        val analyzer = FrameDiffAnalyzer()
        val frame = ByteArray(1024) { 100 }
        assertFalse(analyzer.analyze(frame, sensitivity = 80))
    }

    @Test
    fun identicalFramesDoNotTriggerMotion() {
        val analyzer = FrameDiffAnalyzer()
        val frame = ByteArray(1024) { 80 }
        assertFalse(analyzer.analyze(frame, sensitivity = 90))
        assertFalse(analyzer.analyze(frame, sensitivity = 90))
    }

    @Test
    fun largeLuminanceChangeTriggersMotion() {
        val analyzer = FrameDiffAnalyzer()
        val frameA = ByteArray(1024) { 30 }
        val frameB = ByteArray(1024) { 140.toByte() }
        assertFalse(analyzer.analyze(frameA, sensitivity = 70))
        assertTrue(analyzer.analyze(frameB, sensitivity = 70))
    }

    @Test
    fun subtleChangeRespectsSensitivity() {
        val frameA = ByteArray(1024) { 100 }
        val frameB = ByteArray(1024) { 112 }

        val lowSens = FrameDiffAnalyzer()
        lowSens.analyze(frameA, sensitivity = 10)
        assertFalse(lowSens.analyze(frameB, sensitivity = 10))

        val highSens = FrameDiffAnalyzer()
        highSens.analyze(frameA, sensitivity = 95)
        assertTrue(highSens.analyze(frameB, sensitivity = 95))
    }

    @Test
    fun emptyOrMismatchedFramesReturnFalse() {
        val analyzer = FrameDiffAnalyzer()
        assertFalse(analyzer.analyze(ByteArray(0), sensitivity = 80))
        assertFalse(analyzer.analyze(ByteArray(512) { 50 }, sensitivity = 80))
        assertFalse(analyzer.analyze(ByteArray(1024) { 200.toByte() }, sensitivity = 80))
    }

    @Test
    fun resetClearsBaselineAfterLightingChange() {
        val analyzer = FrameDiffAnalyzer()
        val brightScreen = ByteArray(1024) { 200.toByte() }
        val darkRoom = ByteArray(1024) { 20 }
        val personWalksBy = ByteArray(1024) { 120 }

        assertFalse(analyzer.analyze(brightScreen, sensitivity = 70))
        // Simulate screen turning off: reset clears bright baseline
        analyzer.reset()
        assertFalse(analyzer.analyze(darkRoom, sensitivity = 70))
        // Real motion after new baseline should still trigger
        assertTrue(analyzer.analyze(personWalksBy, sensitivity = 70))
    }
}
