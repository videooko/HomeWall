package com.homewall.kiosk.core

/**
 * Lightweight command bus bridging REST/MQTT background threads with MainActivity & Service.
 */
object KioskBus {

    interface UiActions {
        fun loadUrl(url: String)
        fun loadStartUrl()
        fun reloadPage()
        fun clearCache()
        fun screenOn()
        fun screenOff()
        fun startScreensaver()
        fun stopScreensaver()
        fun setBrightness(level: Int)
        fun restartApp()
        fun toForeground()
        fun toBackground()
        fun setKioskLocked(locked: Boolean)
        fun setMaintenanceMode(enabled: Boolean)
        fun applySettings()
    }

    interface ServiceActions {
        fun reloadConfig()
        fun speak(text: String, locale: String?, queue: Boolean): String
        fun stopSpeech()
        fun playSound(url: String, stream: Int?)
        fun stopSound()
        fun setAudioVolume(level: Int, stream: Int?)
        fun triggerMotion()
        fun publishStateNow()
        fun captureCamshot(): ByteArray?
    }

    @Volatile var ui: UiActions? = null
    @Volatile var service: ServiceActions? = null
}
