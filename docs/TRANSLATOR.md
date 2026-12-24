# AI Screen Translator (inside Game Turbo, Phase 4)

Status: **written, not compiled, not run on a device.** The OCR, language, and translation adapters use
ML Kit APIs written from memory and marked UNVERIFIED (see DEPENDENCIES.md).

## User flow
1. Press **Capture a frame** (explicit action). Nothing is captured before this press.
2. Android's consent dialog appears. **Consent is requested every time**; an earlier approval is never reused.
3. After approval, **one frame** is captured and held in memory. PASTA FPS does not store or upload it.
4. Drag on the frame to select text. With no selection, the whole frame is used.
5. Choose the source language (Auto, English, Chinese, Japanese, Korean). The target defaults to **Arabic**; English is also offered.
6. **Translate**. The result shows the original text and the translation. **Copy**, **Retry**, and **Close session** are available.

Closing the session, leaving Game Turbo, or clearing the ViewModel releases the frame, the crop, and the ML Kit clients.

## Interfaces (separate, all in :core:model/translator)
| Stage | Interface | Implementation (:core:data/ml) |
|---|---|---|
| Capture | `ScreenCaptureGateway` (:core:model/capture) | `MediaProjectionCaptureGateway` + `ScreenCaptureService` |
| OCR | `TextRecognizer` | `MlKitTextRecognizer` (Latin, Chinese, Japanese, Korean) |
| Language detection | `LanguageDetector` | `MlKitLanguageDetector` |
| Translation | `Translator` | `MlKitTranslator` |
| Orchestration | `TranslationPipeline` (pure, tested with fakes) | — |
| Crop | `ImageCropper` | `BitmapCropper` |

## Capture path (MediaProjection)
- The consent Intent comes from `MediaProjectionManager.createScreenCaptureIntent()`.
- `ScreenCaptureService` is a foreground service of type `mediaProjection`. Android 14+ requires this before a virtual display can be created. It runs **only for one capture**.
- The service creates one `VirtualDisplay` into an `ImageReader`, takes **one frame**, then **stops the projection**, releases the reader and display, and stops itself.
- A watchdog stops the service if no frame arrives within 10 seconds. The gateway times out after 15 seconds.
- A callback is registered before the virtual display is created (required on Android 14+).
- The service never records video and never writes files.

## Blank frames: apps that block capture
A window marked `FLAG_SECURE`, DRM-protected video, and some protected screens produce a **black frame**. PASTA FPS samples the frame and reports **BLANK_FRAME** instead of showing an empty result.

Known categories that may be blocked: banking and payment apps, streaming video, some games' protected screens, and any app that sets `FLAG_SECURE`. **This list has not been tested on the OPPO A6x.**

## OCR language support (honest status)
| Source | OCR recognizer | Status |
|---|---|---|
| English | ML Kit Latin | Integrated. UNVERIFIED on device. |
| Chinese | ML Kit Chinese | Integrated. UNVERIFIED on device. |
| Japanese | ML Kit Japanese | Integrated. UNVERIFIED on device. |
| Korean | ML Kit Korean | Integrated. UNVERIFIED on device. |
| **Arabic** | **none** | **Not supported.** Refused as a source (UNSUPPORTED_SOURCE). Not claimed. |

Targets: Arabic (default) and English. Other language pairs are not claimed; ML Kit translation availability for each pair is unverified.

## Auto source detection
Text is read with the Latin recognizer first. If the detector says it is Chinese, Japanese, or Korean, the same frame is read again with that recognizer. Undetermined text moves on to the next recognizer. This approach has not been measured for accuracy.

## Translation models and network
The first use of a language pair downloads its ML Kit model, which **requires a network connection**. After download, translation runs on device. Model downloads and ML Kit's use of Google Play services should be checked against Google's ML Kit privacy documentation before any release. PASTA FPS itself uploads nothing.

## Privacy and retention
- The frame lives in memory for one session. It is never written to disk.
- There is no save or share option for the frame.
- Only the text the user chooses to copy leaves the translator, and only through the user's own action.

## Resource release (checklist)
- Frame: released on Close, on a new capture, and when the screen leaves composition.
- Crop: released after each translation, including on failure or cancellation.
- Projection, virtual display, image reader: released in the service after one frame, on watchdog timeout, and on service destruction.
- ML Kit clients: closed on Close. They are recreated lazily on the next session.
- Stale requests: a new translate cancels the previous job.

## Not in this phase
- Continuous capture, live overlay translation, and region selection that persists across sessions. All are out of scope.
