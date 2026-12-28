# Polar H10 Lock-Screen Heart Rate

Android 16 app that displays live heart rate from a paired Polar H10 chest strap on the lock screen.

It runs heart-rate monitoring as a foreground service and publishes the current BPM through a media-style notification, keeping the reading visible from the lock screen while the phone is locked.

The same reading is also available in the companion app and an optional home-screen widget.

Monitoring starts again after reboot and retries dropped connections every three seconds. It can be stopped from the app or the lock-screen media controls.

The app waits up to 20 seconds for the first valid reading. After that, five seconds without a valid reading clears the BPM and triggers reconnection. A zero reading, invalid packet, or reported loss of skin contact clears the BPM immediately.

## Requirements

- Android 16 / API 36 device
- Polar H10 paired through Android Bluetooth settings
- Android SDK 36
- JDK 17

The paired device name must begin with `Polar H10`.

## Build

```bash
./gradlew assembleDebug
```

The debug APK is generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Install it with Android Debug Bridge:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Use

1. Pair the Polar H10 in Android Bluetooth settings.
2. Open the app and grant Bluetooth and notification permissions.
3. Wait for the live BPM reading to appear in the app and lock-screen media notification.
4. Lock the phone and use the media controls to view the reading or stop monitoring.
5. Optionally add the **Heart Rate** widget to the home screen.

If you stop monitoring from the lock screen, return to the open app and tap **Start** to resume. A fresh launch starts monitoring automatically when both permissions are granted.

The app selects the first bonded device whose name starts with `Polar H10`. Device selection, heart-rate history, and support for multiple sensors are not implemented.
