package com.rider.liftwake

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import kotlin.math.abs
import kotlin.math.sqrt

class LiftWakeService : Service(), SensorEventListener {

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
        const val CHANNEL_ID = "RiderLiftWakeChannel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
        const val PREF_NAME = "RiderLiftPrefs"
        const val PREF_SENSITIVITY = "sensitivity"
        const val PREF_ENABLED = "is_enabled"
    }

    override fun onCreate() {
        super.onCreate()
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        gyroscope = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager

        val wakeLockFlags = PowerManager.FULL_WAKE_LOCK or
                PowerManager.ACQUIRE_CAUSES_WAKEUP or
                PowerManager.ON_AFTER_RELEASE

        wakeLock = powerManager.newWakeLock(wakeLockFlags, "RiderLiftWake:WakeLock")

        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopForeground(true)
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                startForeground(NOTIFICATION_ID, createNotification())
                registerSensors()
            }
        }
        return START_STICKY
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "RIDER Lift Wake Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps motion detection active to wake screen on pickup"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        val notificationIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, notificationIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("RIDER Lift Wake Active")
            .setContentText("Listening for pickup gestures to wake screen")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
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
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return

        // Only process when screen is OFF
        if (powerManager.isInteractive) {
            return
        }

        val prefs = getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val isEnabled = prefs.getBoolean(PREF_ENABLED, true)
        if (!isEnabled) return

        val sensitivity = prefs.getString(PREF_SENSITIVITY, "medium") ?: "medium"
        val threshold = when (sensitivity) {
            "low" -> 16.0f     // Requires stronger lift movement
            "medium" -> 12.5f  // Balanced pickup detection
            "high" -> 9.5f     // Sensitive pickup detection
            else -> 12.5f
        }

        val currentTime = System.currentTimeMillis()
        // Rate limit checks to every 80ms
        if (currentTime - lastCheckTime < 80) return
        lastCheckTime = currentTime

        if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
            val x = event.values[0]
            val y = event.values[1]
            val z = event.values[2]

            // Calculate delta acceleration from gravity/previous reading
            val deltaX = abs(x - lastAccX)
            val deltaY = abs(y - lastAccY)
            val deltaZ = abs(z - lastAccZ)

            lastAccX = x
            lastAccY = y
            lastAccZ = z

            val totalMovement = sqrt((deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ).toDouble()).toFloat()

            // Detect pickup tilt/lift motion (upward acceleration change combined with orientation shift)
            if (totalMovement > threshold) {
                triggerScreenWake()
            }
        } else if (event.sensor.type == Sensor.TYPE_GYROSCOPE) {
            val rx = event.values[0]
            val ry = event.values[1]
            val rz = event.values[2]

            val rotationMagnitude = sqrt((rx * rx + ry * ry + rz * rz).toDouble()).toFloat()
            val gyroThreshold = when (sensitivity) {
                "low" -> 3.5f
                "medium" -> 2.5f
                "high" -> 1.5f
                else -> 2.5f
            }

            if (rotationMagnitude > gyroThreshold && !powerManager.isInteractive) {
                triggerScreenWake()
            }
        }
    }

    private fun triggerScreenWake() {
        try {
            if (wakeLock?.isHeld == false) {
                wakeLock?.acquire(3000L) // Acquire wake lock for 3 seconds to wake screen
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Not required
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterSensors()
        if (wakeLock?.isHeld == true) {
            wakeLock?.release()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
