# Architecture

## Modules

| Module | Kind | Responsibility | Status |
|---|---|---|---|
| `:app` | Android app | Application, Activity, dependency container (`AppContainer`), root navigation, per-app language | Phase 2 (source) |
| `:core:common` | Android library (pure logic) | `AppResult`, `UnavailableReason`, `FeatureStatus`, `DispatcherProvider` | Phase 1 (source) |
| `:core:model` | Android library (domain) | Domain models, failure codes, repository and platform **interfaces** | Phase 2 (source) |
| `:core:data` | Android library (implementation) | Room database, DAOs, repository implementations, PackageManager adapters | Phase 2 (source) |
| `:core:designsystem` | Android library (Compose) | PASTA FPS colors, Material 3 dark theme, typography | Phase 1 (source) |
| `:feature:gamingspace` | Android library (Compose) | Gaming Space screen, ViewModel, filter logic, strings | Phase 2 (source) |

## Dependency rules
- `:app` may depend on any module and is the only place where implementations are chosen.
- Feature modules depend on `:core:model` (interfaces) and `:core:designsystem`. They never import `:core:data` and never import Room.
- `:core:data` implements `:core:model` interfaces. Replacing Room means writing a new implementation of the same interfaces and changing one line in `AppContainer`.
- Feature modules never depend on each other.

## Data flow (Gaming Space)
```
GamingSpaceScreen (Compose)
   └─ GamingSpaceViewModel  (StateFlow<GamingSpaceUiState>)
        ├─ GameLibraryRepository   (interface, :core:model)
        │     └─ RoomGameLibraryRepository (:core:data) → LibraryDatabase (Room, SQLite)
        ├─ CategoryRepository      (interface) → RoomCategoryRepository
        ├─ InstalledAppsRepository (interface) → PackageInstalledAppsRepository (PackageManager)
        └─ GameLauncher            (interface) → PackageGameLauncher (startActivity)
   AppIconProvider (interface) → PackageAppIconProvider (LruCache, 4 MB)
```
The ViewModel is created with a manual `ViewModelProvider.Factory`. Hilt/Koin are not used, so there are no unverified DI dependencies.

## Threading
- All database and PackageManager work runs on `DispatcherProvider.io`.
- The ViewModel's `StateFlow` is shared with `SharingStarted.WhileSubscribed(5 s)`, so no collection happens while the screen is not visible.
- No service, worker, polling loop, wake lock, or screen capture exists in Phase 2.

## Language and direction
- Default resources are Arabic (`values/`); English is in `values-en/`.
- `AppLanguage` sets the per-app locale to `ar` on first launch using AppCompat per-app locales.
- Layout direction follows the locale automatically (RTL for Arabic, LTR for English). Direction is not forced in code.

## Launch and focus (Phase 3)
- `:core:model/launch`: `LaunchGameUseCase` (availability, then launch, then session and history), `GameSessionTracker` (StateFlow hook for the overlay), `AppAvailability`.
- `:core:model/focus`: `buildFocusReport`, which states for every setting whether it is applied and why it is not.
- `:feature:gamingspace/focus`: `GameFocusViewModel` and `GameFocusDependencies`.
- Gaming Space and Game Focus share one launch use case, so behavior is identical on both paths.

## Game Turbo and translator (Phase 4)
- `:core:model/metrics`: `Reading` (Measured or Unavailable), `DeviceSnapshot`, `DeviceMetricsSource`.
- `:core:model/translator`: `TranslatorLanguages`, `PixelRect`, `CapturedImage`, `ImageCropper`, OCR / detection / translation interfaces, `TranslationPipeline`.
- `:core:model/capture`: `ScreenCaptureGateway`, `CaptureResult`, `CaptureFailure`.
- `:core:data`: Android and ML Kit adapters, `ScreenCaptureService`, `AndroidDeviceMetricsSource`, `BitmapCropper`.
- `:feature:gameturbo`: `GameTurboViewModel`, `ScreenTranslatorViewModel`, `GameTurboScreen`, `FrameGeometry`.
- Routing: `PastaRoot` holds `turboPackage` and shows Game Turbo full screen above the tabs. Feature modules never depend on each other, so Game Focus reaches Game Turbo through a callback that the app provides.
- Dependency direction: feature:gameturbo -> core:model, core:designsystem. core:data implements core:model. app wires everything.

## Shizuku (Phase 5, optional module)
- `:feature:shizuku` is self-contained. Only `:app` depends on it. No other module imports it.
- `domain/` is pure Kotlin: identity, connection and permission states, the read-only allowlist, the guard, the bounded audit log, and the runner.
- `platform/` holds the official Shizuku API calls: listeners (started and stopped with the screen), the request, and the bounded process runner.
- `ui/` holds the ViewModel and screen. The app container and root route connect it, and the Overview tab opens it.

## Translator and Shizuku (interfaces planned, not implemented)
Unchanged from Phase 1: translator interfaces (`ScreenRegionCapture`, `TextRecognizer`, `Translator`) and the Shizuku `OperationRegistry` allowlist are designed in the planning notes and will be added in their phases. No code for them exists yet.
