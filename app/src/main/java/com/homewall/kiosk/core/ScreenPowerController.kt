package com.homewall.kiosk.core

import android.app.admin.DevicePolicyManager
import android.content.Context
import android.os.PowerManager
import android.provider.Settings
import android.util.Log

class ScreenPowerController(private val context: Context) {

    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    private val devicePolicyManager =
        context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager

    @Suppress("DEPRECATION")
    fun wakeScreen() {
        try {
            val wakeLock = powerManager.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or
                    PowerManager.ACQUIRE_CAUSES_WAKEUP or
                    PowerManager.ON_AFTER_RELEASE,
                "HomeWall:WakeLock"
            )
            wakeLock.acquire(3000L)
        } catch (e: Exception) {
            Log.w(TAG, "Failed acquiring wakeLock", e)
        }
        KioskState.screenOn = true
        KioskState.isInScreensaver = false
        KioskState.touch()
    }

    fun lockScreenIfAdmin(): Boolean {
        return if (DeviceTelemetry.isDeviceAdminActive(context)) {
            try {
                devicePolicyManager.lockNow()
                true
            } catch (e: Exception) {
                Log.w(TAG, "lockNow() failed", e)
                false
            }
        } else {
            false
        }
    }

    fun setSystemBrightness(level0To255: Int): Boolean {
        val clamped = level0To255.coerceIn(0, 255)
        return try {
            if (Settings.System.canWrite(context)) {
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS_MODE,
                    Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
                )
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS,
                    clamped
                )
                true
            } else {
                false
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed setting system brightness", e)
            false
        }
    }

    companion object {
        private const val TAG = "HomeWallPower"
    }
}
