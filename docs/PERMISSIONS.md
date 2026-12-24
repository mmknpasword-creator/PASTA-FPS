# Permissions

## Current state (Phase 2)
**No runtime permissions are requested.** The manifest declares no `<uses-permission>` entries.

## Package visibility (not a permission)
- The manifest contains a `<queries>` block for `ACTION_MAIN` + `CATEGORY_LAUNCHER`. This is how PASTA FPS sees launchable apps on Android 11+.
- `QUERY_ALL_PACKAGES` is deliberately not requested. Its use requires a store-policy justification, and launcher-based discovery covers the need.

## Planned permissions (added only with their features)

| Permission / access | Feature | Phase | Status |
|---|---|---|---|
| INTERNET | Network Center ping tests (optional) | Network phase | Planned, opt-in |
| POST_NOTIFICATIONS | Charging and thermal notices | Thermal phase | Planned, requested on use |
| SYSTEM_ALERT_WINDOW (overlay) | Floating Game Turbo panel | Game Turbo phase | Planned |
| PACKAGE_USAGE_STATS | Game activity detection | Game Turbo phase | Planned, only if needed |
| Notification policy access | Do Not Disturb shortcut | Game Turbo phase | Planned |
| MediaProjection consent | Screen translation and recording | Translator phase | Planned, per session |
| RECORD_AUDIO | Microphone recording | Audio phase (not yet assigned) | Planned |
| Shizuku authorization | Advanced operations | Shizuku phase | Planned, explicit |

Avoided unless a verified feature requires them: `MANAGE_EXTERNAL_STORAGE`, `QUERY_ALL_PACKAGES`, accessibility services, notification listener, battery optimization exemption.
