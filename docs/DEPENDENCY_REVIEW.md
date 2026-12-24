# Dependency and compatibility review

**Scope and limits.** This review was done without network access. Nothing below was checked against a
live Maven, Google, or Gradle repository, and no version was confirmed as existing. "Verified" means
the CI build resolved it. Until then every entry is UNVERIFIED. No version was changed in this review.

## Static checks that were actually run
- Module graph: every `include` has a build file. Feature modules do not depend on each other or on `:app`. `:core:data` depends only on `:core:model` and `:core:common`. Shizuku is imported only by `:app`.
- Version-catalog references: all `libs.*` and `libs.plugins.*` references resolve to entries in `gradle/libs.versions.toml`.
- Manifests: Shizuku's provider authority uses `${applicationId}` (resolved at app merge).

## Versions in use (all UNVERIFIED against a repository)
| Component | Version | Concern |
|---|---|---|
| Gradle | 8.9 | Compatible with AGP 8.5.x through 8.7.x. Pinned in `gradle-wrapper.properties` and in the workflow. |
| Android Gradle Plugin | 8.5.2 | **Concern:** compileSdk 35 is above what AGP 8.5 officially supports (34). Expect a warning. If the build fails for this reason, move to AGP 8.7.3 (supports 35, needs Gradle 8.9). |
| Kotlin | 2.0.20 | Matches the Compose compiler plugin id `org.jetbrains.kotlin.plugin.compose`. |
| KSP | 2.0.20-1.0.25 | Version format matches Kotlin 2.0.20. Must exist in the repository. |
| Compose BOM | 2024.09.00 | Expected to match Compose 1.7 and Material 3 1.3. |
| Room | 2.6.1 | Used with KSP. Schema JSON is exported to `core/data/schemas` at build. |
| AndroidX core-ktx / activity-compose / appcompat / lifecycle | 1.13.1 / 1.9.2 / 1.7.0 / 2.8.6 | All expect compileSdk 34 or later. Satisfied by compileSdk 35. |
| kotlinx-coroutines | 1.8.1 | Compatible with Kotlin 2.0.x. |
| ML Kit text-recognition (+ chinese, japanese, korean) | 16.0.1 | **Concern:** artifact names and version were written from memory. |
| ML Kit language-id | 17.0.5 | Same concern. |
| ML Kit translate | 17.0.3 | Same concern. Models download at runtime. |
| Shizuku api / provider | 13.1.5 | **Concern:** see the Shizuku section below. |

## Shizuku API (highest risk)
Every call the code makes, and what I could and could not confirm:

| Call | Used in | Confirmed? |
|---|---|---|
| `Shizuku.pingBinder()` | ShizukuMonitor | No. Believed to exist in 13.x. |
| `Shizuku.isPreV11()` | ShizukuMonitor | No. |
| `Shizuku.getVersion()` | not used directly | — |
| `Shizuku.getUid()` | ShizukuMonitor | No. |
| `Shizuku.checkSelfPermission()` | ShizukuMonitor | No. |
| `Shizuku.requestPermission(int)` | ShizukuMonitor | No. |
| `Shizuku.addBinderReceivedListenerSticky`, `addBinderDeadListener`, `addRequestPermissionResultListener` and matching `remove*` | ShizukuMonitor | No. |
| `Shizuku.OnBinderReceivedListener`, `OnBinderDeadListener`, `OnRequestPermissionResultListener` (SAM-converted) | ShizukuMonitor | No. |
| `Shizuku.newProcess(String[], String[], String)` | removed | **Confirmed private in 13.1.5** by CI run #2 (`Cannot access Shizuku.newProcess: it is private`). No longer used. |
| `Shizuku.UserServiceArgs(ComponentName)`, `.processNameSuffix(String)`, `Shizuku.bindUserService(args, ServiceConnection)`, `Shizuku.unbindUserService(args, ServiceConnection, boolean)` | ShizukuProcessRunner | **No.** Replacement route, as documented for the 13.x API. Confirm with the `shizuku-api-dump` artifact from the CI run. |

**Required before a build is trusted:** check each signature against the actual `dev.rikka.shizuku:api:13.1.5` jar (the workflow can print them with `javap`), and confirm `newProcess`. Do not ship Shizuku operations until that is done.

## Other risks
- Android 14+ MediaProjection: the foreground-service type and `registerCallback` ordering were written from the documented requirements. Not tested.
- `resourceConfigurations += listOf("ar", "en")` keeps only Arabic and English resources from libraries. That is intended, but lint may warn about it.
- The debug build uses applicationId suffix `.debug`, so the installed package is `com.pastafps.app.debug`. This is deliberate and is recorded in the build report.

## Changes applied in this review
None. Versions were left as committed so the CI result shows the true state. Any change that a build requires must be recorded as a separate commit with the reason and the log line that motivated it.
