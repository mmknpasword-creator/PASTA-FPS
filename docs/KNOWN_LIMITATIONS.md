# Known limitations and blockers (Phase 1)

## Blockers
1. **No network in the dev container.** Gradle, Android SDK, and Maven dependencies cannot be fetched. Build and tests are therefore unverified.
2. **No Android SDK or Gradle installed.** Required before `assembleDebug` can run.
3. **Gradle wrapper not generated.** `gradlew` and its JAR are missing.

## Unverified items
- All Kotlin and XML has been written but NOT compiled. XML well-formedness was checked; Kotlin was not.
- Dependency versions are unresolved.
- `AppResultTest` has not been executed.
- The launcher icon is a placeholder.
- Arabic per-app locale behaviour has not been run on a device.

## Scope limits in Phase 1
- No feature works beyond the placeholder home screen.
- No ML Kit translation (planned; architecture only).
- No Shizuku code.
- No device measurements of any kind (none are simulated).
- OPPO A6x compatibility is not yet tested; this requires physical hardware.
