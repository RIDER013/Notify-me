package com.wakeup.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_QUICKBOOT_POWERON) {
            val prefs = context.getSharedPreferences(WakeUpService.PREF_NAME, Context.MODE_PRIVATE)
            val isEnabled = prefs.getBoolean(WakeUpService.PREF_ENABLED, true)

            if (isEnabled) {
                val serviceIntent = Intent(context, WakeUpService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(serviceIntent)
                } else {
                    context.startService(serviceIntent)
                }
            }
        }
    }
}
