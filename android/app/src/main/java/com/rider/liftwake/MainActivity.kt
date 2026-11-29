package com.rider.liftwake

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var switchEnable: SwitchCompat
    private lateinit var btnOpenAccessibility: Button
    private lateinit var sensorManager: SensorManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        switchEnable = findViewById(R.id.switchEnable)
        btnOpenAccessibility = findViewById(R.id.btnOpenAccessibility)
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager

        loadPreferencesAndState()
        setupListeners()
        checkAndRequestPermissions()

        // Check if Accessibility Service is enabled; if not, prompt and open settings automatically
        if (!isAccessibilityServiceEnabled()) {
            Toast.makeText(this, "Please enable 'RIDER Lift Wake' in Accessibility", Toast.LENGTH_LONG).show()
            try {
                val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                startActivity(intent)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun loadPreferencesAndState() {
        val prefs = getSharedPreferences(LiftWakeService.PREF_NAME, Context.MODE_PRIVATE)
        val isEnabled = prefs.getBoolean(LiftWakeService.PREF_ENABLED, true)
        switchEnable.isChecked = isEnabled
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

        btnOpenAccessibility.setOnClickListener {
            try {
                val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                startActivity(intent)
                Toast.makeText(this, "Find 'RIDER Lift Wake' and Turn ON", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(this, "Unable to open Accessibility settings", Toast.LENGTH_SHORT).show()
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
