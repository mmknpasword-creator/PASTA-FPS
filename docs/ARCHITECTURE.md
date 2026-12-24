# Architecture

## Modules (implemented in Phase 1)

| Module | Purpose |
|---|---|
| `:app` | Application entry, Activity, navigation host, per-app language control. |
| `:core:common` | Pure Kotlin: `AppResult`, typed `UnavailableReason`, `FeatureStatus` vocabulary, injectable `DispatcherProvider`. No Android dependencies. |
| `:core:designsystem` | PASTA FPS colors, Material 3 dark theme, typography. |

## Dependency rules
- `:app` may depend on any module.
- Feature modules depend on `:core:*` only, never on `:app`.
- `:core:common` depends on nothing Android-specific.
- Feature modules never depend on each other directly; shared contracts live in `:core:*`.

## Language
- Default resources (`values/`) are **Arabic**. `values-en/` provides English.
- `AppLanguage` sets the per-app locale to `ar` on first launch via AppCompat per-app locales. The choice persists, does not change the system locale, and layout direction follows the locale automatically (RTL for Arabic, LTR for English).

## Planned modules (interfaces prepared in later phases, not created yet)

| Planned module | Milestone |
|---|---|
| `:feature:gamingspace` | Phase 2 — discovery, library, profiles |
| `:feature:gameturbo` | Phase 3 — floating panel, game focus, dashboard |
| `:feature:translator` | Phase 4 — inside Game Turbo; OCR and translation behind interfaces |
| `:feature:shizuku` | Phase 5 — official Shizuku API, allowlisted operations |
| `:feature:permissions` | Phase 6 — Permission Center and Advanced Control |
| `:feature:performance` | Phase 7 — AI Performance Engine, System Monitor |
| `:feature:thermal` | Phase 8 — Thermal Guard, Battery Intelligence |
| `:feature:maintenance` | Phase 9 — Smart Cleaner, Network Center, App Manager |
| `:feature:privacy` | Phase 10 — Privacy, Settings, Uninstall Center |

## Translator architecture (decided now, implemented later)
The translator is split so ML Kit translation can be added without restructuring:
- `ScreenRegionCapture` — MediaProjection-backed, one-shot, region-limited (Phase 4).
- `TextRecognizer` — interface; ML Kit or an Arabic-capable OCR engine implements it.
- `Translator` — interface; a null/“not installed” implementation is used until ML Kit translation is added.
- `TranslationSession` — coroutine-scoped job that is cancellable and releases Bitmaps on completion.
Only the interfaces and `:core:common` result types are fixed now.

## Shizuku architecture (decided now, implemented after Game Turbo is stable)
- An `OperationRegistry` allowlist: each operation has id, description, required identity (ADB/Root), compatibility check, permission check, reversibility, risk level, confirmation, and audit entry.
- No API accepts raw shell strings from the UI or AI output.
- Binder lifecycle is owned by one `ShizukuConnection` object that handles binder death and permission revocation.

## Performance rules (enforced by design)
- No permanent background services in Phase 1.
- No polling, wake locks, OCR, or screen capture anywhere in the current code.
- Coroutines are injected through `DispatcherProvider`; no direct `Dispatchers` use in feature code.
