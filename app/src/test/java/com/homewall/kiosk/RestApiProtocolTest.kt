package com.homewall.kiosk

import com.homewall.kiosk.core.DeviceInfoSnapshot
import com.homewall.kiosk.core.DeviceTelemetry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RestApiProtocolTest {

    @Test
    fun deviceInfoContainsAllHomeAssistantFullyKioskKeys() {
        val snap = DeviceInfoSnapshot(
            deviceId = "0123456789abcdef",
            deviceName = "HomeWall KOB-L09",
            manufacturer = "HUAWEI",
            model = "KOB-L09",
            appVersionName = "1.0.0",
            appVersionCode = 1,
            mac = "02:11:22:33:44:55",
            ip4 = "192.168.50.46",
            wifiSsid = "ASUS_60",
            batteryLevel = 78,
            batteryTemperature = 27.4,
            batteryVoltageMv = 4080,
            plugged = true,
            isDeviceAdmin = true,
            kioskMode = true,
            kioskLocked = true,
            maintenanceMode = false,
            isInScreensaver = false,
            screenOn = true,
            screenBrightness = 180,
            screenOrientation = 90,
            currentPage = "http://192.168.50.10:8123",
            foregroundApp = "com.homewall.kiosk",
            internalStorageFreeSpace = 4_600_000_000L,
            internalStorageTotalSpace = 10_000_000_000L,
            ramFreeMemory = 750_000_000L,
            ramTotalMemory = 1_900_000_000L,
            motionDetected = false,
            hasLightSensor = false,
            ambientLightLux = 0f,
            hasProximitySensor = false,
            proximityNear = false,
            mqttConnected = true,
            androidVersion = "7.0"
        )

        val json = DeviceTelemetry.buildDeviceInfoJson(snap)
        val requiredKeys = listOf(
            "deviceID", "deviceName", "deviceManufacturer", "deviceModel", "appVersionName",
            "Mac", "ip4", "hostname4", "batteryLevel", "batteryTemperature", "plugged",
            "isDeviceAdmin", "kioskMode", "kioskLocked", "maintenanceMode", "isInScreensaver",
            "screenOn", "screenBrightness", "screenOrientation", "currentPage", "foregroundApp",
            "internalStorageFreeSpace", "internalStorageTotalSpace", "ramFreeMemory", "ramTotalMemory"
        )
        for (k in requiredKeys) {
            assertTrue("Missing required key: $k", json.has(k))
        }
        assertEquals("0123456789abcdef", json.getString("deviceID"))
        assertEquals(78, json.getInt("batteryLevel"))
        assertTrue(json.getBoolean("screenOn"))
        assertEquals("02:11:22:33:44:55", json.getString("Mac"))
    }
}
