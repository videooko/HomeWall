package com.homewall.kiosk.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import com.homewall.kiosk.R
import com.homewall.kiosk.config.KioskPreferences
import com.homewall.kiosk.core.AudioTtsController
import com.homewall.kiosk.core.DeviceTelemetry
import com.homewall.kiosk.core.HardwareSensorMonitor
import com.homewall.kiosk.core.KioskBus
import com.homewall.kiosk.core.KioskState
import com.homewall.kiosk.core.MotionDetector
import com.homewall.kiosk.core.ScreenPowerController
import com.homewall.kiosk.network.MqttManager
import com.homewall.kiosk.network.RemoteAdminServer
import com.homewall.kiosk.ui.MainActivity

class KioskForegroundService : Service(), KioskBus.ServiceActions {

    private lateinit var prefs: KioskPreferences
    private lateinit var powerController: ScreenPowerController
    private lateinit var audioController: AudioTtsController
    private lateinit var sensorMonitor: HardwareSensorMonitor
    private lateinit var motionDetector: MotionDetector
    private lateinit var mqttManager: MqttManager

    private var httpServer: RemoteAdminServer? = null
    private var currentHttpPort: Int = -1
    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastMotionPublishMs = 0L

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            DeviceTelemetry.updateBatteryFromIntent(intent)
        }
    }

    private val periodicTicker = object : Runnable {
        override fun run() {
            // Reset motion flag after 8 seconds of no new motion
            if (KioskState.motionActive && (System.currentTimeMillis() - KioskState.lastMotionTimestamp) > 8000L) {
                KioskState.motionActive = false
                mqttManager.publishState()
            } else {
                mqttManager.publishState()
            }
            val intervalMs = prefs.mqttPublishIntervalSec.coerceIn(5, 3600) * 1000L
            mainHandler.postDelayed(this, intervalMs)
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefs = KioskPreferences(this)
        powerController = ScreenPowerController(this)
        audioController = AudioTtsController(this)
        mqttManager = MqttManager(this, prefs)

        sensorMonitor = HardwareSensorMonitor(
            context = this,
            onProximityWake = { onMotionOrProximityWake() },
            onLightChanged = { /* updated in KioskState */ }
        )

        motionDetector = MotionDetector(this) {
            onMotionOrProximityWake()
        }

        KioskBus.service = this
        startAsForeground()
        registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        reloadConfig()
        mainHandler.postDelayed(periodicTicker, 5000L)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startAsForeground()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun reloadConfig() {
        // HTTP Server
        if (prefs.remoteAdminEnabled) {
            if (httpServer == null || currentHttpPort != prefs.remoteAdminPort) {
                stopHttpServer()
                try {
                    httpServer = RemoteAdminServer(this, prefs, prefs.remoteAdminPort).also {
                        it.start()
                    }
                    currentHttpPort = prefs.remoteAdminPort
                    Log.i(TAG, "RemoteAdminServer started on port ${prefs.remoteAdminPort}")
                } catch (e: Exception) {
                    Log.e(TAG, "Failed starting RemoteAdminServer", e)
                }
            }
        } else {
            stopHttpServer()
        }

        // Sensors
        sensorMonitor.start(prefs.proximityWakeEnabled)
        sensorMonitor.setProximityWakeEnabled(prefs.proximityWakeEnabled)

        // Motion camera
        if (prefs.motionDetectionEnabled) {
            motionDetector.start(prefs.motionSensitivity, prefs.motionIntervalMs)
        } else {
            motionDetector.stop()
        }

        // MQTT
        mqttManager.connectIfEnabled()

        // Refresh notification text with current port
        updateNotification()
    }

    override fun speak(text: String, locale: String?, queue: Boolean): String {
        return audioController.speak(text, locale, queue)
    }

    override fun stopSpeech() {
        audioController.stopSpeech()
    }

    override fun playSound(url: String, stream: Int?) {
        audioController.playSound(url, stream)
    }

    override fun stopSound() {
        audioController.stopSound()
    }

    override fun setAudioVolume(level: Int, stream: Int?) {
        audioController.setVolume(level, stream)
    }

    override fun triggerMotion() {
        KioskState.lastMotionTimestamp = System.currentTimeMillis()
        KioskState.motionActive = true
        onMotionOrProximityWake()
    }

    override fun publishStateNow() {
        mqttManager.publishState()
    }

    override fun captureCamshot(): ByteArray? {
        motionDetector.requestFreshCamshot()
        return KioskState.lastCamshotJpeg
    }

    private fun onMotionOrProximityWake() {
        val now = System.currentTimeMillis()
        val wasScreenOn = KioskState.screenOn
        KioskState.lastMotionTimestamp = now
        KioskState.motionActive = true
        powerController.wakeScreen()
        mainHandler.post {
            KioskBus.ui?.screenOn()
            if (!wasScreenOn) {
                try {
                    val launch = Intent(this, MainActivity::class.java).apply {
                        addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                                Intent.FLAG_ACTIVITY_SINGLE_TOP
                        )
                    }
                    startActivity(launch)
                } catch (_: Exception) {
                }
            }
        }
        if (now - lastMotionPublishMs > 1500L) {
            lastMotionPublishMs = now
            mqttManager.publishMotionEvent()
            mqttManager.publishState()
        }
    }

    private fun stopHttpServer() {
        try {
            httpServer?.stop()
        } catch (_: Exception) {
        }
        httpServer = null
        currentHttpPort = -1
    }

    private fun startAsForeground() {
        createNotificationChannel()
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun updateNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIF_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.notification_running, prefs.remoteAdminPort))
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ch = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
            nm.createNotificationChannel(ch)
        }
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(periodicTicker)
        try { unregisterReceiver(batteryReceiver) } catch (_: Exception) {}
        stopHttpServer()
        motionDetector.stop()
        sensorMonitor.stop()
        mqttManager.disconnect()
        audioController.shutdown()
        if (KioskBus.service === this) KioskBus.service = null
        super.onDestroy()
    }

    companion object {
        private const val TAG = "HomeWallService"
        private const val CHANNEL_ID = "homewall_kiosk_service"
        private const val NOTIF_ID = 1001

        fun ensureStarted(context: Context) {
            val intent = Intent(context, KioskForegroundService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
