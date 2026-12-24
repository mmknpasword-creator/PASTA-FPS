package com.pastafps.feature.gameturbo.translator

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pastafps.core.model.capture.CaptureFailure
import com.pastafps.core.model.capture.CaptureResult
import com.pastafps.core.model.capture.ScreenCaptureGateway
import com.pastafps.core.model.translator.BitmapImage
import com.pastafps.core.model.translator.CapturedImage
import com.pastafps.core.model.translator.ImageCropper
import com.pastafps.core.model.translator.PixelRect
import com.pastafps.core.model.translator.TranslationOutcome
import com.pastafps.core.model.translator.TranslationPipeline
import com.pastafps.core.model.translator.TranslatorFailure
import com.pastafps.core.model.translator.TranslatorLanguages
import com.pastafps.core.model.translator.fitWithin
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class TranslatorPhase { IDLE, AWAITING_CONSENT, CAPTURING, SELECTING, TRANSLATING, RESULT }

data class TranslatorUiState(
    val phase: TranslatorPhase = TranslatorPhase.IDLE,
    /** Preview of the held frame. Null when no frame is held. */
    val frame: BitmapImage? = null,
    /** Null means the whole frame is used. */
    val selection: PixelRect? = null,
    /** Null means automatic detection. */
    val sourceTag: String? = null,
    val targetTag: String = TranslatorLanguages.ARABIC,
    val outcome: TranslationOutcome? = null,
    val captureFailure: CaptureFailure? = null,
)

/**
 * One translator session inside Game Turbo.
 *
 * Lifecycle: requestCapture (explicit user action) -> consent (Android dialog, every time)
 * -> one frame held in memory -> optional region -> translate / retry -> close.
 *
 * close() cancels in-flight work, releases the held frame and the pipeline's ML Kit clients,
 * and is also called when the Game Turbo screen leaves composition and when the ViewModel clears.
 */
class ScreenTranslatorViewModel(
    private val capture: ScreenCaptureGateway,
    private val cropper: ImageCropper,
    private val pipeline: TranslationPipeline,
) : ViewModel() {

    private val _state = MutableStateFlow(TranslatorUiState())
    val uiState: StateFlow<TranslatorUiState> = _state.asStateFlow()

    private var heldFrame: CapturedImage? = null
    private var captureJob: Job? = null
    private var translateJob: Job? = null

    fun consentIntent(): Intent = capture.consentIntent()

    /** Called only from a button press. Clears any previous frame before asking for consent. */
    fun requestCapture() {
        captureJob?.cancel()
        translateJob?.cancel()
        releaseFrame()
        _state.update {
            TranslatorUiState(
                phase = TranslatorPhase.AWAITING_CONSENT,
                sourceTag = it.sourceTag,
                targetTag = it.targetTag,
            )
        }
    }

    /** Called with the result of Android's consent dialog. */
    fun onConsentResult(resultCode: Int, consent: Intent?) {
        if (_state.value.phase != TranslatorPhase.AWAITING_CONSENT) return
        val denied = resultCode != android.app.Activity.RESULT_OK
        if (denied || consent == null) {
            _state.update {
                it.copy(
                    phase = TranslatorPhase.IDLE,
                    captureFailure = if (denied) CaptureFailure.CONSENT_DENIED else CaptureFailure.CONSENT_MISSING,
                )
            }
            return
        }
        captureJob = viewModelScope.launch {
            _state.update { it.copy(phase = TranslatorPhase.CAPTURING) }
            when (val result = capture.capture(resultCode, consent)) {
                is CaptureResult.Captured -> {
                    heldFrame = result.image
                    _state.update {
                        it.copy(
                            phase = TranslatorPhase.SELECTING,
                            frame = result.image as? BitmapImage,
                            selection = null,
                            outcome = null,
                            captureFailure = null,
                        )
                    }
                }
                is CaptureResult.Failed -> _state.update {
                    it.copy(phase = TranslatorPhase.IDLE, captureFailure = result.reason)
                }
            }
        }
    }

    /** Sets the selection in frame pixels. Out-of-range selections are clamped; tiny ones are ignored. */
    fun setSelection(rect: PixelRect?) {
        val frame = heldFrame ?: return
        if (rect == null) {
            _state.update { it.copy(selection = null) }
            return
        }
        val fitted = rect.fitWithin(frame.width, frame.height) ?: return
        _state.update { it.copy(selection = fitted) }
    }

    fun clearSelection() = setSelection(null)

    fun setSource(tag: String?) {
        if (tag != null && tag !in TranslatorLanguages.ocrSources) return
        _state.update { it.copy(sourceTag = tag) }
    }

    fun setTarget(tag: String) {
        if (tag !in TranslatorLanguages.targets) return
        _state.update { it.copy(targetTag = tag) }
    }

    /** Translate the held frame (or its selection). Retry calls the same function. */
    fun translate() {
        val frame = heldFrame ?: return
        if (_state.value.phase == TranslatorPhase.TRANSLATING) return
        val snapshot = _state.value
        val region = snapshot.selection ?: PixelRect(0, 0, frame.width, frame.height)

        translateJob?.cancel()
        translateJob = viewModelScope.launch {
            _state.update { it.copy(phase = TranslatorPhase.TRANSLATING, outcome = null) }
            val cropped: CapturedImage = try {
                cropper.crop(frame, region)
            } catch (e: IllegalArgumentException) {
                _state.update {
                    it.copy(phase = TranslatorPhase.RESULT, outcome = TranslationOutcome.Failed(TranslatorFailure.OCR_FAILED))
                }
                return@launch
            }
            val outcome = try {
                pipeline.run(cropped, snapshot.sourceTag, snapshot.targetTag)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                TranslationOutcome.Failed(TranslatorFailure.TRANSLATION_FAILED)
            } finally {
                cropped.release()
            }
            _state.update { it.copy(phase = TranslatorPhase.RESULT, outcome = outcome) }
        }
    }

    /** Ends the session: cancels work, releases the frame and the ML Kit clients. Safe to call repeatedly. */
    fun close() {
        captureJob?.cancel()
        translateJob?.cancel()
        releaseFrame()
        pipeline.release()
        _state.update { TranslatorUiState(sourceTag = it.sourceTag, targetTag = it.targetTag) }
    }

    override fun onCleared() {
        close()
        super.onCleared()
    }

    private fun releaseFrame() {
        heldFrame?.release()
        heldFrame = null
    }

    companion object {
        fun factory(
            capture: ScreenCaptureGateway,
            cropper: ImageCropper,
            pipeline: TranslationPipeline,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                ScreenTranslatorViewModel(capture, cropper, pipeline) as T
        }
    }
}
