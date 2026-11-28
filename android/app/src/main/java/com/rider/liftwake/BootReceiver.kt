package com.rider.liftwake

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_QUICKBOOT_POWERON) {
            val prefs = context.getSharedPreferences(LiftWakeService.PREF_NAME, Context.MODE_PRIVATE)
            val isEnabled = prefs.getBoolean(LiftWakeService.PREF_ENABLED, false)

            if (isEnabled) {
                val serviceIntent = Intent(context, LiftWakeService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(serviceIntent)
                } else {
                    context.startService(serviceIntent)
                }
            }
        }
    }
}
