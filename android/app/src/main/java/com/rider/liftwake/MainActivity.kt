package com.rider.liftwake

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.SensorManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var switchEnable: SwitchCompat
    private lateinit var sensorManager: SensorManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        switchEnable = findViewById(R.id.switchEnable)
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager

        loadPreferencesAndState()
        setupListeners()
        checkAndRequestPermissions()
    }

    private fun loadPreferencesAndState() {
        val prefs = getSharedPreferences(LiftWakeService.PREF_NAME, Context.MODE_PRIVATE)
        val isEnabled = prefs.getBoolean(LiftWakeService.PREF_ENABLED, false)
        switchEnable.isChecked = isEnabled
    }

    private fun setupListeners() {
        switchEnable.setOnCheckedChangeListener { _, isChecked ->
            val prefs = getSharedPreferences(LiftWakeService.PREF_NAME, Context.MODE_PRIVATE)

            if (isChecked) {
                // 1. Check & Request Accessibility Permission first if not enabled
                if (!isAccessibilityServiceEnabled()) {
                    prefs.edit().putBoolean(LiftWakeService.PREF_ENABLED, false).apply()
                    switchEnable.isChecked = false
                    Toast.makeText(this, "Please enable 'RIDER Lift Wake' in Accessibility Settings", Toast.LENGTH_LONG).show()
                    try {
                        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                        startActivity(intent)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                    return@setOnCheckedChangeListener
                }

                // 2. Check & Request Battery Optimization Exemption (Autostart / Background allowance)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
                    if (!powerManager.isIgnoringBatteryOptimizations(packageName)) {
                        try {
                            val batteryIntent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                data = Uri.parse("package:$packageName")
                            }
                            startActivity(batteryIntent)
                        } catch (e: Exception) {
                            try {
                                val fallback = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                startActivity(fallback)
                            } catch (ex: Exception) {
                                ex.printStackTrace()
                            }
                        }
                    }
                }

                // 3. Save enabled state and start background service
                prefs.edit().putBoolean(LiftWakeService.PREF_ENABLED, true).apply()
                val serviceIntent = Intent(this, LiftWakeService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(serviceIntent)
                } else {
                    startService(serviceIntent)
                }
                Toast.makeText(this, "RIDER Lift Wake Activated", Toast.LENGTH_SHORT).show()
            } else {
                // Disable service
                prefs.edit().putBoolean(LiftWakeService.PREF_ENABLED, false).apply()
                val serviceIntent = Intent(this, LiftWakeService::class.java).apply {
                    action = LiftWakeService.ACTION_STOP
                }
                startService(serviceIntent)
                Toast.makeText(this, "RIDER Lift Wake Deactivated", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val expectedService = "$packageName/${LiftWakeAccessibilityService::class.java.name}"
        val enabledServices = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val splitter = android.text.TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        while (splitter.hasNext()) {
            val serviceName = splitter.next()
            if (serviceName.equals(expectedService, ignoreCase = true)) {
                return true
            }
        }
        return false
    }

    private fun checkAndRequestPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }
    }
}
