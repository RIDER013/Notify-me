package com.rider.liftwake

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Button
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var switchEnable: SwitchCompat
    private lateinit var radioGroupSensitivity: RadioGroup
    private lateinit var rbLow: RadioButton
    private lateinit var rbMedium: RadioButton
    private lateinit var rbHigh: RadioButton
    private lateinit var tvSensorStatus: TextView
    private lateinit var tvBatteryStatus: TextView
    private lateinit var btnBatteryExemption: Button
    private lateinit var tvLimitations: TextView

    private lateinit var sensorManager: SensorManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        switchEnable = findViewById(R.id.switchEnable)
        radioGroupSensitivity = findViewById(R.id.radioGroupSensitivity)
        rbLow = findViewById(R.id.rbLow)
        rbMedium = findViewById(R.id.rbMedium)
        rbHigh = findViewById(R.id.rbHigh)
        tvSensorStatus = findViewById(R.id.tvSensorStatus)
        tvBatteryStatus = findViewById(R.id.tvBatteryStatus)
        btnBatteryExemption = findViewById(R.id.btnBatteryExemption)
        tvLimitations = findViewById(R.id.tvLimitations)

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager

        loadPreferencesAndState()
        setupListeners()
        checkSensorsAndBattery()
        checkAndRequestPermissions()
    }

    private fun loadPreferencesAndState() {
        val prefs = getSharedPreferences(LiftWakeService.PREF_NAME, Context.MODE_PRIVATE)
        val isEnabled = prefs.getBoolean(LiftWakeService.PREF_ENABLED, true)
        switchEnable.isChecked = isEnabled

        val sensitivity = prefs.getString(LiftWakeService.PREF_SENSITIVITY, "medium")
        when (sensitivity) {
            "low" -> rbLow.isChecked = true
            "high" -> rbHigh.isChecked = true
            else -> rbMedium.isChecked = true
        }
    }

    private fun setupListeners() {
        switchEnable.setOnCheckedChangeListener { _, isChecked ->
            val prefs = getSharedPreferences(LiftWakeService.PREF_NAME, Context.MODE_PRIVATE)
            prefs.edit().putBoolean(LiftWakeService.PREF_ENABLED, isChecked).apply()

            val serviceIntent = Intent(this, LiftWakeService::class.java)
            if (isChecked) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(serviceIntent)
                } else {
                    startService(serviceIntent)
                }
                Toast.makeText(this, "RIDER Lift Wake Enabled", Toast.LENGTH_SHORT).show()
            } else {
                serviceIntent.action = LiftWakeService.ACTION_STOP
                startService(serviceIntent)
                Toast.makeText(this, "RIDER Lift Wake Disabled", Toast.LENGTH_SHORT).show()
            }
        }

        radioGroupSensitivity.setOnCheckedChangeListener { _, checkedId ->
            val sensitivity = when (checkedId) {
                R.id.rbLow -> "low"
                R.id.rbHigh -> "high"
                else -> "medium"
            }
            val prefs = getSharedPreferences(LiftWakeService.PREF_NAME, Context.MODE_PRIVATE)
            prefs.edit().putString(LiftWakeService.PREF_SENSITIVITY, sensitivity).apply()
            Toast.makeText(this, "Sensitivity set to $sensitivity", Toast.LENGTH_SHORT).show()
        }

        btnBatteryExemption.setOnClickListener {
            try {
                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(intent)
            } catch (e: Exception) {
                // Fallback to battery settings
                try {
                    val fallbackIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                    startActivity(fallbackIntent)
                } catch (ex: Exception) {
                    Toast.makeText(this, "Unable to open battery settings", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun checkSensorsAndBattery() {
        val accel = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val gyro = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

        val accelStatus = if (accel != null) "Available (${accel.vendor})" else "Not Available"
        val gyroStatus = if (gyro != null) "Available (${gyro.vendor})" else "Not Available"

        tvSensorStatus.text = "Accelerometer: $accelStatus\nGyroscope: $gyroStatus"

        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        val isIgnoringBattery = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            powerManager.isIgnoringBatteryOptimizations(packageName)
        } else {
            true
        }

        if (isIgnoringBattery) {
            tvBatteryStatus.text = "Battery Optimization: Exempted (Background service stable)"
            btnBatteryExemption.isEnabled = false
            btnBatteryExemption.text = "Exempted from Battery Optimization"
        } else {
            tvBatteryStatus.text = "Battery Optimization: Active (May restrict wake service)"
            btnBatteryExemption.isEnabled = true
            btnBatteryExemption.text = "Request Battery Exemption"
        }

        tvLimitations.text = "• Works best when screen is OFF and phone is picked up from a flat surface or pocket.\n" +
                "• Does NOT bypass device PIN / Pattern / Biometric lock security (Android OS security requirement).\n" +
                "• Some OEM power management (Xiaomi, Samsung, OnePlus) may require disabling battery restrictions manually."
    }

    private fun checkAndRequestPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }

        // Start service if enabled
        val prefs = getSharedPreferences(LiftWakeService.PREF_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(LiftWakeService.PREF_ENABLED, true)) {
            val serviceIntent = Intent(this, LiftWakeService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent)
            } else {
                startService(serviceIntent)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        checkSensorsAndBattery()
    }
}
