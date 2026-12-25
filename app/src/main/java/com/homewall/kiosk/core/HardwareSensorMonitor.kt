package com.homewall.kiosk.core

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

class HardwareSensorMonitor(
    context: Context,
    private val onProximityWake: () -> Unit,
    private val onLightChanged: (Float) -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val proximitySensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)
    private val lightSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)
    private var started = false
    private var proximityWakeEnabled = true

    init {
        KioskState.hasProximitySensor = proximitySensor != null
        KioskState.hasLightSensor = lightSensor != null
    }

    fun start(enableProximityWake: Boolean) {
        proximityWakeEnabled = enableProximityWake
        if (started) return
        proximitySensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
        lightSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
        started = true
    }

    fun stop() {
        if (!started) return
        sensorManager.unregisterListener(this)
        started = false
    }

    fun setProximityWakeEnabled(enabled: Boolean) {
        proximityWakeEnabled = enabled
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_PROXIMITY -> {
                val maxRange = event.sensor.maximumRange
                val value = event.values.firstOrNull() ?: return
                val isNear = value < maxRange.coerceAtLeast(1f) && value <= 5f
                val wasNear = KioskState.proximityNear
                KioskState.proximityNear = isNear
                if (isNear && !wasNear && proximityWakeEnabled) {
                    onProximityWake()
                }
            }
            Sensor.TYPE_LIGHT -> {
                val lux = event.values.firstOrNull() ?: return
                KioskState.ambientLightLux = lux
                onLightChanged(lux)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
