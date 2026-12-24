# Test report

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
