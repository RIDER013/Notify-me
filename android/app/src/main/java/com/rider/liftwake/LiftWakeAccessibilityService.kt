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
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
        val prefs = getSharedPreferences("LiftWakePrefs", Context.MODE_PRIVATE)
        val sensitivity = prefs.getString("sensitivity", "medium")
        Toast.makeText(this, "LiftWake Service Started ($sensitivity)", Toast.LENGTH_SHORT).show()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    }

    override fun onInterrupt() {
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_ACCELEROMETER) {
            val prefs = getSharedPreferences("LiftWakePrefs", Context.MODE_PRIVATE)
            val isEnabled = prefs.getBoolean("is_enabled", true)
            if (!isEnabled) return

            val sensitivityStr = prefs.getString("sensitivity", "medium") ?: "medium"
            val threshold = when (sensitivityStr.lowercase()) {
                "low" -> 15.0f
                "high" -> 5.0f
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
        powerManager?.let {
            if (!it.isInteractive) {
                wakeLock = it.newWakeLock(
                    PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                    "LiftWake:WakeLock"
                )
                wakeLock?.acquire(3000)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
    }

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
