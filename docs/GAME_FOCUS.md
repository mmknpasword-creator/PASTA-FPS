# Game Focus (Phase 3)

Status: **written, not compiled, not run on a device.** Unit tests are written and marked NOT RUN.

## What it does
1. Selecting a game in Gaming Space (tap the game's name) opens Game Focus.
2. Game Focus loads the game's saved profile from Room and observes it, so edits show immediately.
3. It checks whether Android can start the app and shows the result as a status line.
4. It shows each saved setting, labeled as either **applied inside PASTA FPS** or **saved only, not applied to the device**. Blocking reasons are listed under each device setting.
5. Launch starts the game through the standard launcher intent. A successful start is recorded in usage history.
6. The profile can be edited from Game Focus. Removing a game stays in Gaming Space, behind its confirmation dialog.
7. The system Back button closes Game Focus before it leaves the app.

## What it does NOT do
- It does **not** change CPU or GPU frequencies, thermal limits, refresh rate, brightness, Do Not Disturb, or any other device setting.
- Selecting "Performance" or any other mode only stores the choice. The report says so for every mode.
- It does not know when the game closes. Detecting that needs usage-access permission, which is not requested.
- It does not show a floating overlay. No overlay permission is requested.

## Launch pipeline (`LaunchGameUseCase`, :core:model)
1. `AppAvailabilityChecker.check(pkg)`. If not `AVAILABLE`, return `Unavailable(status)` and stop. Nothing is started.
2. `GameLauncher.launch(pkg)` uses `getLaunchIntentForPackage` and `startActivity` with `FLAG_ACTIVITY_NEW_TASK`. On failure, return `Failed(code)` and stop.
3. On success: record the session in `GameSessionTracker`, then `recordLaunch` for history.
4. If the history write fails, return `Started(historyRecorded = false)`. The game still started, and the user is told.

History is written only after a successful start, so failed attempts never appear in it.

## Availability states
| State | Meaning | Source |
|---|---|---|
| AVAILABLE | Installed, enabled, has a launcher entry | PackageManager |
| NOT_INSTALLED | Not found by Android, or hidden from PASTA FPS | `NameNotFoundException` |
| DISABLED | Disabled in the manifest or by the user or system | `ApplicationInfo.enabled` or `getApplicationEnabledSetting` |
| NOT_LAUNCHABLE | Installed, but no launcher activity | `getLaunchIntentForPackage == null` |

`resolveAvailability` (pure) applies this order: not installed, then disabled, then not launchable, then available.

## Honest limitations
- **Hidden packages look uninstalled.** Under package-visibility rules, Android throws `NameNotFoundException` for hidden packages, so they report NOT_INSTALLED. The UI text says "not installed, or hidden".
- **Session means "launch requested".** `GameSessionTracker` holds the last launched game in memory. It is lost when the process ends, and PASTA FPS cannot clear it when the game closes.
- **Launch can fail silently.** `startActivity` returning without an exception does not prove the game is on screen. PASTA FPS reports the request, not the result.

## Architecture ready for the overlay
- `GameSessionTracker.activeSession` is a `StateFlow` that the future Game Turbo overlay can observe.
- `LaunchGameUseCase` is shared by Gaming Space and Game Focus, so every launch path behaves the same way.
- `GameFocusDependencies` bundles everything the focus screen needs. The overlay can reuse it without new wiring.
- Adding the overlay later needs only a new `:feature:gameturbo` module and one permission. It needs no changes to the launch pipeline.

## Files
- `:core:model`: `launch/LaunchModels.kt`, `launch/LaunchGameUseCase.kt`, `launch/GameSessionTracker.kt`, `focus/FocusReport.kt`, plus `AppAvailabilityChecker` in `Platform.kt`.
- `:core:data`: `platform/PackageAppAvailabilityChecker.kt`; `observeGame` in the Room repository and DAO.
- `:feature:gamingspace`: `focus/GameFocusViewModel.kt`, `ui/GameFocusScreen.kt`, `ui/Messages.kt`, `state/LaunchMessages.kt`.
