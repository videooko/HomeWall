package com.homewall.kiosk.core

/**
 * Thread-safe runtime state shared across UI, Foreground Service, HTTP server, and MQTT client.
 */
object KioskState {
    @Volatile var screenOn: Boolean = true
    @Volatile var isInScreensaver: Boolean = false
    @Volatile var kioskLocked: Boolean = false
    @Volatile var maintenanceMode: Boolean = false
    @Volatile var currentPage: String = ""
    @Volatile var foregroundApp: String = "com.homewall.kiosk"
    @Volatile var lastMotionTimestamp: Long = 0L
    @Volatile var motionActive: Boolean = false
    @Volatile var motionSuppressUntilMs: Long = 0L
    @Volatile var lastInteractionTimestamp: Long = System.currentTimeMillis()
    @Volatile var batteryLevel: Int = 100
    @Volatile var batteryPlugged: Boolean = false
    @Volatile var batteryTemperature: Double = 25.0
    @Volatile var batteryVoltageMv: Int = 0
    @Volatile var hasLightSensor: Boolean = false
    @Volatile var ambientLightLux: Float = 0f
    @Volatile var hasProximitySensor: Boolean = false
    @Volatile var proximityNear: Boolean = false
    @Volatile var lastCamshotJpeg: ByteArray? = null
    @Volatile var mqttConnected: Boolean = false

    fun touch() {
        lastInteractionTimestamp = System.currentTimeMillis()
    }

    fun suppressMotionFor(durationMs: Long) {
        val until = System.currentTimeMillis() + durationMs.coerceAtLeast(0L)
        if (until > motionSuppressUntilMs) {
            motionSuppressUntilMs = until
        }
    }
}
