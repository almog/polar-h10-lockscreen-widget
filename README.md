# Polar H10 Lock-Screen Heart Rate

See live heart rate from a paired Polar H10 chest strap. A Samsung LockStar widget gives you a quick glance at your BPM. Open Workout Mode anytime for large, full-screen digits over the lock screen. Both displays can run together.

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
4. You can add a widget and open the workout display independently. Anyone who can see either display can see your heart rate.

### LockStar widget

On a compatible Samsung phone, install **Good Lock** and **LockStar**. In the lock-screen editor, tap **LockStar → App Widgets → Polar HR Widget**, position the widget and tap **Done**. You only need to place it once. You can review these steps under **LockStar setup guide** in the app. The home screen widget is also available through the standard widget picker.

### Workout Mode

Under **Workout Mode**, tap **Open full screen**. Leave this screen in front when you lock the phone. Waking the phone shows your BPM over the lock screen without unlocking it. **Keep screen on** is enabled by default while the display is open. Turn it off before opening full screen to use the normal screen timeout. The app remembers this setting.

**Exit workout** or Back closes the display. Monitoring continues and any placed widgets keep updating. You can use Workout Mode without LockStar. It only displays live readings and does not record workouts.

### Stop monitoring

Tap **Stop monitoring** in the app or expand the monitoring notification and tap **Stop**. This also closes the workout display. To resume after stopping from the notification, return to the open app and tap **Start monitoring**. A fresh launch starts monitoring automatically when both permissions are granted.

The app selects the first bonded device whose name starts with `Polar H10`. Device selection, heart-rate history, and support for multiple sensors are not implemented.

## Icons

The notification and launcher use [Activity](https://lucide.dev/icons/activity) and [Heart Pulse](https://lucide.dev/icons/heart-pulse) from Lucide, adapted for Android. The app includes the [ISC license](app/src/main/assets/licenses/lucide.txt).
