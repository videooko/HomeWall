package com.homewall.kiosk.config

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import org.json.JSONObject
import java.util.UUID

class KioskPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    val deviceId: String
        get() {
            val existing = prefs.getString(KEY_DEVICE_ID, null)
            if (!existing.isNullOrBlank()) return existing
            val generated = UUID.randomUUID().toString().replace("-", "").take(16)
            prefs.edit().putString(KEY_DEVICE_ID, generated).apply()
            return generated
        }

    var startUrl: String
        get() = prefs.getString(KEY_START_URL, "") ?: ""
        set(value) = prefs.edit().putString(KEY_START_URL, value.trim()).apply()

    var deviceName: String
        get() = prefs.getString(KEY_DEVICE_NAME, "HomeWall ${Build.MODEL}") ?: "HomeWall ${Build.MODEL}"
        set(value) = prefs.edit().putString(KEY_DEVICE_NAME, value.trim().ifEmpty { "HomeWall ${Build.MODEL}" }).apply()

    var kioskMode: Boolean
        get() = prefs.getBoolean(KEY_KIOSK_MODE, false)
        set(value) = prefs.edit().putBoolean(KEY_KIOSK_MODE, value).apply()

    var kioskPin: String
        get() = prefs.getString(KEY_KIOSK_PIN, "1234") ?: "1234"
        set(value) = prefs.edit().putString(KEY_KIOSK_PIN, value.trim().ifEmpty { "1234" }).apply()

    var launchOnBoot: Boolean
        get() = prefs.getBoolean(KEY_LAUNCH_ON_BOOT, true)
        set(value) = prefs.edit().putBoolean(KEY_LAUNCH_ON_BOOT, value).apply()

    var keepScreenOn: Boolean
        get() = prefs.getBoolean(KEY_KEEP_SCREEN_ON, false)
        set(value) = prefs.edit().putBoolean(KEY_KEEP_SCREEN_ON, value).apply()

    var autoReloadOnReconnect: Boolean
        get() = prefs.getBoolean(KEY_AUTO_RELOAD_RECONNECT, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_RELOAD_RECONNECT, value).apply()

    var autoReloadIdleMinutes: Int
        get() = prefs.getInt(KEY_AUTO_RELOAD_IDLE_MIN, 0)
        set(value) = prefs.edit().putInt(KEY_AUTO_RELOAD_IDLE_MIN, value.coerceAtLeast(0)).apply()

    var hideHaHeader: Boolean
        get() = prefs.getBoolean(KEY_HIDE_HA_HEADER, false)
        set(value) = prefs.edit().putBoolean(KEY_HIDE_HA_HEADER, value).apply()

    var showBatteryOverlay: Boolean
        get() = prefs.getBoolean(KEY_SHOW_BATTERY_OVERLAY, true)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_BATTERY_OVERLAY, value).apply()

    var batteryOverlaySizeSp: Int
        get() = prefs.getInt(KEY_BATTERY_OVERLAY_SIZE_SP, 16)
        set(value) = prefs.edit().putInt(KEY_BATTERY_OVERLAY_SIZE_SP, value.coerceIn(12, 32)).apply()

    var batteryOverlayPosition: String
        get() = prefs.getString(KEY_BATTERY_OVERLAY_POS, "top_right") ?: "top_right"
        set(value) {
            val valid = when (value) {
                "top_right", "top_center", "bottom_right", "bottom_left" -> value
                else -> "top_right"
            }
            prefs.edit().putString(KEY_BATTERY_OVERLAY_POS, valid).apply()
        }

    var screenBrightness: Int
        get() = prefs.getInt(KEY_SCREEN_BRIGHTNESS, 180)
        set(value) = prefs.edit().putInt(KEY_SCREEN_BRIGHTNESS, value.coerceIn(0, 255)).apply()

    var screensaverBrightness: Int
        get() = prefs.getInt(KEY_SCREENSAVER_BRIGHTNESS, 10)
        set(value) = prefs.edit().putInt(KEY_SCREENSAVER_BRIGHTNESS, value.coerceIn(0, 255)).apply()

    var timeToScreensaverSec: Int
        get() = prefs.getInt(KEY_TIME_TO_SCREENSAVER_SEC, 0)
        set(value) = prefs.edit().putInt(KEY_TIME_TO_SCREENSAVER_SEC, value.coerceIn(0, 86400)).apply()

    var timeToScreenOffSec: Int
        get() = prefs.getInt(KEY_TIME_TO_SCREEN_OFF_SEC, 120)
        set(value) = prefs.edit().putInt(KEY_TIME_TO_SCREEN_OFF_SEC, value.coerceIn(0, 86400)).apply()

    var screensaverShowClock: Boolean
        get() = prefs.getBoolean(KEY_SCREENSAVER_SHOW_CLOCK, true)
        set(value) = prefs.edit().putBoolean(KEY_SCREENSAVER_SHOW_CLOCK, value).apply()

    var motionDetectionEnabled: Boolean
        get() = prefs.getBoolean(KEY_MOTION_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_MOTION_ENABLED, value).apply()

    var motionSensitivity: Int
        get() = prefs.getInt(KEY_MOTION_SENSITIVITY, 70)
        set(value) = prefs.edit().putInt(KEY_MOTION_SENSITIVITY, value.coerceIn(1, 100)).apply()

    var motionIntervalMs: Int
        get() = prefs.getInt(KEY_MOTION_INTERVAL_MS, 600)
        set(value) = prefs.edit().putInt(KEY_MOTION_INTERVAL_MS, value.coerceIn(200, 5000)).apply()

    var proximityWakeEnabled: Boolean
        get() = prefs.getBoolean(KEY_PROXIMITY_WAKE, true)
        set(value) = prefs.edit().putBoolean(KEY_PROXIMITY_WAKE, value).apply()

    var remoteAdminEnabled: Boolean
        get() = prefs.getBoolean(KEY_REMOTE_ADMIN_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_REMOTE_ADMIN_ENABLED, value).apply()

    var remoteAdminPort: Int
        get() = prefs.getInt(KEY_REMOTE_ADMIN_PORT, 2323)
        set(value) = prefs.edit().putInt(KEY_REMOTE_ADMIN_PORT, value.coerceIn(1024, 65535)).apply()

    var remoteAdminPassword: String
        get() = prefs.getString(KEY_REMOTE_ADMIN_PASSWORD, "homewall") ?: "homewall"
        set(value) = prefs.edit().putString(KEY_REMOTE_ADMIN_PASSWORD, value).apply()

    var mqttEnabled: Boolean
        get() = prefs.getBoolean(KEY_MQTT_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_MQTT_ENABLED, value).apply()

    var mqttHost: String
        get() = prefs.getString(KEY_MQTT_HOST, "") ?: ""
        set(value) = prefs.edit().putString(KEY_MQTT_HOST, value.trim()).apply()

    var mqttPort: Int
        get() = prefs.getInt(KEY_MQTT_PORT, 1883)
        set(value) = prefs.edit().putInt(KEY_MQTT_PORT, value.coerceIn(1, 65535)).apply()

    var mqttUsername: String
        get() = prefs.getString(KEY_MQTT_USERNAME, "") ?: ""
        set(value) = prefs.edit().putString(KEY_MQTT_USERNAME, value.trim()).apply()

    var mqttPassword: String
        get() = prefs.getString(KEY_MQTT_PASSWORD, "") ?: ""
        set(value) = prefs.edit().putString(KEY_MQTT_PASSWORD, value).apply()

    var mqttBaseTopic: String
        get() = prefs.getString(KEY_MQTT_BASE_TOPIC, "homewall") ?: "homewall"
        set(value) = prefs.edit().putString(KEY_MQTT_BASE_TOPIC, value.trim().trim('/').ifEmpty { "homewall" }).apply()

    var mqttPublishIntervalSec: Int
        get() = prefs.getInt(KEY_MQTT_PUBLISH_INTERVAL_SEC, 30)
        set(value) = prefs.edit().putInt(KEY_MQTT_PUBLISH_INTERVAL_SEC, value.coerceIn(5, 3600)).apply()

    val mqttEventTopic: String
        get() = "$mqttBaseTopic/event/\$event/\$deviceId"

    /**
     * Returns settings JSON matching official Home Assistant fully_kiosk keys.
     */
    fun toSettingsJson(includeSecrets: Boolean = false): JSONObject {
        return JSONObject().apply {
            put("startURL", startUrl)
            put("deviceName", deviceName)
            put("kioskMode", kioskMode)
            put("launchOnBoot", launchOnBoot)
            put("keepScreenOn", keepScreenOn)
            put("autoReloadOnReconnect", autoReloadOnReconnect)
            put("autoReloadIdleMinutes", autoReloadIdleMinutes)
            put("hideHaHeader", hideHaHeader)
            put("showBatteryOverlay", showBatteryOverlay)
            put("batteryOverlaySizeSp", batteryOverlaySizeSp.toString())
            put("batteryOverlayPosition", batteryOverlayPosition)
            put("screenBrightness", screenBrightness.toString())
            put("screensaverBrightness", screensaverBrightness.toString())
            put("timeToScreensaverV2", timeToScreensaverSec.toString())
            put("timeToScreenOffV2", timeToScreenOffSec.toString())
            put("screensaverShowClock", screensaverShowClock)
            put("motionDetection", motionDetectionEnabled)
            put("motionSensitivity", motionSensitivity.toString())
            put("motionIntervalMs", motionIntervalMs.toString())
            put("proximityWakeEnabled", proximityWakeEnabled)
            put("remoteAdmin", remoteAdminEnabled)
            put("remoteAdminPort", remoteAdminPort.toString())
            put("mqttEnabled", mqttEnabled)
            put("mqttBrokerUrl", mqttHost)
            put("mqttBrokerPort", mqttPort.toString())
            put("mqttBrokerUsername", mqttUsername)
            put("mqttBaseTopic", mqttBaseTopic)
            put("mqttEventTopic", mqttEventTopic)
            put("mqttPublishIntervalSec", mqttPublishIntervalSec.toString())
            if (includeSecrets) {
                put("kioskPin", kioskPin)
                put("remoteAdminPassword", remoteAdminPassword)
                put("mqttBrokerPassword", mqttPassword)
            }
        }
    }

    /**
     * Applies a setting key/value pair from REST API or Web Admin UI.
     */
    fun applySetting(key: String, value: String): Boolean {
        return when (key) {
            "startURL", "startUrl" -> { startUrl = value; true }
            "deviceName" -> { deviceName = value; true }
            "kioskMode" -> { kioskMode = parseBool(value); true }
            "kioskPin" -> { if (value.isNotEmpty()) kioskPin = value; true }
            "launchOnBoot" -> { launchOnBoot = parseBool(value); true }
            "keepScreenOn" -> { keepScreenOn = parseBool(value); true }
            "autoReloadOnReconnect" -> { autoReloadOnReconnect = parseBool(value); true }
            "autoReloadIdleMinutes" -> { value.toIntOrNull()?.let { autoReloadIdleMinutes = it } != null }
            "hideHaHeader" -> { hideHaHeader = parseBool(value); true }
            "showBatteryOverlay" -> { showBatteryOverlay = parseBool(value); true }
            "batteryOverlaySizeSp" -> { value.toIntOrNull()?.let { batteryOverlaySizeSp = it } != null }
            "batteryOverlayPosition" -> { batteryOverlayPosition = value; true }
            "screenBrightness" -> { value.toDoubleOrNull()?.toInt()?.let { screenBrightness = it } != null }
            "screensaverBrightness" -> { value.toDoubleOrNull()?.toInt()?.let { screensaverBrightness = it } != null }
            "timeToScreensaverV2", "timeToScreensaverSec" -> { value.toDoubleOrNull()?.toInt()?.let { timeToScreensaverSec = it } != null }
            "timeToScreenOffV2", "timeToScreenOffSec" -> { value.toDoubleOrNull()?.toInt()?.let { timeToScreenOffSec = it } != null }
            "screensaverShowClock" -> { screensaverShowClock = parseBool(value); true }
            "motionDetection", "motionDetectionEnabled" -> { motionDetectionEnabled = parseBool(value); true }
            "motionSensitivity" -> { value.toIntOrNull()?.let { motionSensitivity = it } != null }
            "motionIntervalMs" -> { value.toIntOrNull()?.let { motionIntervalMs = it } != null }
            "proximityWakeEnabled" -> { proximityWakeEnabled = parseBool(value); true }
            "remoteAdmin", "remoteAdminEnabled" -> { remoteAdminEnabled = parseBool(value); true }
            "remoteAdminPort" -> { value.toIntOrNull()?.let { remoteAdminPort = it } != null }
            "remoteAdminPassword" -> { if (value.isNotEmpty()) remoteAdminPassword = value; true }
            "mqttEnabled" -> { mqttEnabled = parseBool(value); true }
            "mqttBrokerUrl", "mqttHost" -> { mqttHost = value; true }
            "mqttBrokerPort", "mqttPort" -> { value.toIntOrNull()?.let { mqttPort = it } != null }
            "mqttBrokerUsername", "mqttUsername" -> { mqttUsername = value; true }
            "mqttBrokerPassword", "mqttPassword" -> { mqttPassword = value; true }
            "mqttBaseTopic" -> { mqttBaseTopic = value; true }
            "mqttPublishIntervalSec" -> { value.toIntOrNull()?.let { mqttPublishIntervalSec = it } != null }
            else -> false
        }
    }

    private fun parseBool(value: String): Boolean {
        val v = value.trim().lowercase()
        return v == "true" || v == "1" || v == "yes" || v == "on"
    }

    companion object {
        private const val PREFS_NAME = "homewall_prefs"
        private const val KEY_DEVICE_ID = "device_id"
        private const val KEY_START_URL = "start_url"
        private const val KEY_DEVICE_NAME = "device_name"
        private const val KEY_KIOSK_MODE = "kiosk_mode"
        private const val KEY_KIOSK_PIN = "kiosk_pin"
        private const val KEY_LAUNCH_ON_BOOT = "launch_on_boot"
        private const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
        private const val KEY_AUTO_RELOAD_RECONNECT = "auto_reload_reconnect"
        private const val KEY_AUTO_RELOAD_IDLE_MIN = "auto_reload_idle_min"
        private const val KEY_HIDE_HA_HEADER = "hide_ha_header"
        private const val KEY_SHOW_BATTERY_OVERLAY = "show_battery_overlay"
        private const val KEY_BATTERY_OVERLAY_SIZE_SP = "battery_overlay_size_sp"
        private const val KEY_BATTERY_OVERLAY_POS = "battery_overlay_pos"
        private const val KEY_SCREEN_BRIGHTNESS = "screen_brightness"
        private const val KEY_SCREENSAVER_BRIGHTNESS = "screensaver_brightness"
        private const val KEY_TIME_TO_SCREENSAVER_SEC = "time_to_screensaver_sec"
        private const val KEY_TIME_TO_SCREEN_OFF_SEC = "time_to_screen_off_sec"
        private const val KEY_SCREENSAVER_SHOW_CLOCK = "screensaver_show_clock"
        private const val KEY_MOTION_ENABLED = "motion_enabled"
        private const val KEY_MOTION_SENSITIVITY = "motion_sensitivity"
        private const val KEY_MOTION_INTERVAL_MS = "motion_interval_ms"
        private const val KEY_PROXIMITY_WAKE = "proximity_wake"
        private const val KEY_REMOTE_ADMIN_ENABLED = "remote_admin_enabled"
        private const val KEY_REMOTE_ADMIN_PORT = "remote_admin_port"
        private const val KEY_REMOTE_ADMIN_PASSWORD = "remote_admin_password"
        private const val KEY_MQTT_ENABLED = "mqtt_enabled"
        private const val KEY_MQTT_HOST = "mqtt_host"
        private const val KEY_MQTT_PORT = "mqtt_port"
        private const val KEY_MQTT_USERNAME = "mqtt_username"
        private const val KEY_MQTT_PASSWORD = "mqtt_password"
        private const val KEY_MQTT_BASE_TOPIC = "mqtt_base_topic"
        private const val KEY_MQTT_PUBLISH_INTERVAL_SEC = "mqtt_publish_interval_sec"
    }
}
