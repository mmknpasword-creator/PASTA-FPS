# Permissions

## Current state (Phase 2)
**No runtime permissions are requested.** The manifest declares no `<uses-permission>` entries.

## Package visibility (not a permission)
- The manifest contains a `<queries>` block for `ACTION_MAIN` + `CATEGORY_LAUNCHER`. This is how PASTA FPS sees launchable apps on Android 11+.
- `QUERY_ALL_PACKAGES` is deliberately not requested. Its use requires a store-policy justification, and launcher-based discovery covers the need.

## Phase 4 additions (normal permissions, granted at install)
| Permission | Why | Notes |
|---|---|---|
| FOREGROUND_SERVICE | Lets the capture service run in the foreground | Declared in `:core:data` manifest |
| FOREGROUND_SERVICE_MEDIA_PROJECTION | Required for a mediaProjection foreground service on Android 14+ | Declared in `:core:data` manifest |

Screen capture consent is **not** a manifest permission. Android shows its own dialog every time (MediaProjection).
POST_NOTIFICATIONS is **not** requested. On Android 13+ the capture notification may be hidden, but the service still runs.
No overlay permission, no microphone, no storage permission.

## Phase 5 (Shizuku)
- No Android runtime permission is added.
- Shizuku authorization is granted by the Shizuku app, not by Android. It is requested only from the Shizuku Control screen.
- `<queries>` declares one package (moe.shizuku.privileged.api) so PASTA FPS can check whether Shizuku is installed.
- The Shizuku provider is declared with Shizuku's required permission INTERACT_ACROSS_USERS_FULL. That is Shizuku's own component, which PASTA FPS does not use directly.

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
