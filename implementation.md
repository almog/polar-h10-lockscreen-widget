# How Polar HR Widget works

The app uses Android's Bluetooth Low Energy (BLE) APIs to read a paired Polar H10. One foreground service owns the connection, so opening Workout Mode or adding another widget does not start a second connection.

See the [requirements](requirements.md) for expected behavior and the [README](README.md#build) for build and setup instructions.

## From strap to screen

```mermaid
flowchart TD
    H10[Polar H10] -->|Heart Rate Measurement| Service[BleConnectionService]
    Service -->|Publish state| Repository[HeartRateRepository]
    Service -->|Update all instances| Widget[HeartRateWidget]
    Repository -->|StateFlow| VM[MainViewModel]
    VM --> Main[Main screen]
    VM --> Workout[Workout Mode]
    Repository -.->|Current state on widget placement| Widget
    Widget -->|RemoteViews| Host[Home screen or Samsung LockStar]
```

[HrApplication](app/src/main/kotlin/com/polarhrwidget/HrApplication.kt) owns a single [HeartRateRepository](app/src/main/kotlin/com/polarhrwidget/data/HeartRateRepository.kt). It holds only the latest [HrState](app/src/main/kotlin/com/polarhrwidget/data/HrState.kt) in memory. Both activities observe the same flow through their own [MainViewModel](app/src/main/kotlin/com/polarhrwidget/ui/MainViewModel.kt).

## Starting and stopping

[MainActivity](app/src/main/kotlin/com/polarhrwidget/ui/MainActivity.kt) requests Bluetooth and notification access on a fresh launch. It rechecks both permissions on resume so granting access in Settings can start monitoring. Restoring an existing screen respects a previous **Stop** action. [BootReceiver](app/src/main/kotlin/com/polarhrwidget/service/BootReceiver.kt) also starts the service after boot if both permissions are granted.

The [manifest](app/src/main/AndroidManifest.xml) declares the following permissions.

| Permission | Use |
| --- | --- |
| `BLUETOOTH_CONNECT` | Read paired devices and connect to the strap. |
| `POST_NOTIFICATIONS` | Show the monitoring notification and its **Stop** action. |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_CONNECTED_DEVICE` | Maintain the BLE connection in a `connectedDevice` foreground service. |
| `RECEIVE_BOOT_COMPLETED` | Receive the system boot broadcast. |

[BleConnectionService](app/src/main/kotlin/com/polarhrwidget/service/BleConnectionService.kt) posts a silent, low-importance notification with `VISIBILITY_SECRET`. It shows that monitoring is active and offers a **Stop** action. Tapping the notification returns to the app controls. The service never creates a media session.

Both stop controls cancel pending work, close the active connection, publish `Stopped`, and clear every widget. **Stop monitoring** in the app also finishes the main activity. Stopping from the notification leaves **Start monitoring** available if the main screen is still open.

## Bluetooth connection and recovery

1. Find the first device in `BluetoothAdapter.bondedDevices` whose name starts with `Polar H10`. Pairing happens in Android settings. The app does not scan for nearby devices or extract a sensor ID.
2. Call `connectGatt` with the LE transport and discover the Heart Rate service (`0x180D`).
3. Enable notifications for Heart Rate Measurement (`0x2A37`) and write the Client Characteristic Configuration descriptor (`0x2902`).
4. Pass measurement callbacks from the active connection to [HeartRateStream](app/src/main/kotlin/com/polarhrwidget/service/HeartRateStream.kt). [HeartRateMeasurementParser](app/src/main/kotlin/com/polarhrwidget/service/HeartRateMeasurementParser.kt) reads the flags and decodes an unsigned 8-bit or little-endian 16-bit BPM value.

GATT callbacks, timeouts, and shutdown run on the main thread. The stream tracks the current GATT instance so late readings from a closed connection cannot overwrite a newer reading.

| Event | State and recovery |
| --- | --- |
| Connection attempt starts | `Connecting`. Allow 20 seconds for the first valid reading. |
| Valid reading arrives | `Connected(bpm)`. Restart the five-second timer even if the value is unchanged. |
| Zero BPM, truncated measurement, or loss of contact reported by a sensor that supports contact detection | `NoSignal`. Clear the digits immediately and keep the existing deadline. A valid reading can still restore the display. |
| Strap missing, connection failure, disconnect, or timeout | `Disconnected`. Close any active connection and schedule another attempt in three seconds. |
| Monitoring stops | `Stopped`. Cancel the timeout and any pending retry. |

The service skips duplicate state updates **after** the stream has refreshed its timer. A steady pulse therefore keeps the connection alive without redundant widget updates.

## Displays

- [MonitorScreen](app/src/main/kotlin/com/polarhrwidget/ui/MonitorScreen.kt) uses Jetpack Compose to show the reading, connection or permission status, and monitoring controls. The LockStar setup guide and **Open full screen** action are independent.
- [WorkoutActivity](app/src/main/kotlin/com/polarhrwidget/ui/WorkoutActivity.kt) is the only activity with `showWhenLocked`. It leaves the keyguard in place. [HeartRateDisplay](app/src/main/kotlin/com/polarhrwidget/ui/HeartRateDisplay.kt) sizes the digits to the window. The layout reserves space for navigation buttons even when hidden.
- **Keep screen on** defaults to enabled. The view model saves the setting in private shared preferences. Workout Mode reads it on launch and applies `FLAG_KEEP_SCREEN_ON` to its window. Back and **Exit workout** finish only this activity. A transition to `Stopped` closes it even in the background.
- [HeartRateWidget](app/src/main/kotlin/com/polarhrwidget/widget/HeartRateWidget.kt) uses [RemoteViews](app/src/main/res/layout/widget_heart_rate.xml) and `AppWidgetManager`. The service updates all instances on state changes. Android's `onUpdate` callback reads the current repository value when a host requests a refresh. The [widget provider](app/src/main/res/xml/heart_rate_widget_info.xml) disables periodic polling. Only `Connected` displays digits. Other states show `--`.

## Tests

Run the [parser and stream tests](app/src/test/kotlin/com/polarhrwidget/service) locally. They cover packet formats, contact loss, timeouts, repeated readings, and callbacks after shutdown.

```sh
./gradlew testDebugUnitTest
```

With an Android 16 or newer device or emulator connected, run the [instrumented tests](app/src/androidTest/kotlin/com/polarhrwidget). They exercise Workout Mode, navigation insets, the keep-screen-on preference, and three-digit widget sizing. These tests use sample readings and do not require a strap.

```sh
./gradlew connectedDebugAndroidTest
```
