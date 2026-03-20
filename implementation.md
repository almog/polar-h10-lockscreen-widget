# Design Document: Polar H10 Heart Rate Widget
**Target: Samsung Galaxy S25 / One UI 8.0 / Android 16**
**Scope: MVP**

---

## Goals

Display real-time heart rate from a paired Polar H10 chest strap on the Samsung lock screen and in a companion app screen.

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
│  │  HeartRateWidget    │    │   CompanionActivity     │  │
│  │  (AppWidget)        │    │   (ViewModel + UI)      │  │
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
- Registered as a standard AppWidget — user adds it to Samsung lock screen via Settings → Lock Screen → Widgets
- Updated directly by the service via `AppWidgetManager`
- Update rate: every new HR reading (~1s)

| State | Display |
|---|---|
| `Connected(bpm)` | `74 BPM` |
| `Connecting` | `-- BPM` |
| `Disconnected` | `-- BPM` |

### 3. `CompanionActivity` — Main App Screen
- Single screen, no navigation
- Requests Bluetooth + notification runtime permissions on first launch
- Large BPM number in center of screen
- Subtitle showing connection status
- Collects from `HeartRateRepository` via ViewModel + StateFlow
- Starts `BleConnectionService` on launch

### 4. `HeartRateRepository`
- App-scoped singleton (Application class)
- Holds the `StateFlow<HrState>` produced by the service
- Shared between the service, widget, and activity — single source of truth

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
                    └─► ViewModel.collect()                  →  Activity UI updates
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
| `POST_NOTIFICATIONS` | Required for foreground service notification |
| `RECEIVE_BOOT_COMPLETED` | Auto-start service on device reboot |

---

## Notification

One persistent notification, shown while the service is running:
> **Polar HR Widget** — Heart rate monitoring active

Silent, no sound/vibration, lowest priority channel. Not dismissible by the user (foreground service constraint).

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
    res/
      layout/widget_heart_rate.xml
      xml/heart_rate_widget_info.xml
      drawable/widget_background.xml
      drawable/ic_heart_rate.xml
      values/strings.xml
      values/colors.xml
    AndroidManifest.xml
```

---

## Setup Steps

1. Open project in Android Studio (it will download the Gradle wrapper automatically)
2. Sync Gradle — Polar SDK will be fetched from JitPack
3. Pair your Polar H10 via Android Settings → Bluetooth
4. Build and install the app
5. Grant Bluetooth and notification permissions when prompted
6. Add the widget to your lock screen via Settings → Lock Screen → Widgets

---

## Out of Scope (MVP)

- In-app device selection or Bluetooth scanning UI
- HR history, graphs, zones
- Multiple paired devices
- Settings screen
- Battery level from H10
- Wear OS or other platforms
