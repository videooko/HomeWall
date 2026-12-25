package com.homewall.kiosk

import com.homewall.kiosk.core.HaKioskInjector
import org.junit.Assert.assertTrue
import org.junit.Test

class HaKioskInjectorTest {

    @Test
    fun hideTrueEnablesInjectionAndTimer() {
        val script = HaKioskInjector.buildInjectionScript(hide = true)
        assertTrue(script.contains("window.__homewallHideHa = true;"))
        assertTrue(script.contains("homewall-ha-style"))
        assertTrue(script.contains("HA-PANEL-LOVELACE"))
        assertTrue(script.contains("hui-root"))
        assertTrue(script.contains("ha-sidebar"))
        assertTrue(script.contains("setInterval"))
    }

    @Test
    fun hideFalseDisablesInjectionAndClearsTimer() {
        val script = HaKioskInjector.buildInjectionScript(hide = false)
        assertTrue(script.contains("window.__homewallHideHa = false;"))
        assertTrue(script.contains("clearInterval(window.__homewallHaTimer)"))
        assertTrue(script.contains("removeChild"))
    }
}
