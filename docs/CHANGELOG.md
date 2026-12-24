# Changelog

## Build fixes after CI run #2 (dd541c8)
- LaunchGameUseCase.kt: added the missing import for AppAvailabilityChecker (CI error: unresolved reference).
- Shizuku: removed the private Shizuku.newProcess call. Replaced with a supported UserService (AIDL) that re-checks the allowlist, limits, and timeout. UNVERIFIED against 13.1.5 until the API dump confirms it.
- CI: added a Shizuku public-API dump step and artifact.

## 0.5.0-phase5 (unverified: not compiled)
- Optional `:feature:shizuku` module using the official Shizuku API (UNVERIFIED version 13.1.5).
- Connection states (not installed, not running, disconnected, unsupported version, no permission, authorized), binder-death and reconnection handling.
- ADB shell (UID 2000) and root (UID 0) are distinguished; ADB is never labeled root.
- Explicit authorization request only; nothing requested on launch.
- Allowlist of three read-only operations, a guard, bounded output, timeouts, and an in-memory audit log without output content.
- Setup guide for Wireless Debugging; reboot and revoke notes.
- Tests written, all NOT RUN.

## 0.4.0-phase4 (unverified: not compiled)
- Game Turbo in-app dashboard connected to the selected game and its Room profile.
- Measured metrics (RAM, battery, battery temperature, thermal status, refresh rate) through public APIs. CPU, GPU, and FPS are always Unavailable.
- AI Screen Translator inside Game Turbo: explicit capture, per-session MediaProjection consent, one frame, region selection, OCR, detection, translation to Arabic (default) or English, copy, retry, close.
- Capture foreground service (session-scoped), blank-frame detection, timeouts, and resource release.
- Arabic OCR is not supported and is not claimed.
- Tests written, all NOT RUN.

## 0.3.0-phase3 (unverified: not compiled)
- Game Focus: select a game from Gaming Space and see its saved profile.
- Clear split between settings applied inside PASTA FPS and settings saved only.
- Launch pipeline shared by Gaming Space and Game Focus: availability, launch, session, history.
- Availability states: AVAILABLE, NOT_INSTALLED, DISABLED, NOT_LAUNCHABLE.
- Session tracker in memory, as the overlay hook. No overlay permission requested.
- System Back closes Game Focus before leaving the app.
- 13 unit tests written, NOT RUN.

## 0.2.0-phase2 (unverified: not compiled)
- Added modules `:core:model`, `:core:data` (Room, PackageManager adapters) and `:feature:gamingspace`.
- Gaming Space: installed-app discovery with launcher-based `<queries>`, library add/remove, search, filters, favorites, categories, per-game profiles, launch history.
- Room database with three tables and a foreign key (schema version 1).
- Repository interfaces in `:core:model`; Room implementations in `:core:data`.
- Manual dependency container (`AppContainer`). No DI framework.
- Navigation shell with Gaming Space and Overview tabs.
- Arabic strings (default) and English strings for all new screens.
- 11 unit tests written, not run.
- Home screen status for Gaming Space shows "Written, not verified".

## 0.1.0-phase1 (unverified: not compiled)
- Gradle project with version catalog and modules `:app`, `:core:common`, `:core:designsystem`.
- Arabic-default resources with English option; per-app locale control.
- PASTA FPS dark theme and placeholder launcher icon.
- Core result and status types.
