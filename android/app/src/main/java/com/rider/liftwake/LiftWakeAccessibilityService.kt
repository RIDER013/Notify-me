package com.rider.liftwake

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.PowerManager
import kotlin.math.abs
import kotlin.math.sqrt

class LiftWakeAccessibilityService : AccessibilityService(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var gyroscope: Sensor? = null
    private lateinit var powerManager: PowerManager
    private var wakeLock: PowerManager.WakeLock? = null

    private var lastCheckTime: Long = 0L
    private var lastAccX = 0f
    private var lastAccY = 0f
    private var lastAccZ = 0f

    companion object {
        var instance: LiftWakeAccessibilityService? = null
            private set
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        gyroscope = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager

        val wakeLockFlags = PowerManager.FULL_WAKE_LOCK or
                PowerManager.ACQUIRE_CAUSES_WAKEUP or
                PowerManager.ON_AFTER_RELEASE

        wakeLock = powerManager.newWakeLock(wakeLockFlags, "RiderLiftWake:AccessibilityWakeLock")

        registerSensors()
    }

    private fun registerSensors() {
        accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
        gyroscope?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    private fun unregisterSensors() {
        try {
            sensorManager.unregisterListener(this)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return

        // Only process when screen is OFF
        if (powerManager.isInteractive) {
            return
        }

        val prefs = getSharedPreferences(LiftWakeService.PREF_NAME, Context.MODE_PRIVATE)
        val isEnabled = prefs.getBoolean(LiftWakeService.PREF_ENABLED, false)
        if (!isEnabled) return

        val sensitivity = prefs.getString(LiftWakeService.PREF_SENSITIVITY, "medium") ?: "medium"
        val threshold = when (sensitivity) {
            "low" -> 14.0f
            "medium" -> 10.5f
            "high" -> 7.5f
            else -> 10.5f
        }

        val currentTime = System.currentTimeMillis()
        if (currentTime - lastCheckTime < 70) return
        lastCheckTime = currentTime

        if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
            val x = event.values[0]
            val y = event.values[1]
            val z = event.values[2]

            val deltaX = abs(x - lastAccX)
            val deltaY = abs(y - lastAccY)
            val deltaZ = abs(z - lastAccZ)

            lastAccX = x
            lastAccY = y
            lastAccZ = z

            val totalMovement = sqrt((deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ).toDouble()).toFloat()

            if (totalMovement > threshold) {
                triggerScreenWake()
            }
        }
    }

    private fun triggerScreenWake() {
        try {
            if (wakeLock?.isHeld == false) {
                wakeLock?.acquire(3000L)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Not required
    }

    override fun onInterrupt() {
        unregisterSensors()
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
        unregisterSensors()
        if (wakeLock?.isHeld == true) {
            wakeLock?.release()
        }
    }
}
