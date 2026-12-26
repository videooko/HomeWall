package com.homewall.kiosk.network

import android.content.Context
import android.util.Log
import com.homewall.kiosk.config.KioskPreferences
import com.homewall.kiosk.core.DeviceTelemetry
import com.homewall.kiosk.core.KioskBus
import com.homewall.kiosk.core.KioskState
import org.eclipse.paho.client.mqttv3.IMqttActionListener
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken
import org.eclipse.paho.client.mqttv3.IMqttToken
import org.eclipse.paho.client.mqttv3.MqttAsyncClient
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended
import org.eclipse.paho.client.mqttv3.MqttConnectOptions
import org.eclipse.paho.client.mqttv3.MqttMessage
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence
import org.json.JSONObject
import java.nio.charset.StandardCharsets

class MqttManager(
    private val context: Context,
    private val prefs: KioskPreferences
) {
    private var client: MqttAsyncClient? = null

    fun connectIfEnabled() {
        disconnect()
        if (!prefs.mqttEnabled || prefs.mqttHost.isBlank()) {
            KioskState.mqttConnected = false
            return
        }
        val brokerUri = if (prefs.mqttHost.contains("://")) {
            prefs.mqttHost
        } else {
            "tcp://${prefs.mqttHost}:${prefs.mqttPort}"
        }
        val clientId = "homewall_${prefs.deviceId}"
        val statusTopic = "${prefs.mqttBaseTopic}/${prefs.deviceId}/status"
        val cmdFilter = "${prefs.mqttBaseTopic}/${prefs.deviceId}/cmd/#"

        try {
            val c = MqttAsyncClient(brokerUri, clientId, MemoryPersistence())
            c.setCallback(object : MqttCallbackExtended {
                override fun connectComplete(reconnect: Boolean, serverURI: String?) {
                    KioskState.mqttConnected = true
                    Log.i(TAG, "Connected to MQTT broker: $serverURI (reconnect=$reconnect)")
                    publish(statusTopic, "online", retained = true)
                    publishDiscovery()
                    publishState()
                    try {
                        c.subscribe(cmdFilter, 1)
                    } catch (e: Exception) {
                        Log.w(TAG, "MQTT subscribe error", e)
                    }
                }

                override fun connectionLost(cause: Throwable?) {
                    KioskState.mqttConnected = false
                    Log.w(TAG, "MQTT connection lost", cause)
                }

                override fun messageArrived(topic: String, message: MqttMessage) {
                    val payload = String(message.payload, StandardCharsets.UTF_8).trim()
                    handleCommand(topic, payload)
                }

                override fun deliveryComplete(token: IMqttDeliveryToken?) = Unit
            })

            val options = MqttConnectOptions().apply {
                isAutomaticReconnect = true
                isCleanSession = true
                connectionTimeout = 10
                keepAliveInterval = 30
                maxInflight = 100
                setWill(statusTopic, "offline".toByteArray(StandardCharsets.UTF_8), 1, true)
                if (prefs.mqttUsername.isNotBlank()) {
                    userName = prefs.mqttUsername
                    password = prefs.mqttPassword.toCharArray()
                }
            }

            client = c
            c.connect(options, null, object : IMqttActionListener {
                override fun onSuccess(asyncActionToken: IMqttToken?) = Unit
                override fun onFailure(asyncActionToken: IMqttToken?, exception: Throwable?) {
                    KioskState.mqttConnected = false
                    Log.w(TAG, "MQTT connect failed", exception)
                }
            })
        } catch (e: Exception) {
            KioskState.mqttConnected = false
            Log.e(TAG, "MQTT init error", e)
        }
    }

    fun publishDiscovery() {
        val snap = DeviceTelemetry.collectSnapshot(context, prefs)
        val messages = MqttDiscoveryBuilder.buildDiscoveryMessages(
            baseTopic = prefs.mqttBaseTopic,
            deviceId = snap.deviceId,
            deviceName = snap.deviceName,
            manufacturer = snap.manufacturer,
            model = snap.model,
            swVersion = snap.appVersionName,
            ip4 = snap.ip4,
            port = prefs.remoteAdminPort,
            hasLightSensor = snap.hasLightSensor,
            hasProximitySensor = snap.hasProximitySensor
        )
        for (m in messages) {
            publish(m.topic, m.payload, retained = true)
        }
    }

    fun publishState() {
        if (!KioskState.mqttConnected) return
        val snap = DeviceTelemetry.collectSnapshot(context, prefs)
        val json = JSONObject().apply {
            put("battery", snap.batteryLevel)
            put("battery_temperature", snap.batteryTemperature)
            put("plugged", snap.plugged)
            put("ram_free_mb", snap.ramFreeMemory / 1048576L)
            put("storage_free_mb", snap.internalStorageFreeSpace / 1048576L)
            put("current_url", snap.currentPage)
            put("ip_address", snap.ip4)
            put("screen_on", snap.screenOn)
            put("screensaver", snap.isInScreensaver)
            put("motion", snap.motionDetected)
            put("motion_detection", prefs.motionDetectionEnabled)
            put("kiosk_mode", snap.kioskLocked)
            put("hide_ha_header", prefs.hideHaHeader)
            put("screen_brightness", prefs.screenBrightness)
            put("screen_off_timeout", prefs.timeToScreenOffSec)
            put("screensaver_timeout", prefs.timeToScreensaverSec)
            if (snap.hasLightSensor) put("illuminance", snap.ambientLightLux.toDouble())
            if (snap.hasProximitySensor) put("proximity", snap.proximityNear)
        }
        publish("${prefs.mqttBaseTopic}/${prefs.deviceId}/state", json.toString(), retained = true)
    }

    fun publishMotionEvent() {
        if (!KioskState.mqttConnected) return
        val topic = "${prefs.mqttBaseTopic}/event/onMotion/${prefs.deviceId}"
        val payload = JSONObject().apply {
            put("deviceId", prefs.deviceId)
            put("event", "onMotion")
            put("timestamp", System.currentTimeMillis())
        }.toString()
        publish(topic, payload, retained = false)
    }

    private fun handleCommand(topic: String, payload: String) {
        val action = topic.substringAfterLast("/cmd/")
        val on = payload.equals("ON", true) || payload == "1" || payload.equals("true", true)
        when (action) {
            "screen" -> if (on) KioskBus.ui?.screenOn() else KioskBus.ui?.screenOff()
            "screensaver" -> if (on) KioskBus.ui?.startScreensaver() else KioskBus.ui?.stopScreensaver()
            "motion_detection" -> {
                prefs.motionDetectionEnabled = on
                KioskBus.service?.reloadConfig()
            }
            "kiosk_lock" -> {
                prefs.kioskMode = on
                KioskBus.ui?.setKioskLocked(on)
            }
            "hide_ha_header" -> {
                prefs.hideHaHeader = on
                KioskBus.ui?.applySettings()
            }
            "screen_brightness" -> payload.toDoubleOrNull()?.toInt()?.let {
                prefs.screenBrightness = it
                KioskBus.ui?.setBrightness(it)
            }
            "screen_off_timeout" -> payload.toDoubleOrNull()?.toInt()?.let {
                prefs.timeToScreenOffSec = it
                KioskBus.ui?.applySettings()
            }
            "screensaver_timeout" -> payload.toDoubleOrNull()?.toInt()?.let {
                prefs.timeToScreensaverSec = it
                KioskBus.ui?.applySettings()
            }
            "reload" -> KioskBus.ui?.reloadPage()
            "load_start_url" -> KioskBus.ui?.loadStartUrl()
            "clear_cache" -> KioskBus.ui?.clearCache()
            "trigger_motion" -> KioskBus.service?.triggerMotion()
            "restart_app" -> KioskBus.ui?.restartApp()
            "load_url" -> if (payload.isNotBlank()) KioskBus.ui?.loadUrl(payload)
            "tts" -> if (payload.isNotBlank()) KioskBus.service?.speak(payload, null, false)
        }
        publishState()
    }

    private fun publish(topic: String, payload: String, retained: Boolean) {
        val c = client ?: return
        if (!c.isConnected) return
        try {
            val msg = MqttMessage(payload.toByteArray(StandardCharsets.UTF_8)).apply {
                qos = 1
                isRetained = retained
            }
            c.publish(topic, msg)
        } catch (e: Exception) {
            Log.w(TAG, "MQTT publish failed for $topic", e)
        }
    }

    fun disconnect() {
        val c = client ?: return
        client = null
        KioskState.mqttConnected = false
        try {
            if (c.isConnected) {
                val statusTopic = "${prefs.mqttBaseTopic}/${prefs.deviceId}/status"
                c.publish(statusTopic, MqttMessage("offline".toByteArray(StandardCharsets.UTF_8)).apply { isRetained = true })
                c.disconnect(500)
            }
        } catch (_: Exception) {
        }
        try {
            c.close()
        } catch (_: Exception) {
        }
    }

    companion object {
        private const val TAG = "HomeWallMqtt"
    }
}
