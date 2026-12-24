# Dependency versions and verification status

**No dependency in this project has been resolved or downloaded yet.** Every version is UNVERIFIED until a build succeeds.
Source of truth: `gradle/libs.versions.toml`.

| Dependency | Version | Status | Used by |
|---|---|---|---|
| Android Gradle Plugin | 8.5.2 | UNVERIFIED | all modules |
| Kotlin (android, compose plugin) | 2.0.20 | UNVERIFIED | all modules |
| KSP | 2.0.20-1.0.25 | UNVERIFIED (must match Kotlin) | core:data |
| Compose BOM | 2024.09.00 | UNVERIFIED | app, designsystem, gamingspace |
| androidx.core:core-ktx | 1.13.1 | UNVERIFIED | app, core:data |
| androidx.activity:activity-compose | 1.9.2 | UNVERIFIED | app |
| androidx.appcompat:appcompat | 1.7.0 | UNVERIFIED | app |
| androidx.lifecycle (runtime-compose, viewmodel-compose, viewmodel-ktx) | 2.8.6 | UNVERIFIED | app, gamingspace |
| androidx.room (runtime, ktx, compiler) | 2.6.1 | UNVERIFIED | core:data |
| kotlinx-coroutines-android / -test | 1.8.1 | UNVERIFIED | model, data, gamingspace |
| junit | 4.13.2 | UNVERIFIED | tests |
| ML Kit text-recognition (Latin, default) | 16.0.1 | UNVERIFIED | core:data (OCR) |
| ML Kit text-recognition-chinese / -japanese / -korean | 16.0.1 | UNVERIFIED | core:data (OCR) |
| ML Kit language-id | 17.0.5 | UNVERIFIED | core:data (language detection) |
| ML Kit translate | 17.0.3 | UNVERIFIED (downloads models at runtime; needs network once per pair) | core:data (translation) |
| Shizuku API (dev.rikka.shizuku:api) | 13.1.5 | UNVERIFIED (optional module) | feature:shizuku |
| Shizuku provider (dev.rikka.shizuku:provider) | 13.1.5 | UNVERIFIED (optional module) | feature:shizuku |
| Gradle wrapper | 8.9 | UNVERIFIED (wrapper JAR not generated) | build |
| compileSdk / targetSdk / minSdk | 35 / 35 / 26 | Set by design, UNVERIFIED | all |

## Added in Phase 4 without a separate coroutines-play-services dependency
ML Kit `Task` results are awaited with a small local helper (`core:data/ml/AwaitTask.kt`).

## Intentionally NOT used
- Hilt/Dagger, Koin (manual DI instead).
- Coil (icons are loaded with PackageManager and LruCache).
- Any ML, OCR, or translation library (deferred to the translator phase).

## How to mark a version verified
Only after a successful `./gradlew assembleDebug`, change the row from UNVERIFIED to VERIFIED with the date and the build log reference.
