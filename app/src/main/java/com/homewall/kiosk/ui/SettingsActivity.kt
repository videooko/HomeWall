package com.homewall.kiosk.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.homewall.kiosk.R
import com.homewall.kiosk.config.KioskPreferences
import com.homewall.kiosk.core.DeviceTelemetry
import com.homewall.kiosk.core.KioskBus
import com.homewall.kiosk.core.KioskState
import com.homewall.kiosk.databinding.ActivitySettingsBinding
import com.homewall.kiosk.receiver.KioskDeviceAdminReceiver
import com.homewall.kiosk.service.KioskForegroundService

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private lateinit var prefs: KioskPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = KioskPreferences(this)
        loadIntoForm()
        updateStatusCard()
        bindButtons()
    }

    override fun onResume() {
        super.onResume()
        updateStatusCard()
    }

    private fun updateStatusCard() {
        val ip = DeviceTelemetry.getLocalIpv4()
        binding.tvStatusWebAdmin.text = getString(R.string.status_web_admin, ip, prefs.remoteAdminPort)
        binding.tvStatusDeviceId.text = getString(R.string.status_device_id, prefs.deviceId)
        val yes = getString(R.string.yes)
        val no = getString(R.string.no)
        binding.tvStatusSensors.text = getString(
            R.string.status_sensors,
            if (KioskState.hasProximitySensor) yes else no,
            if (KioskState.hasLightSensor) yes else no
        )
    }

    private fun loadIntoForm() {
        binding.etStartUrl.setText(prefs.startUrl)
        binding.etDeviceName.setText(prefs.deviceName)
        binding.cbAutoReloadReconnect.isChecked = prefs.autoReloadOnReconnect
        binding.cbHideHaHeader.isChecked = prefs.hideHaHeader
        binding.cbShowBatteryOverlay.isChecked = prefs.showBatteryOverlay
        binding.etBatteryOverlaySize.setText(prefs.batteryOverlaySizeSp.toString())
        binding.etAutoReloadIdleMin.setText(prefs.autoReloadIdleMinutes.toString())

        binding.cbKioskMode.isChecked = prefs.kioskMode
        binding.cbLaunchOnBoot.isChecked = prefs.launchOnBoot
        binding.etKioskPin.setText(prefs.kioskPin)

        binding.cbKeepScreenOn.isChecked = prefs.keepScreenOn
        binding.cbScreensaverClock.isChecked = prefs.screensaverShowClock
        binding.etBrightness.setText(prefs.screenBrightness.toString())
        binding.etScreensaverBrightness.setText(prefs.screensaverBrightness.toString())
        binding.etScreensaverTimeout.setText(prefs.timeToScreensaverSec.toString())
        binding.etScreenOffTimeout.setText(prefs.timeToScreenOffSec.toString())

        binding.cbMotionEnabled.isChecked = prefs.motionDetectionEnabled
        binding.cbProximityEnabled.isChecked = prefs.proximityWakeEnabled
        binding.etMotionSensitivity.setText(prefs.motionSensitivity.toString())
        binding.etMotionInterval.setText(prefs.motionIntervalMs.toString())

        binding.cbRemoteAdminEnabled.isChecked = prefs.remoteAdminEnabled
        binding.etRemoteAdminPort.setText(prefs.remoteAdminPort.toString())
        binding.etRemoteAdminPassword.setText(prefs.remoteAdminPassword)

        binding.cbMqttEnabled.isChecked = prefs.mqttEnabled
        binding.etMqttHost.setText(prefs.mqttHost)
        binding.etMqttPort.setText(prefs.mqttPort.toString())
        binding.etMqttUsername.setText(prefs.mqttUsername)
        binding.etMqttPassword.setText(prefs.mqttPassword)
        binding.etMqttBaseTopic.setText(prefs.mqttBaseTopic)
    }

    private fun saveFromForm() {
        val oldUrl = prefs.startUrl
        prefs.startUrl = binding.etStartUrl.text.toString()
        prefs.deviceName = binding.etDeviceName.text.toString()
        prefs.autoReloadOnReconnect = binding.cbAutoReloadReconnect.isChecked
        prefs.hideHaHeader = binding.cbHideHaHeader.isChecked
        prefs.showBatteryOverlay = binding.cbShowBatteryOverlay.isChecked
        prefs.batteryOverlaySizeSp = binding.etBatteryOverlaySize.text.toString().toIntOrNull() ?: 18
        prefs.autoReloadIdleMinutes = binding.etAutoReloadIdleMin.text.toString().toIntOrNull() ?: 0

        prefs.kioskMode = binding.cbKioskMode.isChecked
        prefs.launchOnBoot = binding.cbLaunchOnBoot.isChecked
        prefs.kioskPin = binding.etKioskPin.text.toString()

        prefs.keepScreenOn = binding.cbKeepScreenOn.isChecked
        prefs.screensaverShowClock = binding.cbScreensaverClock.isChecked
        prefs.screenBrightness = binding.etBrightness.text.toString().toIntOrNull() ?: 180
        prefs.screensaverBrightness = binding.etScreensaverBrightness.text.toString().toIntOrNull() ?: 10
        prefs.timeToScreensaverSec = binding.etScreensaverTimeout.text.toString().toIntOrNull() ?: 0
        prefs.timeToScreenOffSec = binding.etScreenOffTimeout.text.toString().toIntOrNull() ?: 120

        prefs.motionDetectionEnabled = binding.cbMotionEnabled.isChecked
        prefs.proximityWakeEnabled = binding.cbProximityEnabled.isChecked
        prefs.motionSensitivity = binding.etMotionSensitivity.text.toString().toIntOrNull() ?: 70
        prefs.motionIntervalMs = binding.etMotionInterval.text.toString().toIntOrNull() ?: 600

        prefs.remoteAdminEnabled = binding.cbRemoteAdminEnabled.isChecked
        prefs.remoteAdminPort = binding.etRemoteAdminPort.text.toString().toIntOrNull() ?: 2323
        prefs.remoteAdminPassword = binding.etRemoteAdminPassword.text.toString()

        prefs.mqttEnabled = binding.cbMqttEnabled.isChecked
        prefs.mqttHost = binding.etMqttHost.text.toString()
        prefs.mqttPort = binding.etMqttPort.text.toString().toIntOrNull() ?: 1883
        prefs.mqttUsername = binding.etMqttUsername.text.toString()
        prefs.mqttPassword = binding.etMqttPassword.text.toString()
        prefs.mqttBaseTopic = binding.etMqttBaseTopic.text.toString()

        KioskForegroundService.ensureStarted(this)
        KioskBus.service?.reloadConfig()
        KioskBus.ui?.applySettings()
        if (prefs.startUrl != oldUrl && prefs.startUrl.isNotBlank()) {
            KioskBus.ui?.loadStartUrl()
        }

        Toast.makeText(this, R.string.saved_toast, Toast.LENGTH_SHORT).show()
        finish()
    }

    @SuppressLint("BatteryLife")
    private fun bindButtons() {
        binding.btnSave.setOnClickListener { saveFromForm() }

        binding.btnExitApp.setOnClickListener {
            finishAffinity()
        }

        binding.btnPermCamera.setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CAMERA), 201)
            } else {
                Toast.makeText(this, "Camera permission already granted", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnPermWriteSettings.setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.System.canWrite(this)) {
                val intent = Intent(
                    Settings.ACTION_MANAGE_WRITE_SETTINGS,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
            } else {
                Toast.makeText(this, "Modify System Settings already granted", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnPermBattery.setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val pm = getSystemService(POWER_SERVICE) as PowerManager
                if (!pm.isIgnoringBatteryOptimizations(packageName)) {
                    val intent = Intent(
                        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:$packageName")
                    )
                    startActivity(intent)
                } else {
                    Toast.makeText(this, "Already ignoring battery optimizations", Toast.LENGTH_SHORT).show()
                }
            }
        }

        binding.btnPermAdmin.setOnClickListener {
            val comp = ComponentName(this, KioskDeviceAdminReceiver::class.java)
            val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, comp)
                putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, getString(R.string.device_admin_desc))
            }
            startActivity(intent)
        }

        binding.btnHomeLauncher.setOnClickListener {
            startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
        }
    }
}
