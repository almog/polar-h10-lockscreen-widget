# Polar H10 heart rate display requirements

The app should let someone wearing a Polar H10 check their current heart rate in beats per minute (BPM) while their phone stays locked. They can use a small widget, a full-screen display, or both.

## Supported setup

- Android 16 (API 36) or later with Bluetooth enabled.
- A Polar H10 paired in Android Bluetooth settings. Use the first paired device whose name begins with `Polar H10`.
- Bluetooth and notification permissions. If either is missing, explain which permission is needed and offer a link to app settings.
- A compatible Samsung device with Good Lock and LockStar for lock-screen widget placement. Workout Mode and the home screen widget work independently of LockStar.

## Displays and controls

| Surface | Expected behavior |
| --- | --- |
| Main screen | Show the current BPM or connection status, monitoring controls, Workout Mode controls, and a LockStar setup guide. |
| Widget | Show the BPM on the home screen or through LockStar. Fit three digits in a single LockStar cell. Show `--` whenever a reading is unavailable. |
| Workout Mode | **Open full screen** shows large digits over the lock screen while monitoring. Show `--` and a status message during signal loss. Keep **Exit workout** clear of system navigation buttons. |
| Notification | Provide a silent, ongoing notification with **Stop** in the notification shade. Leave media controls available to music and podcast apps. |

**Keep screen on** is enabled by default, applies only to the workout display, and persists across launches. **Exit workout** and Back close the full-screen display while monitoring and widget updates continue. The phone stays locked when Workout Mode appears over the lock screen.

## Monitoring and recovery

1. Start monitoring on a fresh launch or after reboot when both permissions are granted. Continue in the background when the screen turns off.
2. Wait up to 20 seconds for the first valid reading on each connection. Each valid reading renews a five-second timeout, even when the BPM stays the same.
3. Clear the previous BPM immediately on a zero reading, a truncated heart-rate value, or reported loss of skin contact. Accept the next valid reading if it arrives before the timeout.
4. Clear stale readings on timeout or disconnection. Wait three seconds before retrying a failed connection or looking again for a missing strap.
5. **Stop monitoring** in the app or **Stop** in the notification ends monitoring, clears the widgets, and closes Workout Mode. If the main screen remains open, offer **Start monitoring**.

## Scope

The app displays a single live reading. It does not record workouts, store heart-rate history, or provide a sensor picker. See the [setup guide](README.md#use) and [implementation notes](implementation.md).
