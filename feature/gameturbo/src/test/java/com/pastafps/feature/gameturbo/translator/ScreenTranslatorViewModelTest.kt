package com.pastafps.feature.gameturbo.translator

import android.app.Activity
import android.content.Intent
import com.pastafps.core.model.capture.CaptureFailure
import com.pastafps.core.model.capture.CaptureResult
import com.pastafps.core.model.translator.PixelRect
import com.pastafps.core.model.translator.TranslationOutcome
import com.pastafps.core.model.translator.TranslationPipeline
import com.pastafps.core.model.translator.TranslatorFailure
import com.pastafps.feature.gameturbo.FakeCapture
import com.pastafps.feature.gameturbo.FakeCropper
import com.pastafps.feature.gameturbo.FakeDetector
import com.pastafps.feature.gameturbo.FakeImage
import com.pastafps.feature.gameturbo.FakeRecognizer
import com.pastafps.feature.gameturbo.FakeTranslator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** NOT RUN: no compiler or test runner is available. Uses fakes for every platform boundary. */
@OptIn(ExperimentalCoroutinesApi::class)
class ScreenTranslatorViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class Harness(
        val capture: FakeCapture,
        val cropper: FakeCropper,
        val recognizer: FakeRecognizer,
    ) {
        val pipeline = TranslationPipeline(recognizer, FakeDetector(), FakeTranslator())
        val vm = ScreenTranslatorViewModel(capture, cropper, pipeline)
    }

    private fun harness(
        result: CaptureResult = CaptureResult.Captured(FakeImage()),
        text: Map<String, String> = mapOf("en" to "Hello"),
    ) = Harness(FakeCapture(result), FakeCropper(), FakeRecognizer(text))

    /** Drives the capture flow to the SELECTING phase. */
    private fun kotlinx.coroutines.test.TestScope.captureFrame(h: Harness) {
        h.vm.requestCapture()
        h.vm.onConsentResult(Activity.RESULT_OK, Intent())
        advanceUntilIdle()
    }

    @Test
    fun denied_consent_captures_nothing_and_reports_denial() = runTest(dispatcher) {
        val h = harness()
        h.vm.requestCapture()
        h.vm.onConsentResult(Activity.RESULT_CANCELED, null)
        advanceUntilIdle()

        assertEquals(CaptureFailure.CONSENT_DENIED, h.vm.uiState.value.captureFailure)
        assertEquals(TranslatorPhase.IDLE, h.vm.uiState.value.phase)
        assertEquals(0, h.capture.captureCalls)
    }

    @Test
    fun consent_result_without_a_pending_request_is_ignored() = runTest(dispatcher) {
        val h = harness()
        h.vm.onConsentResult(Activity.RESULT_OK, Intent())
        advanceUntilIdle()

        assertEquals(TranslatorPhase.IDLE, h.vm.uiState.value.phase)
        assertEquals(0, h.capture.captureCalls)
    }

    @Test
    fun approved_consent_captures_one_frame_and_waits_for_selection() = runTest(dispatcher) {
        val h = harness()
        captureFrame(h)

        assertEquals(1, h.capture.captureCalls)
        assertEquals(TranslatorPhase.SELECTING, h.vm.uiState.value.phase)
    }

    @Test
    fun blank_frame_is_reported_and_no_frame_is_kept() = runTest(dispatcher) {
        val h = harness(result = CaptureResult.Failed(CaptureFailure.BLANK_FRAME))
        captureFrame(h)

        assertEquals(CaptureFailure.BLANK_FRAME, h.vm.uiState.value.captureFailure)
        assertEquals(TranslatorPhase.IDLE, h.vm.uiState.value.phase)
    }

    @Test
    fun selection_is_clamped_to_the_frame_and_tiny_selections_are_ignored() = runTest(dispatcher) {
        val h = harness()
        captureFrame(h)

        h.vm.setSelection(PixelRect(-10, -10, 500, 500))
        assertEquals(PixelRect(0, 0, 500, 500), h.vm.uiState.value.selection)

        h.vm.setSelection(PixelRect(0, 0, 10, 10))
        assertEquals(PixelRect(0, 0, 500, 500), h.vm.uiState.value.selection)
    }

    @Test
    fun translate_crops_the_selection_runs_the_pipeline_and_releases_the_crop() = runTest(dispatcher) {
        val h = harness()
        captureFrame(h)
        h.vm.setSource("en")
        h.vm.setSelection(PixelRect(0, 0, 500, 400))

        h.vm.translate()
        advanceUntilIdle()

        assertEquals(PixelRect(0, 0, 500, 400), h.cropper.lastRegion)
        val outcome = h.vm.uiState.value.outcome
        assertTrue(outcome is TranslationOutcome.Translated)
        assertEquals("Hello", (outcome as TranslationOutcome.Translated).originalText)
        assertTrue(h.cropper.lastCropped!!.released)
        assertEquals(TranslatorPhase.RESULT, h.vm.uiState.value.phase)
    }

    @Test
    fun retry_runs_again_on_the_same_held_frame() = runTest(dispatcher) {
        val h = harness()
        captureFrame(h)
        h.vm.setSource("en")
        h.vm.translate()
        advanceUntilIdle()
        h.vm.translate()
        advanceUntilIdle()

        assertEquals(1, h.capture.captureCalls)
        assertEquals(2, h.cropper.cropCalls)
        assertTrue(h.vm.uiState.value.outcome is TranslationOutcome.Translated)
    }

    @Test
    fun arabic_as_source_is_refused_by_the_language_control() = runTest(dispatcher) {
        val h = harness()
        h.vm.setSource("ar")
        assertNull(h.vm.uiState.value.sourceTag)
    }

    @Test
    fun a_failed_translation_is_shown_as_a_result_not_a_crash() = runTest(dispatcher) {
        val h = harness(text = mapOf())
        captureFrame(h)
        h.vm.setSource("en")
        h.vm.translate()
        advanceUntilIdle()

        assertEquals(
            TranslationOutcome.Failed(TranslatorFailure.NO_TEXT_FOUND),
            h.vm.uiState.value.outcome,
        )
    }

    @Test
    fun close_releases_the_held_frame_and_the_pipeline_and_resets_the_session() = runTest(dispatcher) {
        val h = harness()
        captureFrame(h)
        h.vm.setSource("zh")
        h.vm.close()
        advanceUntilIdle()

        assertTrue(h.recognizer.released)
        assertEquals(TranslatorPhase.IDLE, h.vm.uiState.value.phase)
        assertNull(h.vm.uiState.value.frame)
        // Language choice survives the session; the frame does not.
        assertEquals("zh", h.vm.uiState.value.sourceTag)
    }

    @Test
    fun translate_without_a_held_frame_does_nothing() = runTest(dispatcher) {
        val h = harness()
        h.vm.translate()
        advanceUntilIdle()

        assertEquals(0, h.cropper.cropCalls)
        assertEquals(TranslatorPhase.IDLE, h.vm.uiState.value.phase)
    }
}
