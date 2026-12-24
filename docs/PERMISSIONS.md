# Permissions

**Phase 1 requests zero permissions.** The manifest declares none. Each permission below is added only in the phase of the feature that needs it, with an explanation shown to the user first.

| Permission / access | Feature | Added in | Status |
|---|---|---|---|
| None | Phase 1 scaffold | — | Current |
| INTERNET | Network Center ping tests (optional) | Phase 9 | Planned, opt-in |
| POST_NOTIFICATIONS | Charging and thermal notices | Phase 8 | Planned, requested on use |
| SYSTEM_ALERT_WINDOW (overlay) | Floating Game Turbo panel | Phase 3 | Planned |
| PACKAGE_USAGE_STATS (usage access) | Game activity detection | Phase 3 | Planned, only if needed |
| Notification policy access (DND) | Do Not Disturb shortcut | Phase 3 | Planned |
| MediaProjection consent | Screen translation and recording | Phase 4 | Planned, per session |
| RECORD_AUDIO | Microphone recording (Audio and Recording module, phase not yet assigned) | TBD | Planned |
| Shizuku authorization | Advanced operations | Phase 5 | Planned, explicit |

Not planned and avoided unless a verified feature requires them: `MANAGE_EXTERNAL_STORAGE`, `QUERY_ALL_PACKAGES`, accessibility services, notification listener, battery optimization exemption.

Status values used in the Permission Center: GRANTED, NOT_GRANTED, OPTIONAL, UNAVAILABLE, REQUIRES_SHIZUKU, REQUIRES_ROOT, UNSUPPORTED_ON_THIS_DEVICE.
