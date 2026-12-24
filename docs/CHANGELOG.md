# Changelog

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
