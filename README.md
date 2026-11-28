# RIDER Lift Wake

**RIDER Lift Wake** is a native Android application built in Kotlin that detects physical pickup and movement when the phone screen is OFF and automatically wakes the screen. The primary purpose is to reduce wear and tear on the physical power button.

---

## Features

- **Motion & Pickup Detection**: Utilizes device Accelerometer and Gyroscope sensors to detect when the user lifts or picks up the phone.
- **Automatic Screen Wake**: Activates screen using `PowerManager.WakeLock` (`ACQUIRE_CAUSES_WAKEUP`) when valid pickup gestures occur.
- **Sensitivity Settings**: Adjustable sensitivity levels (Low, Medium, High) to filter out pocket jitter and prevent accidental wakeups.
- **Background Foreground Service**: Persistent foreground service with a low-priority notification to ensure reliable motion monitoring while the screen is off.
- **Boot Restart**: Automatically resumes background monitoring after device reboot via `BootReceiver`.
- **Battery Awareness**: Built-in battery optimization exemption checks and direct request helper to prevent the OS from killing the sensor listener service.
- **Sensor Diagnostics**: Real-time sensor availability checker displaying accelerometer and gyroscope status.
- **RIDER-Branded Dark UI**: Clean, modern dark-mode dashboard tailored for seamless user experience.

---

## Architecture & Source Files

- **`MainActivity.kt`**: RIDER-branded control dashboard managing user preferences, sensitivity, battery optimization exemption requests, and sensor diagnostics.
- **`LiftWakeService.kt`**: Foreground service listening to hardware accelerometer and gyroscope events when `PowerManager.isInteractive` is false, triggering wake locks upon detecting pickup motion.
- **`BootReceiver.kt`**: Broadcast receiver restarting the background service on system startup.
- **`AndroidManifest.xml`**: Declares required permissions (`WAKE_LOCK`, `FOREGROUND_SERVICE`, `RECEIVE_BOOT_COMPLETED`), service bindings, and broadcast receiver.
- **`activity_main.xml`**: Layout XML defining the dashboard UI.

---

## Required Permissions

- `android.permission.WAKE_LOCK`: Required to wake the device screen.
- `android.permission.FOREGROUND_SERVICE`: Required to run motion detection in the background when the screen is off.
- `android.permission.RECEIVE_BOOT_COMPLETED`: Required to restart background service after reboot.
- `android.permission.HIGH_SAMPLING_RATE_SENSORS`: Required for high-precision accelerometer and gyroscope polling.
- `android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`: Required to prevent aggressive OEM battery managers from terminating the service.

---

## Testing Instructions

1. Open the project in **Android Studio**.
2. Connect an Android test device via USB or start an Android Emulator with sensor support enabled.
3. Build and run the app.
4. Toggle **Enable Lift Wake** ON.
5. Turn off the device screen (lock the phone).
6. Pick up or lift the phone firmly; the screen will automatically wake up.

---

## Known Limitations & Android Compatibility

- **Lock Screen Security**: This app turns on the screen when picked up, but **cannot** bypass device PIN, pattern, or biometric locks (Android operating system security requirement). If a lock screen is enabled, the lock screen will appear upon waking.
- **OEM Aggressive Battery Management**: Certain device manufacturers (such as Xiaomi, Samsung, OnePlus, and Huawei) enforce aggressive background app killing. Users must disable battery optimization for RIDER Lift Wake in system settings for 24/7 background reliability.
- **Hardware Variation**: Sensor sensitivity and responsiveness vary across different Android hardware models.
