package com.wakeup.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.app.Service
import androidx.core.app.NotificationCompat
import kotlin.math.abs

class WakeUpService : Service(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var proximitySensor: Sensor? = null
    private lateinit var powerManager: PowerManager
    private lateinit var devicePolicyManager: DevicePolicyManager
    private lateinit var adminComponent: ComponentName

    private var wakeLock: PowerManager.WakeLock? = null
    private var partialWakeLock: PowerManager.WakeLock? = null

    private var lastX = 0f
    private var lastY = 0f
    private var lastZ = 0f
    private var initialized = false

    private var isProximityCovered = false
    private var lastWakeTime: Long = 0L

    companion object {
        const val CHANNEL_ID = "WakeUpServiceChannel"
        const val NOTIFICATION_ID = 2001
        const val ACTION_STOP = "ACTION_STOP"
        const val PREF_NAME = "WakeUpPrefs"
        const val PREF_ENABLED = "is_enabled"
    }

    override fun onCreate() {
        super.onCreate()
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        proximitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)
        powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        devicePolicyManager = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        adminComponent = ComponentName(this, WakeUpAdminReceiver::class.java)

        // Hold partial wake lock so sensors work while screen is off
        try {
            partialWakeLock = powerManager.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "WakeUp:PartialWakeLock"
            )
            partialWakeLock?.acquire()
        } catch (e: Exception) {
            e.printStackTrace()
        }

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
                "Wake Up Service Active",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps motion and proximity sensors active for Wake Up"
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
            .setContentTitle("Wake Up is Running")
            .setContentText("Listening for pickup, wave & pocket gestures")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    private fun registerSensors() {
        accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
        proximitySensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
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

        val prefs = getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val isEnabled = prefs.getBoolean(PREF_ENABLED, true)
        if (!isEnabled) return

        val isScreenOff = !powerManager.isInteractive

        if (event.sensor.type == Sensor.TYPE_PROXIMITY) {
            val distance = event.values[0]
            val maxRange = proximitySensor?.maximumRange ?: 5.0f
            // If distance is less than maxRange or < 2cm, it's covered (pocket/bag)
            isProximityCovered = distance < maxRange && distance < 2.0f
        } else if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
            val x = event.values[0]
            val y = event.values[1]
            val z = event.values[2]

            // 4. Face down = off (when screen is ON)
            // Flat face down: Z axis pointing straight down (z < -8.5 or z > 8.5 depending on orientation)
            if (!isScreenOff && z < -8.5f) {
                try {
                    if (devicePolicyManager.isAdminActive(adminComponent)) {
                        devicePolicyManager.lockNow()
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                return
            }

            // 1. Pick up to wake & 2. Wave to wake (when screen is OFF)
            if (isScreenOff) {
                // 3. Pocket mode check: Do NOT wake if pocket/bag is covered
                if (isProximityCovered) {
                    return
                }

                if (!initialized) {
                    lastX = x
                    lastY = y
                    lastZ = z
                    initialized = true
                    return
                }

                val deltaX = abs(x - lastX)
                val deltaY = abs(y - lastY)
                val deltaZ = abs(z - lastZ)
                val totalDelta = deltaX + deltaY + deltaZ

                // Cooldown: 2.5 seconds between wakeups
                val currentTime = System.currentTimeMillis()
                val pickupThreshold = 8.5f

                if (totalDelta > pickupThreshold && (currentTime - lastWakeTime > 2500)) {
                    lastWakeTime = currentTime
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
            if (wakeLock == null) {
                val wakeLockFlags = PowerManager.FULL_WAKE_LOCK or
                        PowerManager.ACQUIRE_CAUSES_WAKEUP or
                        PowerManager.ON_AFTER_RELEASE
                wakeLock = powerManager.newWakeLock(wakeLockFlags, "WakeUp:ScreenWakeLock")
            }
            if (wakeLock?.isHeld == false) {
                wakeLock?.acquire(3000L)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onDestroy() {
        super.onDestroy()
        unregisterSensors()
        try {
            if (partialWakeLock?.isHeld == true) {
                partialWakeLock?.release()
            }
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
