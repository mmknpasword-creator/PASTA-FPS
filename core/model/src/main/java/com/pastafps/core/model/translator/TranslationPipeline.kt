package com.pastafps.core.model.translator

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * OCR, then language detection, then translation. Depends only on the three interfaces.
 *
 * Cancellation: each step checks the coroutine's state, so a stale request stops as soon as
 * the caller cancels it.
 *
 * Automatic source: text is read in [TranslatorLanguages.autoOrder]. Text that is read as a
 * different language is read again with that language's recognizer, so Chinese, Japanese, and
 * Korean are not misread through the Latin recognizer.
 */
class TranslationPipeline(
    private val recognizer: TextRecognizer,
    private val detector: LanguageDetector,
    private val translator: Translator,
) {

    suspend fun run(image: CapturedImage, sourceTag: String?, targetTag: String): TranslationOutcome {
        if (targetTag !in TranslatorLanguages.targets) {
            return TranslationOutcome.Failed(TranslatorFailure.UNSUPPORTED_TARGET)
        }
        if (sourceTag != null) {
            if (sourceTag !in recognizer.supportedLanguages) {
                return TranslationOutcome.Failed(TranslatorFailure.UNSUPPORTED_SOURCE)
            }
            if (sourceTag == targetTag) {
                return TranslationOutcome.Failed(TranslatorFailure.SAME_LANGUAGE)
            }
        }

        currentCoroutineContext().ensureActive()
        val read = if (sourceTag != null) readWith(image, sourceTag) else readAuto(image)
        val ok = when (read) {
            is Read.Fail -> return TranslationOutcome.Failed(read.reason)
            is Read.Ok -> read
        }

        if (ok.source == targetTag) {
            return TranslationOutcome.Failed(TranslatorFailure.SAME_LANGUAGE)
        }

        currentCoroutineContext().ensureActive()
        return when (val translated = translator.translate(ok.text, ok.source, targetTag)) {
            is TranslationResult.Translated ->
                TranslationOutcome.Translated(ok.source, targetTag, ok.text, translated.text)
            is TranslationResult.Failed -> TranslationOutcome.Failed(translated.reason)
        }
    }

    fun release() {
        recognizer.release()
        detector.release()
        translator.release()
    }

    private suspend fun readWith(image: CapturedImage, tag: String): Read =
        when (val ocr = recognizer.recognize(image, tag)) {
            is OcrResult.Text ->
                if (ocr.text.isBlank()) Read.Fail(TranslatorFailure.NO_TEXT_FOUND)
                else Read.Ok(tag, ocr.text)
            is OcrResult.Failed -> Read.Fail(ocr.reason)
        }

    private suspend fun readAuto(image: CapturedImage): Read {
        var sawUndetermined = false
        for (tag in TranslatorLanguages.autoOrder) {
            currentCoroutineContext().ensureActive()
            val text = when (val ocr = recognizer.recognize(image, tag)) {
                is OcrResult.Text -> ocr.text
                is OcrResult.Failed -> return Read.Fail(ocr.reason)
            }
            if (text.isBlank()) continue

            when (val detection = detector.detect(text)) {
                is DetectionResult.Detected -> {
                    if (detection.tag == tag) return Read.Ok(tag, text)
                    if (detection.tag in TranslatorLanguages.ocrSources) {
                        return readWith(image, detection.tag)
                    }
                    return Read.Fail(TranslatorFailure.UNSUPPORTED_SOURCE)
                }
                is DetectionResult.Undetermined -> sawUndetermined = true
                is DetectionResult.Failed -> return Read.Fail(detection.reason)
            }
        }
        return Read.Fail(if (sawUndetermined) TranslatorFailure.LANGUAGE_UNDETERMINED else TranslatorFailure.NO_TEXT_FOUND)
    }

    private sealed interface Read {
        data class Ok(val source: String, val text: String) : Read
        data class Fail(val reason: TranslatorFailure) : Read
    }
}
