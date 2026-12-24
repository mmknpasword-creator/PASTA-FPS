# Build instructions

## Current state
Nothing in this document has been executed. The development container has no network access, so Gradle, the SDK, and dependencies cannot be fetched from it.

## Requirements
- JDK 17 or newer (the dev container has JDK 21).
- Android SDK Platform 35 and Build-Tools 35.x.
- Gradle 8.9 through the wrapper.
- Internet access for dependency resolution (see `DEPENDENCIES.md`).

## Commands (run in a cloud build environment)
```
./gradlew assembleDebug
./gradlew test
./gradlew lint
```
Expected APK: `app/build/outputs/apk/debug/app-debug.apk`. Verify that the file exists before reporting success.

Room writes the schema to `core/data/schemas/`. Commit that folder after the first successful build.

## Phone-friendly workflow
1. Download the source archive from the delivered outputs.
2. Upload it to the cloud build environment and extract it.
3. Run the commands above. Download the APK the build produces.
4. Install it on the phone after allowing installs from your file manager.

## Before the first build
- Generate the Gradle wrapper (`gradle wrapper --gradle-version 8.9`).
- Expect possible compile errors in Compose and Room usage (see KNOWN_LIMITATIONS.md). Fix them in small commits and record each fix in CHANGELOG.md.
