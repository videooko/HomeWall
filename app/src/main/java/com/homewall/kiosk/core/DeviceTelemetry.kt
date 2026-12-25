package com.homewall.kiosk.core

import android.app.ActivityManager
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import com.homewall.kiosk.BuildConfig
import com.homewall.kiosk.config.KioskPreferences
import com.homewall.kiosk.receiver.KioskDeviceAdminReceiver
import org.json.JSONObject
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.Locale

data class DeviceInfoSnapshot(
    val deviceId: String,
    val deviceName: String,
    val manufacturer: String,
    val model: String,
    val appVersionName: String,
    val appVersionCode: Int,
    val mac: String,
    val ip4: String,
    val wifiSsid: String,
    val batteryLevel: Int,
    val batteryTemperature: Double,
    val batteryVoltageMv: Int,
    val plugged: Boolean,
    val isDeviceAdmin: Boolean,
    val kioskMode: Boolean,
    val kioskLocked: Boolean,
    val maintenanceMode: Boolean,
    val isInScreensaver: Boolean,
    val screenOn: Boolean,
    val screenBrightness: Int,
    val screenOrientation: Int,
    val currentPage: String,
    val foregroundApp: String,
    val internalStorageFreeSpace: Long,
    val internalStorageTotalSpace: Long,
    val ramFreeMemory: Long,
    val ramTotalMemory: Long,
    val motionDetected: Boolean,
    val hasLightSensor: Boolean,
    val ambientLightLux: Float,
    val hasProximitySensor: Boolean,
    val proximityNear: Boolean,
    val mqttConnected: Boolean,
    val androidVersion: String
)

object DeviceTelemetry {

    fun updateBatteryFromIntent(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        if (level >= 0 && scale > 0) {
            KioskState.batteryLevel = ((level * 100f) / scale).toInt().coerceIn(0, 100)
        }
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        KioskState.batteryPlugged = plugged != 0
        val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
        if (tempTenths > 0) {
            KioskState.batteryTemperature = tempTenths / 10.0
        }
        KioskState.batteryVoltageMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
    }

    fun refreshBatteryNow(context: Context) {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        if (intent != null) updateBatteryFromIntent(intent)
    }

    fun isDeviceAdminActive(context: Context): Boolean {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager ?: return false
        val comp = ComponentName(context, KioskDeviceAdminReceiver::class.java)
        return dpm.isAdminActive(comp)
    }

    fun getLocalIpv4(): String {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return "0.0.0.0"
            var fallback = "0.0.0.0"
            for (intf in interfaces) {
                if (!intf.isUp || intf.isLoopback) continue
                for (addr in intf.inetAddresses) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress ?: continue
                        if (intf.name.startsWith("wlan") || intf.name.startsWith("eth")) {
                            return ip
                        }
                        fallback = ip
                    }
                }
            }
            fallback
        } catch (_: Exception) {
            "0.0.0.0"
        }
    }

    fun getMacAddress(deviceId: String): String {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            if (interfaces != null) {
                for (intf in interfaces) {
                    if (!intf.name.equals("wlan0", ignoreCase = true) && !intf.name.equals("eth0", ignoreCase = true)) {
                        continue
                    }
                    val hw = intf.hardwareAddress ?: continue
                    if (hw.size == 6) {
                        val mac = hw.joinToString(":") { String.format(Locale.US, "%02X", it) }
                        if (mac != "02:00:00:00:00:00") return mac
                    }
                }
            }
        } catch (_: Exception) {
        }
        // Deterministic locally-administered MAC derived from persistent deviceId for HA unique registration
        val hex = deviceId.padEnd(12, '0').take(12).uppercase(Locale.US)
        val firstOctet = (hex.substring(0, 2).toIntOrNull(16) ?: 0x02) and 0xFC or 0x02
        return String.format(
            Locale.US,
            "%02X:%s:%s:%s:%s:%s",
            firstOctet,
            hex.substring(2, 4),
            hex.substring(4, 6),
            hex.substring(6, 8),
            hex.substring(8, 10),
            hex.substring(10, 12)
        )
    }

    @Suppress("DEPRECATION")
    fun getWifiSsid(context: Context): String {
        return try {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val raw = wm?.connectionInfo?.ssid ?: ""
            raw.trim('"').takeIf { it != "<unknown ssid>" } ?: ""
        } catch (_: Exception) {
            ""
        }
    }

    fun collectSnapshot(context: Context, prefs: KioskPreferences): DeviceInfoSnapshot {
        refreshBatteryNow(context)

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)

        val stat = StatFs(Environment.getDataDirectory().path)
        val storageFree = stat.availableBlocksLong * stat.blockSizeLong
        val storageTotal = stat.blockCountLong * stat.blockSizeLong

        val orientation = when (context.resources.configuration.orientation) {
            Configuration.ORIENTATION_LANDSCAPE -> 90
            else -> 0
        }

        val devId = prefs.deviceId
        return DeviceInfoSnapshot(
            deviceId = devId,
            deviceName = prefs.deviceName,
            manufacturer = Build.MANUFACTURER ?: "Android",
            model = Build.MODEL ?: "Tablet",
            appVersionName = BuildConfig.VERSION_NAME,
            appVersionCode = BuildConfig.VERSION_CODE,
            mac = getMacAddress(devId),
            ip4 = getLocalIpv4(),
            wifiSsid = getWifiSsid(context),
            batteryLevel = KioskState.batteryLevel,
            batteryTemperature = KioskState.batteryTemperature,
            batteryVoltageMv = KioskState.batteryVoltageMv,
            plugged = KioskState.batteryPlugged,
            isDeviceAdmin = isDeviceAdminActive(context),
            kioskMode = prefs.kioskMode,
            kioskLocked = KioskState.kioskLocked || prefs.kioskMode,
            maintenanceMode = KioskState.maintenanceMode,
            isInScreensaver = KioskState.isInScreensaver,
            screenOn = KioskState.screenOn,
            screenBrightness = prefs.screenBrightness,
            screenOrientation = orientation,
            currentPage = KioskState.currentPage.ifEmpty { prefs.startUrl },
            foregroundApp = KioskState.foregroundApp,
            internalStorageFreeSpace = storageFree,
            internalStorageTotalSpace = storageTotal,
            ramFreeMemory = memInfo.availMem,
            ramTotalMemory = memInfo.totalMem,
            motionDetected = KioskState.motionActive,
            hasLightSensor = KioskState.hasLightSensor,
            ambientLightLux = KioskState.ambientLightLux,
            hasProximitySensor = KioskState.hasProximitySensor,
            proximityNear = KioskState.proximityNear,
            mqttConnected = KioskState.mqttConnected,
            androidVersion = Build.VERSION.RELEASE ?: ""
        )
    }

    /**
     * Pure JSON builder producing all fields consumed by Home Assistant's official fully_kiosk integration.
     */
    fun buildDeviceInfoJson(s: DeviceInfoSnapshot): JSONObject {
        return JSONObject().apply {
            put("status", "OK")
            put("deviceID", s.deviceId)
            put("deviceName", s.deviceName)
            put("deviceManufacturer", s.manufacturer)
            put("deviceModel", s.model)
            put("appVersionName", s.appVersionName)
            put("appVersionCode", s.appVersionCode)
            put("Mac", s.mac)
            put("ip4", s.ip4)
            put("hostname4", s.ip4)
            put("wifiSSID", s.wifiSsid)
            put("batteryLevel", s.batteryLevel)
            put("batteryTemperature", s.batteryTemperature)
            put("batteryVoltage", s.batteryVoltageMv)
            put("plugged", s.plugged)
            put("isDeviceAdmin", s.isDeviceAdmin)
            put("kioskMode", s.kioskMode)
            put("kioskLocked", s.kioskLocked)
            put("maintenanceMode", s.maintenanceMode)
            put("isInScreensaver", s.isInScreensaver)
            put("screenOn", s.screenOn)
            put("screenBrightness", s.screenBrightness)
            put("screenOrientation", s.screenOrientation)
            put("currentPage", s.currentPage)
            put("currentTabUrl", s.currentPage)
            put("foregroundApp", s.foregroundApp)
            put("internalStorageFreeSpace", s.internalStorageFreeSpace)
            put("internalStorageTotalSpace", s.internalStorageTotalSpace)
            put("ramFreeMemory", s.ramFreeMemory)
            put("ramTotalMemory", s.ramTotalMemory)
            put("motionDetectorState", if (s.motionDetected) 1 else 0)
            put("motionDetected", s.motionDetected)
            put("hasLightSensor", s.hasLightSensor)
            put("ambientLightLux", s.ambientLightLux.toDouble())
            put("hasProximitySensor", s.hasProximitySensor)
            put("proximityNear", s.proximityNear)
            put("mqttConnected", s.mqttConnected)
            put("androidVersion", s.androidVersion)
        }
    }
}
