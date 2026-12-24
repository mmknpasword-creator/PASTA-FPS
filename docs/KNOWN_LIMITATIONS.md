# Known limitations and blockers

## Blockers (current)
1. **No network in the development container.** Gradle, the Android SDK, and all dependencies cannot be downloaded. No build or test has run.
2. **No Android SDK or Gradle installed.** Required before `assembleDebug`.
3. **Gradle wrapper JAR not generated.** Needs `gradle wrapper --gradle-version 8.9`.
4. **Room schema JSON not generated.** Produced by the first build.

## Unverified code
- All Kotlin and XML is unverified. XML is well-formed (checked). Kotlin has been checked for import resolution and string-key coverage only; it has not been compiled.
- The `dbCall` import check was reviewed by hand. The automated checker had a false positive on a generic `internal fun`.
- 11 unit tests are written and have not run: 2 in `core:common`, 2 in `core:model`, 7 in `feature:gamingspace`.
- Compose and Room signatures were written from memory. Mismatches are likely on the first compile.

## Phase 3 limitations
- Game Focus does not change any device setting. Performance modes are stored only.
- PASTA FPS cannot detect when a launched game closes (no usage-access permission).
- A hidden package and an uninstalled one both report NOT_INSTALLED.
- The session is in memory and lost on process death.
- Launch success means the start request succeeded, not that the game is on screen.
- 13 unit tests added this phase and NOT RUN (see TEST_REPORT.md).

## Functional limits (by design, documented)
- Installed apps are only those with a launcher entry. Apps Android hides from PASTA FPS cannot be added.
- Launch failure and "not installed" look the same to the app (`getLaunchIntentForPackage` returns null for both).
- "Suggested game" relies on developer-declared category or flag, so it can be wrong.
- Performance mode is stored only. No device behavior changes in Phase 2.
- Category names are unique case-insensitively in code but not by a database collation index.
- Icon cache is in memory and cleared when the process ends.

## Not tested on hardware
- OPPO A6x behavior, package visibility on its ROM, icon rendering, and Arabic font rendering have not been tested. All require the physical device.
