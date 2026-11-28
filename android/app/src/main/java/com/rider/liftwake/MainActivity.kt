package com.rider.liftwake

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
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
        val isEnabled = prefs.getBoolean(LiftWakeService.PREF_ENABLED, false) // Default to false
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
                    contextStartService(serviceIntent)
                }
                Toast.makeText(this, "RIDER Lift Wake Enabled", Toast.LENGTH_SHORT).show()
            } else {
                serviceIntent.action = LiftWakeService.ACTION_STOP
                startService(serviceIntent)
                Toast.makeText(this, "RIDER Lift Wake Disabled", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun contextStartService(intent: Intent) {
        startService(intent)
    }

    private fun checkAndRequestPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }
    }
}
