# Polar H10 Lock-Screen Heart Rate

See your heart rate from a paired Polar H10 chest strap without unlocking your phone. Use a Samsung LockStar widget for a quick glance or open Workout Mode for large, full-screen digits. Both displays can run together.

The app keeps monitoring in the background. A silent notification provides a **Stop** button in the notification shade. Music and podcast apps keep their normal media controls.

## Screenshots

<table>
  <tr>
    <th width="33%">Main screen</th>
    <th width="33%">LockStar widget</th>
    <th width="33%">Workout Mode</th>
  </tr>
  <tr>
    <td><a href="docs/screenshots/app.png"><img src="docs/screenshots/app.png" width="240" alt="Polar H10 reading, Keep screen on switch, and monitoring controls"></a></td>
    <td><a href="docs/screenshots/lockstar.png"><img src="docs/screenshots/lockstar.png" width="240" alt="Heart rate widget below the clock on a Samsung lock screen"></a></td>
    <td><a href="docs/screenshots/workout.png"><img src="docs/screenshots/workout.png" width="240" alt="Large full-screen heart rate above the Exit workout button"></a></td>
  </tr>
</table>

All three screenshots show the same sample reading of 128 BPM.

## Requirements

- Android 16 / API 36 or later
- A Polar H10 paired in Android Bluetooth settings
- For the lock-screen widget, a compatible Samsung phone with Good Lock and LockStar

## Build

With JDK 17 and Android SDK 36 installed, build the debug APK.

```bash
./gradlew assembleDebug
```

Install the APK on a connected phone with Android Debug Bridge.

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Use

1. Pair the Polar H10 in Android Bluetooth settings. The app uses the first paired device whose name begins with `Polar H10`.
2. Open the app and grant Bluetooth and notification permissions.
3. Wait for a live BPM reading in the app.

### LockStar widget

On a compatible Samsung phone, install **Good Lock** and **LockStar**. In the lock-screen editor, tap **LockStar → App Widgets → Polar HR Widget**, position the widget and tap **Done**. You only need to place it once. You can review these steps under **LockStar setup guide** in the app. The home screen widget is also available through the standard widget picker.

### Workout Mode

Under **Workout Mode**, tap **Open full screen**. Leave this screen in front when you lock the phone. Waking the phone shows your BPM over the lock screen without unlocking it. **Keep screen on** is enabled by default while the display is open. Turn it off before opening full screen to use the normal screen timeout. The app remembers this setting.

**Exit workout** or Back closes the display. Monitoring continues and any placed widgets keep updating. You can use Workout Mode without LockStar. It only displays live readings and does not record workouts.

### Stop and restart monitoring

Tap **Stop monitoring** in the app or expand the monitoring notification and tap **Stop**. Either action closes the workout display and replaces the reading on each widget with `--`.

If the app is still open, tap **Start monitoring** to resume. Monitoring starts automatically on a fresh launch or after reboot when both permissions are granted.

### Reconnection

The app waits up to 20 seconds for the first valid reading. After that, five seconds without a valid reading clears the BPM and triggers reconnection. A zero reading, truncated heart-rate value, or reported loss of skin contact clears the BPM immediately. The app waits three seconds before each retry.

## Project details

The app supports one sensor at a time and does not store heart-rate history. See the [requirements](requirements.md) and [implementation notes](implementation.md) for display behavior, connection handling, and tests.

## Icons

The notification and launcher use [Activity](https://lucide.dev/icons/activity) and [Heart Pulse](https://lucide.dev/icons/heart-pulse) from Lucide, adapted for Android. The app includes the [ISC license](app/src/main/assets/licenses/lucide.txt).
