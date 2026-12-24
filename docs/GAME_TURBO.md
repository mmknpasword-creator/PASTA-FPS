# Game Turbo (Phase 4)

Status: **written, not compiled, not run on a device.** Tests are written and marked NOT RUN.
Opens from Game Focus ("Open Game Turbo"). It is an in-app full-screen route. No overlay, no overlay permission.

## Three sections, kept separate on purpose
1. **Measured now** — values read from Android during the last refresh. A value that cannot be read shows **Unavailable** with its reason. Nothing is estimated.
2. **Saved for this game** — the Room profile (mode, category, notes). Labeled "saved only".
3. **Applied to the device** — always **0** in this version. Taken from `FocusReport.deviceSettingsApplied`.

## Measured metrics and their sources
| Metric | Source | Status on device |
|---|---|---|
| Memory (RAM used / total, low-memory flag) | `ActivityManager.MemoryInfo` | Expected to work (API 16+) |
| Battery level, charging | Sticky `ACTION_BATTERY_CHANGED` | Expected to work |
| Battery temperature | `BatteryManager.EXTRA_TEMPERATURE` | Depends on device; Unavailable if absent |
| Thermal status | `PowerManager.getCurrentThermalStatus` | API 29+; Unavailable below Android 10 |
| Display refresh rate | `Display.getRefreshRate` | Expected to work |
| Device model, Android version | `Build` | Always available |
| CPU load | none (no public API for third-party apps) | **Always Unavailable** |
| GPU load | none | **Always Unavailable** |
| Frame rate (FPS) | none | **Always Unavailable** |

Measurements run only when the screen opens or the user presses Refresh. Nothing polls, and no value is kept between sessions.

## What Game Turbo does NOT do
- It does not change CPU or GPU frequencies, thermal limits, refresh rate, brightness, or DND.
- Selecting a performance mode only saves it. The "Applied" section states this.
- It cannot read a game's FPS or load. Those cells say Unavailable.

## Architecture for the future overlay
- `GameTurboViewModel` holds one `GameTurboUiState`. A future overlay can observe it and show the same data.
- `GameSessionTracker.activeSession` (shared with Game Focus) is the launch hook.
- `GameTurboDependencies` bundles every dependency, so an overlay module can reuse it without new wiring.
- The overlay will need `SYSTEM_ALERT_WINDOW`, which is **not** requested in this phase.

## Files
- `:core:model/metrics/DeviceMetrics.kt` — `Reading`, `UnavailableCause`, `DeviceSnapshot`, `DeviceMetricsSource`, pure mappers.
- `:core:data/system/AndroidDeviceMetricsSource.kt` — the public-API readers.
- `:feature:gameturbo/turbo/GameTurboViewModel.kt`, `GameTurboDependencies.kt`.
- `:feature:gameturbo/ui/GameTurboScreen.kt`.
