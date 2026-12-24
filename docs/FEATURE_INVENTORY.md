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
| Game Turbo floating panel | PLANNED | Needs overlay permission; deferred by decision. |
| AI Screen Translator | PLANNED | Inside Game Turbo. |
| Shizuku integration | PLANNED | After Game Turbo is stable. |
| Permission Center, Advanced Control | PLANNED | |
| Thermal Guard, AI Performance Engine, System Monitor | PLANNED | |
| Smart Cleaner, Network Center, App Manager | PLANNED | |
| Privacy Center, Settings, Uninstall Center | PLANNED | |
