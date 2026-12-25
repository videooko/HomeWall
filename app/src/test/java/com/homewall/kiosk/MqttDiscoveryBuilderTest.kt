package com.homewall.kiosk

import com.homewall.kiosk.network.MqttDiscoveryBuilder
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MqttDiscoveryBuilderTest {

    @Test
    fun generatesValidDiscoveryPayloadsWithoutOptionalSensors() {
        val msgs = MqttDiscoveryBuilder.buildDiscoveryMessages(
            baseTopic = "homewall",
            deviceId = "abcd1234ef567890",
            deviceName = "Hallway Tablet",
            manufacturer = "HUAWEI",
            model = "KOB-L09",
            swVersion = "1.0.0",
            ip4 = "192.168.50.46",
            port = 2323,
            hasLightSensor = false,
            hasProximitySensor = false
        )

        val topics = msgs.map { it.topic }.toSet()
        assertTrue(topics.contains("homeassistant/sensor/homewall_abcd1234ef567890/battery/config"))
        assertTrue(topics.contains("homeassistant/binary_sensor/homewall_abcd1234ef567890/motion/config"))
        assertTrue(topics.contains("homeassistant/switch/homewall_abcd1234ef567890/screen/config"))
        assertTrue(topics.contains("homeassistant/switch/homewall_abcd1234ef567890/hide_ha_header/config"))
        assertTrue(topics.contains("homeassistant/number/homewall_abcd1234ef567890/screen_brightness/config"))
        assertTrue(topics.contains("homeassistant/button/homewall_abcd1234ef567890/reload/config"))
        assertTrue(topics.contains("homeassistant/text/homewall_abcd1234ef567890/tts/config"))
        assertFalse(topics.contains("homeassistant/sensor/homewall_abcd1234ef567890/illuminance/config"))
        assertFalse(topics.contains("homeassistant/binary_sensor/homewall_abcd1234ef567890/proximity/config"))

        val batteryCfg = JSONObject(msgs.first { it.topic.endsWith("/battery/config") }.payload)
        assertEquals("homewall/abcd1234ef567890/status", batteryCfg.getString("availability_topic"))
        assertEquals("http://192.168.50.46:2323", batteryCfg.getJSONObject("device").getString("configuration_url"))
    }

    @Test
    fun includesLightAndProximityEntitiesWhenPresent() {
        val msgs = MqttDiscoveryBuilder.buildDiscoveryMessages(
            baseTopic = "homewall",
            deviceId = "1122334455667788",
            deviceName = "Living Room Panel",
            manufacturer = "Samsung",
            model = "SM-X200",
            swVersion = "1.0.0",
            ip4 = "192.168.1.50",
            port = 2323,
            hasLightSensor = true,
            hasProximitySensor = true
        )
        val topics = msgs.map { it.topic }.toSet()
        assertTrue(topics.contains("homeassistant/sensor/homewall_1122334455667788/illuminance/config"))
        assertTrue(topics.contains("homeassistant/binary_sensor/homewall_1122334455667788/proximity/config"))
    }
}
