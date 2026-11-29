package com.wakeup.app

import android.Manifest
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.webkit.JavascriptInterface
import android.widget.Toast
import com.getcapacitor.BridgeActivity

class MainActivity : BridgeActivity() {

    private lateinit var devicePolicyManager: DevicePolicyManager
    private lateinit var adminComponent: ComponentName

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        devicePolicyManager = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        adminComponent = ComponentName(this, WakeUpAdminReceiver::class.java)

        // Add JavaScript Bridge to connect the React Native / Web UI toggle and permission checks
        bridge?.webView?.let { webView ->
            webView.settings.javaScriptEnabled = true
            webView.addJavascriptInterface(WakeUpNativeBridge(this), "WakeUpBridge")
        }

        // Check sequential permissions on first open
        checkSequentialPermissionsOnFirstOpen()
    }

    private fun checkSequentialPermissionsOnFirstOpen() {
        val prefs = getSharedPreferences(WakeUpService.PREF_NAME, Context.MODE_PRIVATE)
        val permissionsChecked = prefs.getBoolean("permissions_checked", false)

        if (!permissionsChecked) {
            // Step 1: Device Admin
            if (!devicePolicyManager.isAdminActive(adminComponent)) {
                Toast.makeText(this, "Please enable Device Admin for Face-Down Lock", Toast.LENGTH_LONG).show()
                try {
                    val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                        putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
                        putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Required to turn off screen when placed face down.")
                    }
                    startActivity(intent)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                return
            }

            // Step 2: Battery Optimization
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
                if (!powerManager.isIgnoringBatteryOptimizations(packageName)) {
                    Toast.makeText(this, "Please allow ignore battery optimization for background sensors", Toast.LENGTH_LONG).show()
                    try {
                        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                            data = Uri.parse("package:$packageName")
                        }
                        startActivity(intent)
                    } catch (e: Exception) {
                        try {
                            val fallback = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                            startActivity(fallback)
                        } catch (ex: Exception) {
                            ex.printStackTrace()
                        }
                    }
                    return
                }
            }

            // Step 3: Notifications (Android 13+)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
                    return
                }
            }

            // All permissions granted
            prefs.edit().putBoolean("permissions_checked", true).apply()
        }
    }

    class WakeUpNativeBridge(private val activity: MainActivity) {
        @JavascriptInterface
        fun setServiceEnabled(enabled: Boolean) {
            val prefs = activity.getSharedPreferences(WakeUpService.PREF_NAME, Context.MODE_PRIVATE)
            prefs.edit().putBoolean(WakeUpService.PREF_ENABLED, enabled).apply()

            val serviceIntent = Intent(activity, WakeUpService::class.java)
            if (enabled) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    activity.startForegroundService(serviceIntent)
                } else {
                    activity.startService(serviceIntent)
                }
            } else {
                serviceIntent.action = WakeUpService.ACTION_STOP
                activity.startService(serviceIntent)
            }
        }

        @JavascriptInterface
        fun isServiceEnabled(): Boolean {
            val prefs = activity.getSharedPreferences(WakeUpService.PREF_NAME, Context.MODE_PRIVATE)
            return prefs.getBoolean(WakeUpService.PREF_ENABLED, true)
        }

        @JavascriptInterface
        fun openAutoStartSettings() {
            try {
                // Tecno / Infinix / Itel / Xiaomi / Oppo / Vivo auto-start intent intents
                val intents = arrayOf(
                    Intent().setComponent(ComponentName("com.tecno.android.launcher", "com.tecno.android.launcher.settings.AutoStartSettings")),
                    Intent().setComponent(ComponentName("com.android.settings", "com.android.settings.Settings\$AppAutostartActivity")),
                    Intent().setComponent(ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")),
                    Intent().setComponent(ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity")),
                    Intent().setComponent(ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.PurificationTabActivity")),
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).setData(Uri.parse("package:${activity.packageName}"))
                )

                var opened = false
                for (intent in intents) {
                    try {
                        activity.startActivity(intent)
                        opened = true
                        break
                    } catch (e: Exception) {
                        // try next
                    }
                }
                if (!opened) {
                    val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).setData(Uri.parse("package:${activity.packageName}"))
                    activity.startActivity(fallback)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
