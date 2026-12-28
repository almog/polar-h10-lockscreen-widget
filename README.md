# Polar H10 Lock-Screen Heart Rate

An Android app that displays live heart rate from a paired Polar H10 chest strap in the app and a widget. On compatible Samsung phones, you can place the widget on the lock screen using Good Lock and LockStar.

The Bluetooth foreground service updates the widget directly. A silent notification provides a **Stop** button in the notification shade. Music and podcast apps keep their normal media controls.

Monitoring starts again after reboot and retries dropped connections every three seconds.

The app waits up to 20 seconds for the first valid reading. After that, five seconds without a valid reading clears the BPM and triggers reconnection. A zero reading, invalid packet, or reported loss of skin contact clears the BPM immediately.

## Requirements

- Android 16 / API 36 or later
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
3. Wait for a live BPM reading in the app.
4. For a Samsung lock screen, install **Good Lock** and its **LockStar** module. Open the lock-screen editor, tap **LockStar → App Widgets → Polar HR Widget**, position the widget and tap **Done**. Anyone who can see the lock screen can see your BPM.
5. Optionally add the widget to your home screen using the standard widget picker.

Tap **Stop** in the app or expand the monitoring notification and tap **Stop**. To resume after stopping from the notification, return to the open app and tap **Start**. A fresh launch starts monitoring automatically when both permissions are granted.

The app selects the first bonded device whose name starts with `Polar H10`. Device selection, heart-rate history, and support for multiple sensors are not implemented.
