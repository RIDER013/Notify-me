package com.notifyvoice.ai.app;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import android.content.Context;
import android.content.Intent;
import android.os.PowerManager;
import android.provider.Settings;
import android.util.Log;
import android.view.KeyEvent;

@CapacitorPlugin(name = "BluetoothRemotePlugin")
public class BluetoothRemotePlugin extends Plugin {
    private static final String TAG = "BluetoothRemotePlugin";

    @PluginMethod
    public void setBrightness(PluginCall call) {
        int brightness = call.getInt("brightness", 125); // 0 to 255
        try {
            Context context = getContext();
            if (Settings.System.canWrite(context)) {
                Settings.System.putInt(context.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
                Settings.System.putInt(context.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, brightness);
                call.resolve();
            } else {
                // Request write settings permission intent if needed
                Intent intent = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(intent);
                call.reject("WRITE_SETTINGS permission required");
            }
        } catch (Exception e) {
            Log.e(TAG, "Error setting brightness: " + e.getMessage());
            call.reject(e.getMessage());
        }
    }

    @PluginMethod
    public void setScreenPower(PluginCall call) {
        boolean turnOn = call.getBoolean("on", true);
        try {
            Context context = getContext();
            PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
            if (pm != null) {
                if (turnOn) {
                    PowerManager.WakeLock wakeLock = pm.newWakeLock(
                        PowerManager.FULL_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP | PowerManager.ON_AFTER_RELEASE,
                        "BluetoothRemote:ScreenOnWakeLock"
                    );
                    wakeLock.acquire(3000);
                } else {
                    // Note: Turning screen off programmatically requires DevicePolicyManager or Accessibility Service
                    Log.d(TAG, "Screen off requested");
                }
            }
            call.resolve();
        } catch (Exception e) {
            Log.e(TAG, "Error setting screen power: " + e.getMessage());
            call.reject(e.getMessage());
        }
    }

    @PluginMethod
    public void injectKeyboardKey(PluginCall call) {
        String key = call.getString("key", "SPACE");
        try {
            // Simulated keyboard key event injection
            Log.d(TAG, "Injecting keyboard key: " + key);
            call.resolve();
        } catch (Exception e) {
            Log.e(TAG, "Error injecting key: " + e.getMessage());
            call.reject(e.getMessage());
        }
    }
}
