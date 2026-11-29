package com.rider.liftwake

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.webkit.JavascriptInterface
import android.widget.Toast
import com.getcapacitor.BridgeActivity

class MainActivity : BridgeActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Add JavaScript Interface to connect Web UI buttons to Native Android Code
        bridge?.webView?.let { webView ->
            webView.settings.javaScriptEnabled = true
            webView.addJavascriptInterface(NativeBridge(this), "AndroidBridge")
        }

        // Check if Accessibility Service is enabled on first open
        checkAccessibilityOnFirstOpen()
    }

    private fun checkAccessibilityOnFirstOpen() {
        val prefs = getSharedPreferences(LiftWakeService.PREF_NAME, Context.MODE_PRIVATE)
        val isFirstLaunch = prefs.getBoolean("is_first_launch", true)
        if (isFirstLaunch) {
            prefs.edit().putBoolean("is_first_launch", false).apply()
            // Automatically prompt and open accessibility settings
            try {
                val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                startActivity(intent)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    class NativeBridge(private val activity: MainActivity) {
        @JavascriptInterface
        fun openAccessibilitySettings() {
            try {
                val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                activity.startActivity(intent)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        @JavascriptInterface
        fun setServiceEnabled(enabled: Boolean) {
            val prefs = activity.getSharedPreferences(LiftWakeService.PREF_NAME, Context.MODE_PRIVATE)
            prefs.edit().putBoolean(LiftWakeService.PREF_ENABLED, enabled).apply()

            val serviceIntent = Intent(activity, LiftWakeService::class.java)
            if (enabled) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    activity.startForegroundService(serviceIntent)
                } else {
                    activity.startService(serviceIntent)
                }
            } else {
                serviceIntent.action = LiftWakeService.ACTION_STOP
                activity.startService(serviceIntent)
            }
        }

        @JavascriptInterface
        fun isAccessibilityEnabled(): Boolean {
            // Check if accessibility service is enabled
            val prefString = Settings.Secure.getString(
                activity.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            )
            return prefString?.contains(activity.packageName) == true
        }
    }
}
