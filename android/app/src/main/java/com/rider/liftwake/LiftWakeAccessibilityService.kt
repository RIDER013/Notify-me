package com.rider.liftwake

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.PowerManager
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import kotlin.math.abs

class LiftWakeAccessibilityService : AccessibilityService(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var powerManager: PowerManager? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private var lastX = 0f
    private var lastY = 0f
    private var lastZ = 0f
    private var lastUpdate: Long = 0

    override fun onCreate() {
        super.onCreate()
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager

        val wakeLockFlags = PowerManager.FULL_WAKE_LOCK or
                PowerManager.ACQUIRE_CAUSES_WAKEUP or
                PowerManager.ON_AFTER_RELEASE

        wakeLock = powerManager?.newWakeLock(wakeLockFlags, "RiderLiftWake:AccessibilityWakeLock")
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
        val prefs = getSharedPreferences(LiftWakeService.PREF_NAME, Context.MODE_PRIVATE)
        val sensitivity = prefs.getString(LiftWakeService.PREF_SENSITIVITY, "medium")
        Toast.makeText(this, "RIDER Lift Wake Service Connected ($sensitivity)", Toast.LENGTH_SHORT).show()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_ACCELEROMETER) {
            val prefs = getSharedPreferences(LiftWakeService.PREF_NAME, Context.MODE_PRIVATE)
            val isEnabled = prefs.getBoolean(LiftWakeService.PREF_ENABLED, true)
            if (!isEnabled) return

            val sensitivityStr = prefs.getString(LiftWakeService.PREF_SENSITIVITY, "medium") ?: "medium"
            val threshold = when (sensitivityStr.lowercase()) {
                "low" -> 14.0f
                "high" -> 6.0f
                else -> 10.0f
            }

            val x = event.values[0]
            val y = event.values[1]
            val z = event.values[2]

            val curTime = System.currentTimeMillis()
            if ((curTime - lastUpdate) > 100) {
                val diffTime = (curTime - lastUpdate)
                lastUpdate = curTime

                val speed = abs(x + y + z - lastX - lastY - lastZ) / diffTime * 10000

                if (speed > threshold) {
                    wakeUpScreen()
                }

                lastX = x
                lastY = y
                lastZ = z
            }
        }
    }

    private fun wakeUpScreen() {
        try {
            powerManager?.let { pm ->
                if (!pm.isInteractive) {
                    if (wakeLock?.isHeld == false) {
                        wakeLock?.acquire(3000L)
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onDestroy() {
        super.onDestroy()
        sensorManager.unregisterListener(this)
        wakeLock?.let {
            if (it.isHeld) {
                it.release()
            }
        }
    }
}
