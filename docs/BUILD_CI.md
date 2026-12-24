# Build with GitHub Actions (mobile-friendly)

Status: **the workflow has NOT been run.** The development container has no network access, so no
build, test, or APK result exists yet. The first run in GitHub is the first real verification.

## One-time setup (from a phone or computer)
1. Create a GitHub repository (for example `pasta-fps`). Keep it private if you prefer.
2. Put the project in it:
   - From a computer: `git clone` the `pasta-fps.bundle` from the delivered outputs, add the GitHub remote, then `git push -u origin main`.
   - From a phone: the simplest route needs a computer or Termux with git. A plain web upload of the source tree works but is slow for ~120 files.
3. Confirm the file `.github/workflows/android-build.yml` is in the repository.

## Running a build from a phone browser
1. Open the repository in the GitHub app or mobile browser.
2. Tap **Actions** → **Android build** → **Run workflow** (or wait for the push trigger).
3. Wait for the run to finish. Open it and read the **job summary** (test counts from the actual run).
4. Download from the run's **Artifacts** section:
   - `pasta-fps-debug-apk`: the debug APK (only if the build succeeded).
   - `pasta-fps-reports`: test results and lint reports.
   - `gradle-wrapper-files`: the generated wrapper. Commit it to the repository so later builds are stable.

## What the workflow does
1. Checks out the repository.
2. Installs JDK 17 (Temurin).
3. Installs Gradle 8.9 on the runner.
4. Generates the Gradle wrapper only if `gradlew` or `gradle-wrapper.jar` is missing.
5. Installs Android platform 35 and build-tools 35.0.0 with `sdkmanager`.
6. Runs `./gradlew assembleDebug test lint --continue`.
7. Verifies the APK with `aapt2` and `apksigner`, and records its SHA-256.
8. Writes the test totals to the job summary and uploads the APK and reports.

## Known risks in the first run
- The wrapper and `sdkmanager` paths on the runner may differ from what the workflow expects. Check the first logs.
- Dependencies in `gradle/libs.versions.toml` are unverified and may fail to resolve. See `docs/DEPENDENCY_REVIEW.md`.
- Shizuku's `newProcess` call may not compile against the pinned API. See `docs/DEPENDENCY_REVIEW.md`.
