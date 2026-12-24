# Feature inventory

Status legend:
- **WRITTEN**: source exists; not compiled, not tested on a device.
- **VERIFIED**: built and tested successfully (none yet).
- **PLANNED**: not started.

| Area | Status | Notes |
|---|---|---|
| Gradle project, version catalog, 6 modules | WRITTEN | Wrapper JAR not generated. |
| Application, Activity, AppContainer | WRITTEN | |
| Arabic default language, English option | WRITTEN | Per-app locale; language switch UI planned. |
| PASTA FPS theme and launcher icon | WRITTEN | Placeholder icon. |
| Navigation shell (Gaming Space, Overview tabs) | WRITTEN | |
| Installed-app discovery (launcher intent, `<queries>`) | WRITTEN | Package-visibility limits documented in GAMING_SPACE.md. |
| Game library: add, remove (confirmed), favorites | WRITTEN | Removal never uninstalls. |
| Search and filters (All, Favorites, Recent, category) | WRITTEN | Unit tests written, not run. |
| Launch game and usage history | WRITTEN | Launch recorded after successful start. |
| Per-game profile (category, mode, notes) | WRITTEN | Mode is stored only; Game Turbo applies it later. |
| Categories: create and delete | WRITTEN | Duplicate check is case-insensitive. |
| Room persistence (3 tables, FKs) | WRITTEN | Schema JSON produced at first build. |
| Icon loading with LRU cache | WRITTEN | 4 MB cap. |
| Game Focus: select a game, load its profile, show saved vs applied settings | WRITTEN | Opens from Gaming Space. No device settings applied. |
| Launch through the official launcher intent, with availability checks | WRITTEN | Missing, disabled, and unlaunchable apps are reported. |
| Launch history (written only after a successful start) | WRITTEN | |
| Game session tracking (in memory; overlay hook) | WRITTEN | Means "launch requested", not "game running". |
| Game Turbo in-app dashboard (connected to game and Room profile) | WRITTEN | Measured / saved / applied sections kept separate. |
| Measured metrics: RAM, battery, battery temperature, thermal status, refresh rate | WRITTEN | Each reading is Measured or Unavailable. Expected to work; unverified on device. |
| CPU, GPU, FPS readings | WRITTEN (as Unavailable) | No public API. Always shown as Unavailable. |
| AI Screen Translator inside Game Turbo | WRITTEN | Explicit action and per-session consent. |
| MediaProjection capture, one frame, foreground service | WRITTEN | Android 14+ behavior UNVERIFIED. |
| Region selection on the held frame | WRITTEN | Drag selection with fit-to-frame coordinate mapping. |
| OCR: English, Chinese, Japanese, Korean | WRITTEN | ML Kit; UNVERIFIED on device. |
| Arabic OCR | NOT SUPPORTED | Refused as a source. Not claimed. |
| Language detection and translation to Arabic and English | WRITTEN | ML Kit; model download needs network; UNVERIFIED. |
| Copy, retry, close, language selection | WRITTEN | |
| Game Turbo floating overlay | PLANNED | Needs SYSTEM_ALERT_WINDOW; deferred by decision. |
| Shizuku Control (optional module): status, explicit authorization, setup guide | WRITTEN | Requires Shizuku on the device; UNVERIFIED. |
| Shizuku read-only operations (identity, thermal dump, battery dump) | WRITTEN | Allowlisted; UNVERIFIED on device. |
| Shizuku write operations, root operations | NOT IMPLEMENTED | Deliberately excluded. |
| AI Screen Translator | PLANNED | Inside Game Turbo. |
| Shizuku integration | PLANNED | After Game Turbo is stable. |
| Permission Center, Advanced Control | PLANNED | |
| Thermal Guard, AI Performance Engine, System Monitor | PLANNED | |
| Smart Cleaner, Network Center, App Manager | PLANNED | |
| Privacy Center, Settings, Uninstall Center | PLANNED | |
