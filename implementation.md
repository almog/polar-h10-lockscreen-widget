# Design Document: Polar H10 Heart Rate Widget
**Target: Samsung Galaxy S25 / One UI 8.0 / Android 16**
**Scope: MVP**

---

## Goals

Display live Polar H10 heart rate in the app, in a Samsung LockStar widget and full-screen over the lock screen during workouts.

---

## System Architecture

```
┌─────────────────────────────────────────────────────────┐
│                        Android App                       │
│                                                         │
│  ┌──────────────────────────────────────────────────┐   │
│  │          BleConnectionService (Foreground)        │   │
│  │                                                   │   │
│  │   PolarBleSDK ──► StateFlow<HrState>              │   │
│  └────────────────────────┬─────────────────────────┘   │
│                           │                             │
│             ┌─────────────┴──────────────┐              │
│             ▼                            ▼              │
│  ┌─────────────────────┐    ┌────────────────────────┐  │
│  │  HeartRateWidget    │    │   MainActivity          │  │
│  │  (AppWidget)        │    │   WorkoutActivity       │  │
│  └─────────────────────┘    └────────────────────────┘  │
└─────────────────────────────────────────────────────────┘
              │ BLE (Polar SDK, 1s interval)
    ┌─────────┴──────────┐
    │   Polar H10 Band   │  ← paired via Android Bluetooth Settings
    └────────────────────┘
```

---

## Component Breakdown

### 1. `BleConnectionService` — Foreground Service
- Starts automatically on device boot and on app launch
- On start: queries Android's bonded BLE devices, identifies the Polar H10 by device name prefix "Polar H10"
- Extracts device ID from the bonded device name (e.g. "Polar H10 A1B2C3" → "A1B2C3")
- Connects via Polar SDK and subscribes to HR characteristic (1s cadence)
- Emits `StateFlow<HrState>` — `Connecting`, `Connected(bpm: Int)`, or `Disconnected`
- Pushes widget updates every time HR changes (~1s)
- Maintains one persistent silent notification (required by Android for foreground services)
- On BLE drop: auto-reconnects after 3 seconds (appropriate for running use case)

### 2. `HeartRateWidget` — AppWidget (Lock Screen + Home Screen)
- Single `RemoteViews` layout: large BPM number, small unit label
- Registered as a standard AppWidget and available in the Samsung lock-screen editor under LockStar → App Widgets
- Updated directly by the service via `AppWidgetManager`
- Update rate: every new HR reading (~1s)

| State | Display |
|---|---|
| `Connected(bpm)` | `74 BPM` |
| `Connecting` | `-- BPM` |
| `Disconnected` | `-- BPM` |

### 3. `MainActivity` — Main App Screen
- Requests Bluetooth + notification runtime permissions on first launch
- Large BPM number in center of screen
- Collects from `HeartRateRepository` via ViewModel + StateFlow
- Starts `BleConnectionService` on launch
- Saves the workout keep-screen-on preference in private shared preferences
- Offers **Open full screen** whenever monitoring is active. The independent **LockStar setup guide** explains widget placement in the Samsung lock-screen editor.

### 4. `WorkoutActivity` — Workout Mode
- Private activity launched explicitly from the main screen. Only this activity sets `android:showWhenLocked`. It never requests keyguard dismissal.
- Uses the existing heart-rate stream and sizes the digits to the available window. Missing readings show a placeholder and connection status.
- Applies `FLAG_KEEP_SCREEN_ON` to the workout window if enabled. No wake lock or overlay permission is needed.
- Back and **Exit workout** finish the activity and leave monitoring active. A transition to `HrState.Stopped` closes the activity even in the background.

### 5. `HeartRateRepository`
- App-scoped singleton (Application class)
- Holds the `StateFlow<HrState>` produced by the service
- Shared between the service, widget, and both activities

---

## Pairing Flow

```
User (one time only)
  └─► Android Settings → Bluetooth → Pair "Polar H10 XXXXXX"

App startup
  └─► scan bonded BLE devices
        ├─► H10 found → extract device ID → connect automatically
        └─► H10 not found → show "Please pair your Polar H10 in Bluetooth Settings"
```

---

## Data Flow

```
Polar H10 HR notification (every ~1s)
  └─► PolarBleSDK Flowable callback
        └─► BleConnectionService
              └─► HeartRateRepository.emit(HrState)
                    ├─► AppWidgetManager.updateAppWidget()   →  widget redraws
                    └─► MainViewModel.hrState                →  Main or workout screen
```

---

## Tech Stack

| Layer | Choice |
|---|---|
| Language | Kotlin |
| UI (companion) | Jetpack Compose |
| UI (widget) | RemoteViews (XML layout) |
| BLE | Polar BLE SDK 5.6.0 (JitPack) |
| Async (SDK) | RxJava 3 + RxAndroid |
| Async (app) | Kotlin Coroutines / StateFlow |
| Architecture | MVVM + Repository |

---

## Permissions

| Permission | Purpose |
|---|---|
| `BLUETOOTH_SCAN` | Discover bonded H10 on startup |
| `BLUETOOTH_CONNECT` | Connect and read HR |
| `FOREGROUND_SERVICE` | Keep BLE alive in background |
| `FOREGROUND_SERVICE_CONNECTED_DEVICE` | Android 14+ BLE foreground service type |
| `POST_NOTIFICATIONS` | Show the monitoring notification and Stop action |
| `RECEIVE_BOOT_COMPLETED` | Auto-start service on device reboot |

---

## Notification

The foreground service posts a silent, low-importance notification with a **Stop** action. It updates the BPM through the app widget and leaves media controls available to audio apps.

---

## Project Structure

```
app/
  src/main/
    kotlin/com/polarhrwidget/
      HrApplication.kt
      data/
        HrState.kt
        HeartRateRepository.kt
      service/
        BleConnectionService.kt
        BootReceiver.kt
      widget/
        HeartRateWidget.kt
      ui/
        MainActivity.kt
        MainViewModel.kt
        MonitorScreen.kt
        HeartRateDisplay.kt
        WorkoutActivity.kt
    res/
      layout/widget_heart_rate.xml
      xml/heart_rate_widget_info.xml
      drawable/widget_background.xml
      drawable/ic_heart_rate.xml
      drawable/ic_stat_pulse.xml
      drawable/ic_launcher_background.xml
      drawable/ic_launcher_foreground.xml
      mipmap-anydpi/ic_launcher.xml
      values/strings.xml
      values/colors.xml
    assets/licenses/lucide.txt
    AndroidManifest.xml
```

---

## Setup Steps

1. Open project in Android Studio (it will download the Gradle wrapper automatically)
2. Sync Gradle — Polar SDK will be fetched from JitPack
3. Pair your Polar H10 via Android Settings → Bluetooth
4. Build and install the app
5. Grant Bluetooth and notification permissions when prompted
6. Add the widget via LockStar → App Widgets → Polar HR Widget. You can also tap **Open full screen** in the app at any time while monitoring.

---

## Out of Scope (MVP)

- In-app device selection or Bluetooth scanning UI
- HR history, graphs, zones
- Multiple paired devices
- Settings screen
- Battery level from H10
- Wear OS or other platforms
