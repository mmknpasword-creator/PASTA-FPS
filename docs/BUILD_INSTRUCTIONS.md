# Build instructions

## Current state
These instructions describe the intended build. **Nothing here has been executed.** The current development container has no network access, so Gradle, the Android SDK and dependencies cannot be downloaded from it.

## Requirements
- JDK 17 or newer (JDK 21 is present in the dev container).
- Android SDK Platform 35, Build-Tools 35.x.
- Gradle 8.9 (via the wrapper).
- Internet access for dependency resolution.

## Commands (run in a cloud build environment)
```
./gradlew assembleDebug
./gradlew test
./gradlew lint
```
Expected artifact: `app/build/outputs/apk/debug/app-debug.apk`. Verify the file exists before reporting success.

## Phone-friendly workflow
1. Download `pasta-fps-phase1.zip` from the delivered outputs.
2. Upload it to the cloud build environment and extract it.
3. Run the commands above there; download the APK it produces.
4. Install the APK on the phone after enabling "Install unknown apps" for the file manager you use.

## Known gaps before the first build
- `gradlew` and `gradle/wrapper/gradle-wrapper.jar` are not yet generated. They are produced by running `gradle wrapper --gradle-version 8.9` once Gradle is available.
- Library versions in `gradle/libs.versions.toml` are chosen from memory and have not been resolved against the current repositories.
