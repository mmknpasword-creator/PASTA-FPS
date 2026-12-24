# Build report

**Status: NO BUILD HAS RUN. NO APK EXISTS. NO TEST HAS PASSED OR FAILED.**

## Why
- The development container has no network access. DNS resolution fails for services.gradle.org, maven.google.com, dl.google.com, repo.maven.apache.org, plugins.gradle.org and github.com.
- The container has no Gradle, Android SDK, or adb.
- The repository has no git remote, so GitHub Actions cannot run until the repository is pushed.

## Results
| Item | Result |
|---|---|
| Gradle wrapper (`gradlew`, `gradlew.bat`, `gradle-wrapper.jar`) | **Not generated.** Only `gradle-wrapper.properties` (Gradle 8.9) exists. The CI workflow generates the wrapper. |
| `./gradlew assembleDebug` | **Not run.** |
| `./gradlew test` | **Not run.** 0 passed, 0 failed, 0 executed. Written unit tests: 119 `@Test` methods across all phases (counted from source), every one NOT RUN. |
| `./gradlew lint` | **Not run.** |
| Dependency resolution | **Not run.** See `DEPENDENCY_REVIEW.md`. |
| Debug APK | **Does not exist.** |
| Signing | Debug keystore is used automatically by AGP. Not verified. |
| Device installation | **Not performed.** Nothing has been installed on the OPPO A6x. |

## Remaining compile warnings
Unknown. No compiler has run, so no warning list can be honest. The first CI log will show them.

## Expected warnings (not yet observed)
- AGP warning that compileSdk 35 is above the officially supported level for AGP 8.5.2.
- Deprecation warnings: `queryIntentActivities(Intent, int)`, `Process`/`getParcelableExtra(String)` (handled for API 33+), `LocalClipboardManager` (not used).
- Lint may flag the foreground-service type, package-visibility use, and the NewApi call to `PowerManager.getCurrentThermalStatus` (guarded at runtime).

## Features untested on a physical device
Everything. In particular:
- Gaming Space: discovery, launch, package-visibility behavior on ColorOS.
- Game Focus: launch, availability states, history.
- Game Turbo: every measured metric; CPU, GPU and FPS are documented as Unavailable.
- AI Screen Translator: MediaProjection consent, foreground service on Android 14+, blank-frame detection, region selection, ML Kit OCR (Latin, Chinese, Japanese, Korean), translation model download, copy and retry.
- Shizuku: every operation, binder death and reconnection, permission request, ADB vs root identity, reboot behavior.
- Arabic RTL layout and English LTR layout on the device.

## What is needed to change this report
1. A pushed GitHub repository and one completed run of `Android build`.
2. Its job summary, the `pasta-fps-reports` artifact, and the `pasta-fps-debug-apk` artifact.
3. The device test record from `DEVICE_TEST_PROCEDURE.md`.
