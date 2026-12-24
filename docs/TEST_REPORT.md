# Test report

## Phase 4 (all NOT RUN: no compiler or test runner available)

### :core:model
| Test class | Cases | Covers |
|---|---|---|
| `DeviceMetricsTest` | 6 | Thermal code mapping and rejection of unknown codes; battery percentage and invalid inputs; battery temperature conversion; charging statuses; memory used. |
| `PixelRulesTest` | 7 | Selection clamping, minimum size, inverted rectangles; blocked-capture detection on black, bright, and empty samples. |
| `TranslationPipelineTest` | 10 | Explicit source; automatic source re-reading Chinese; empty OCR; Arabic refused as source; same source and target; unsupported target; undetermined language; translator and OCR failures passed through; release closes all stages. |
| `CaptureTypesTest` | 1 | Failure vocabulary the UI relies on. |

### :feature:gameturbo
| Test class | Cases | Covers |
|---|---|---|
| `GameTurboViewModelTest` | 6 | Profile and snapshot load; saved mode reported as not applied; CPU and GPU stay Unavailable; a failed refresh keeps the last good snapshot; launch refused when unavailable; successful launch recorded. |
| `ScreenTranslatorViewModelTest` | 10 | Denied consent; consent without a pending request ignored; one frame captured; blank frame; selection clamping and tiny-selection rejection; crop and release; retry on the same frame; Arabic refused as source; failed translation shown as a result; close releases frame and pipeline; no-frame translate is a no-op. |
| `FrameGeometryTest` | 7 | Letterbox layout; coordinate inverse; drag-to-frame conversion; normalized reversed drags; tiny and invalid geometry rejected. |

### Phase 2 and 3 tests remain written and NOT RUN.

## Static checks run in Phase 4 (these ran)
- Project-internal imports: 360 checked, 0 unresolved (after restoring a Phase 3 fakes file overwritten in Phase 4 work).
- String keys: 102 Game Turbo keys and 81 Gaming Space keys, all present in Arabic and English. No unused Game Turbo keys.
- XML: 20 files, all well-formed.
- Permissions: only FOREGROUND_SERVICE and FOREGROUND_SERVICE_MEDIA_PROJECTION added (normal, in the data module). No overlay, microphone, storage, or all-packages permission.
- No overlay APIs, no device-setting writes, no brightness, refresh-rate, DND, or power-mode calls, no file writes of captured frames, no network calls in PASTA FPS code.

## Required before trusting any of this
1. `./gradlew assembleDebug`, then `./gradlew test`, then `./gradlew lint`. Record the counts here.
2. On the OPPO A6x: check the consent dialog, the capture notification, Android 14 behavior, and blank-frame handling in a FLAG_SECURE app.
3. Check ML Kit OCR on Latin, Chinese, Japanese, and Korean screenshots. Check each translation pair after its model downloads.
4. Check that battery and thermal readings match the system settings.

**Status: NOTHING HAS BEEN COMPILED OR RUN.** No compiler, Gradle, or test runner is available in this environment.
Every test below is **NOT RUN**. Nothing here counts as passing.

## Unit tests written in Phase 3 (NOT RUN)

### :core:model
| Test class | Cases | What it covers |
|---|---|---|
| `LaunchGameUseCaseTest` | 6 | Available launch: tracks session and records history. Not installed: never launches, no history. Disabled: never launches. Launcher failure: no history, reports code. Failure without code defaults to LAUNCH_FAILED. History write failure: still Started, `historyRecorded=false`. |
| `ResolveAvailabilityTest` | 4 | Each availability state and the order that resolves them. |
| `FocusReportTest` | 3 | No device setting is applied for any mode. Performance mode lists real blockers. Category and notes are applied inside the app only. |
| `FailureCodesTest` (Phase 2) | 2 | Failure code round-trip. |

### :feature:gamingspace
| Test class | Cases | What it covers |
|---|---|---|
| `LaunchMessagesTest` | 5 | Outcome-to-message mapping, including the history-not-saved case and token carry-through. |
| `GameFocusViewModelTest` | 6 | Saved profile loads and reports zero device settings applied. Missing game cannot launch. Unavailable app never reaches the platform launcher. Successful launch is recorded and tracked. Platform failure writes no history. Saving a profile goes through the repository. |
| `LibraryFilterTest` (Phase 2) | 7 | Filters, search, and Recent ordering. |

### :core:common
| Test class | Cases | Status |
|---|---|---|
| `AppResultTest` (Phase 1) | 2 | NOT RUN |

## Static checks performed (these ran, and passed or were reviewed)
- XML well-formedness across all resource files: passed.
- Key coverage: 80 keys in `feature:gamingspace`, identical in Arabic and English, none unused or missing.
- Internal import resolution: a scripted check over 201 imports. Two reported unresolved entries were checker false positives on extension and generic declarations, confirmed by grep and by reading the source.
- Forbidden APIs and permissions: none added. The manifest has no `uses-permission` entries.
- Device-changing API scan: no brightness, refresh-rate, power, DND, or settings-write calls.

## Required before trusting any of this
1. Compile all modules (`./gradlew assembleDebug`).
2. Run `./gradlew test`. Record the counts here.
3. Run `./gradlew lint`.
4. Install on the device and run the Game Focus flows by hand. Record results per flow.
