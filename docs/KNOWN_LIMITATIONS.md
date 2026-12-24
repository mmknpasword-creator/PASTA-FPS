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

## Phase 5 limitations
- Every Shizuku API call is UNVERIFIED against the pinned version. Compile errors are likely on first build.
- Only three read-only operations exist. No write operation is implemented.
- Revoking authorization must be done in the Shizuku app; PASTA FPS has no revoke control.
- After a reboot Shizuku may need restarting; this depends on setup and root.
- The Shizuku provider is merged into the app manifest, so Shizuku's component runs in the app process. It asks for no user permission.
- Dump output on the OPPO A6x (ColorOS) is unverified; the operations may fail on this ROM.
- The audit log is in memory only.

## Phase 4 limitations
- **Arabic OCR is not supported.** Arabic cannot be a source language. This is not claimed.
- **Protected content is blank.** Apps that block capture (FLAG_SECURE, DRM) produce black frames. Reported as BLANK_FRAME.
- **Translation models need one network download per language pair.** Offline use works only after that download.
- **ML Kit pairs are unverified.** Only the pairs in TRANSLATOR.md are intended to work, and none is tested on the device yet.
- **Android 14 capture scope.** The user may choose a single app instead of the full screen. The app does not control that choice.
- **Capture notification may be hidden** on Android 13+ because POST_NOTIFICATIONS is not requested. The service still runs.
- **CPU, GPU, and FPS are always Unavailable.** No public API exposes them to third-party apps. They are never estimated.
- **Thermal status needs Android 10+** and battery temperature depends on the device.
- **Metrics are sampled on demand only.** Values are never live.
- **Frame held in memory** for the session. A very large screen uses a proportional amount of RAM, not measured on the device.
- **Process death** during a session loses the frame and the session. Nothing is recovered.
- **Game Turbo has no overlay.** The floating panel is planned and needs SYSTEM_ALERT_WINDOW, which is not requested.
- **Nothing in Phase 4 has been compiled, run, or tested on the OPPO A6x.** See TEST_REPORT.md.
