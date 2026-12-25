package com.homewall.kiosk.network

import org.json.JSONArray
import org.json.JSONObject

data class DiscoveryMessage(
    val topic: String,
    val payload: String
)

/**
 * Pure JVM-testable Home Assistant MQTT Auto-Discovery payload generator.
 */
object MqttDiscoveryBuilder {

    fun buildDiscoveryMessages(
        baseTopic: String,
        deviceId: String,
        deviceName: String,
        manufacturer: String,
        model: String,
        swVersion: String,
        ip4: String,
        port: Int,
        hasLightSensor: Boolean,
        hasProximitySensor: Boolean
    ): List<DiscoveryMessage> {
        val prefix = baseTopic.trim('/')
        val availabilityTopic = "$prefix/$deviceId/status"
        val stateTopic = "$prefix/$deviceId/state"
        val cmdPrefix = "$prefix/$deviceId/cmd"
        val nodeId = "homewall_$deviceId"

        val device = JSONObject().apply {
            put("identifiers", JSONArray().put(nodeId))
            put("name", deviceName)
            put("manufacturer", manufacturer)
            put("model", model)
            put("sw_version", swVersion)
            if (ip4.isNotBlank() && ip4 != "0.0.0.0") {
                put("configuration_url", "http://$ip4:$port")
            }
        }

        val msgs = mutableListOf<DiscoveryMessage>()

        fun baseConfig(uniqueSuffix: String, name: String): JSONObject {
            return JSONObject().apply {
                put("name", name)
                put("unique_id", "${nodeId}_$uniqueSuffix")
                put("availability_topic", availabilityTopic)
                put("payload_available", "online")
                put("payload_not_available", "offline")
                put("device", device)
            }
        }

        fun addSensor(
            key: String,
            name: String,
            valueTemplate: String,
            unit: String? = null,
            deviceClass: String? = null,
            stateClass: String? = null,
            icon: String? = null
        ) {
            val cfg = baseConfig(key, name).apply {
                put("state_topic", stateTopic)
                put("value_template", valueTemplate)
                unit?.let { put("unit_of_measurement", it) }
                deviceClass?.let { put("device_class", it) }
                stateClass?.let { put("state_class", it) }
                icon?.let { put("icon", it) }
            }
            msgs += DiscoveryMessage("homeassistant/sensor/$nodeId/$key/config", cfg.toString())
        }

        fun addBinarySensor(key: String, name: String, valueTemplate: String, deviceClass: String? = null) {
            val cfg = baseConfig(key, name).apply {
                put("state_topic", stateTopic)
                put("value_template", valueTemplate)
                put("payload_on", "ON")
                put("payload_off", "OFF")
                deviceClass?.let { put("device_class", it) }
            }
            msgs += DiscoveryMessage("homeassistant/binary_sensor/$nodeId/$key/config", cfg.toString())
        }

        fun addSwitch(key: String, name: String, valueTemplate: String, cmdTopic: String, icon: String? = null) {
            val cfg = baseConfig("sw_$key", name).apply {
                put("state_topic", stateTopic)
                put("value_template", valueTemplate)
                put("command_topic", cmdTopic)
                put("payload_on", "ON")
                put("payload_off", "OFF")
                icon?.let { put("icon", it) }
            }
            msgs += DiscoveryMessage("homeassistant/switch/$nodeId/$key/config", cfg.toString())
        }

        fun addNumber(
            key: String,
            name: String,
            valueTemplate: String,
            cmdTopic: String,
            min: Int,
            max: Int,
            unit: String? = null
        ) {
            val cfg = baseConfig("num_$key", name).apply {
                put("state_topic", stateTopic)
                put("value_template", valueTemplate)
                put("command_topic", cmdTopic)
                put("min", min)
                put("max", max)
                put("step", 1)
                unit?.let { put("unit_of_measurement", it) }
            }
            msgs += DiscoveryMessage("homeassistant/number/$nodeId/$key/config", cfg.toString())
        }

        fun addButton(key: String, name: String, cmdTopic: String, icon: String? = null) {
            val cfg = baseConfig("btn_$key", name).apply {
                put("command_topic", cmdTopic)
                put("payload_press", "PRESS")
                icon?.let { put("icon", it) }
            }
            msgs += DiscoveryMessage("homeassistant/button/$nodeId/$key/config", cfg.toString())
        }

        fun addText(key: String, name: String, cmdTopic: String, icon: String? = null) {
            val cfg = baseConfig("txt_$key", name).apply {
                put("command_topic", cmdTopic)
                icon?.let { put("icon", it) }
            }
            msgs += DiscoveryMessage("homeassistant/text/$nodeId/$key/config", cfg.toString())
        }

        // Sensors
        addSensor("battery", "Battery", "{{ value_json.battery }}", "%", "battery", "measurement")
        addSensor("battery_temperature", "Battery Temperature", "{{ value_json.battery_temperature }}", "°C", "temperature", "measurement")
        addSensor("ram_free_mb", "RAM Free", "{{ value_json.ram_free_mb }}", "MB", "data_size", "measurement")
        addSensor("storage_free_mb", "Storage Free", "{{ value_json.storage_free_mb }}", "MB", "data_size", "measurement")
        addSensor("current_url", "Current URL", "{{ value_json.current_url }}", icon = "mdi:web")
        addSensor("ip_address", "IP Address", "{{ value_json.ip_address }}", icon = "mdi:ip-network")
        if (hasLightSensor) {
            addSensor("illuminance", "Ambient Light", "{{ value_json.illuminance }}", "lx", "illuminance", "measurement")
        }

        // Binary sensors
        addBinarySensor("plugged", "Plugged In", "{{ 'ON' if value_json.plugged else 'OFF' }}", "plug")
        addBinarySensor("motion", "Motion", "{{ 'ON' if value_json.motion else 'OFF' }}", "motion")
        addBinarySensor("screen", "Screen State", "{{ 'ON' if value_json.screen_on else 'OFF' }}")
        addBinarySensor("kiosk_mode", "Kiosk Lock State", "{{ 'ON' if value_json.kiosk_mode else 'OFF' }}", "lock")
        if (hasProximitySensor) {
            addBinarySensor("proximity", "Proximity", "{{ 'ON' if value_json.proximity else 'OFF' }}", "occupancy")
        }

        // Switches
        addSwitch("screen", "Screen", "{{ 'ON' if value_json.screen_on else 'OFF' }}", "$cmdPrefix/screen", "mdi:tablet")
        addSwitch("screensaver", "Screensaver", "{{ 'ON' if value_json.screensaver else 'OFF' }}", "$cmdPrefix/screensaver", "mdi:monitor-shimmer")
        addSwitch("motion_detection", "Motion Detection", "{{ 'ON' if value_json.motion_detection else 'OFF' }}", "$cmdPrefix/motion_detection", "mdi:motion-sensor")
        addSwitch("kiosk_lock", "Kiosk Lock", "{{ 'ON' if value_json.kiosk_mode else 'OFF' }}", "$cmdPrefix/kiosk_lock", "mdi:lock")
        addSwitch("hide_ha_header", "Hide HA Header", "{{ 'ON' if value_json.hide_ha_header else 'OFF' }}", "$cmdPrefix/hide_ha_header", "mdi:dock-top")

        // Numbers
        addNumber("screen_brightness", "Screen Brightness", "{{ value_json.screen_brightness }}", "$cmdPrefix/screen_brightness", 0, 255)
        addNumber("screen_off_timeout", "Screen Off Timeout", "{{ value_json.screen_off_timeout }}", "$cmdPrefix/screen_off_timeout", 0, 3600, "s")
        addNumber("screensaver_timeout", "Screensaver Timeout", "{{ value_json.screensaver_timeout }}", "$cmdPrefix/screensaver_timeout", 0, 3600, "s")

        // Buttons
        addButton("reload", "Reload Dashboard", "$cmdPrefix/reload", "mdi:refresh")
        addButton("load_start_url", "Load Start URL", "$cmdPrefix/load_start_url", "mdi:home")
        addButton("clear_cache", "Clear Cache", "$cmdPrefix/clear_cache", "mdi:broom")
        addButton("trigger_motion", "Trigger Motion", "$cmdPrefix/trigger_motion", "mdi:walk")
        addButton("restart_app", "Restart App", "$cmdPrefix/restart_app", "mdi:restart")

        // Texts
        addText("load_url", "Load URL", "$cmdPrefix/load_url", "mdi:link")
        addText("tts", "Speak Text (TTS)", "$cmdPrefix/tts", "mdi:account-voice")

        return msgs
    }
}
