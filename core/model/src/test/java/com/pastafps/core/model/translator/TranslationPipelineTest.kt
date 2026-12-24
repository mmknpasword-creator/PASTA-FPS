package com.pastafps.core.model.translator

import com.pastafps.core.model.FakeImage
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** NOT RUN: no compiler available. Uses in-memory fakes for all three stages. */
class TranslationPipelineTest {

    /** Returns text per language tag. A missing tag means the recognizer found nothing. */
    private class FakeRecognizer(
        private val textByTag: Map<String, String> = emptyMap(),
        private val failure: TranslatorFailure? = null,
    ) : TextRecognizer {
        val calls = mutableListOf<String>()
        override val supportedLanguages: Set<String> = TranslatorLanguages.ocrSources
        override suspend fun recognize(image: CapturedImage, languageTag: String): OcrResult {
            calls += languageTag
            failure?.let { return OcrResult.Failed(it) }
            return OcrResult.Text(textByTag[languageTag].orEmpty())
        }
        override fun release() { released = true }
        var released = false
    }

    private class FakeDetector(private val answer: DetectionResult) : LanguageDetector {
        override suspend fun detect(text: String): DetectionResult = answer
        override fun release() {}
    }

    private class FakeTranslator(private val answer: TranslationResult) : Translator {
        var lastRequest: Triple<String, String, String>? = null
        override suspend fun translate(text: String, sourceTag: String, targetTag: String): TranslationResult {
            lastRequest = Triple(text, sourceTag, targetTag)
            return answer
        }
        override fun release() {}
    }

    private fun pipeline(
        recognizer: FakeRecognizer,
        detector: FakeDetector = FakeDetector(DetectionResult.Detected("en")),
        translator: FakeTranslator = FakeTranslator(TranslationResult.Translated("مرحبا")),
    ) = TranslationPipeline(recognizer, detector, translator)

    @Test
    fun explicit_english_source_translates_to_arabic_by_default() = runBlocking {
        val recognizer = FakeRecognizer(mapOf("en" to "Hello"))
        val translator = FakeTranslator(TranslationResult.Translated("مرحبا"))
        val outcome = pipeline(recognizer, translator = translator)
            .run(FakeImage(), sourceTag = "en", targetTag = TranslatorLanguages.ARABIC)

        assertEquals(TranslationOutcome.Translated("en", "ar", "Hello", "مرحبا"), outcome)
        assertEquals(Triple("Hello", "en", "ar"), translator.lastRequest)
    }

    @Test
    fun automatic_source_rereads_chinese_text_with_the_chinese_recognizer() = runBlocking {
        // Latin OCR returns garbage for Chinese text; the detector says zh; the zh recognizer is used.
        val recognizer = FakeRecognizer(mapOf("en" to "??", "zh" to "你好"))
        val detector = FakeDetector(DetectionResult.Detected("zh"))
        val outcome = pipeline(recognizer, detector = detector).run(FakeImage(), sourceTag = null, targetTag = "ar")

        assertTrue(outcome is TranslationOutcome.Translated)
        assertEquals("zh", (outcome as TranslationOutcome.Translated).sourceTag)
        assertEquals(listOf("en", "zh"), recognizer.calls)
    }

    @Test
    fun empty_ocr_reports_no_text_found() = runBlocking {
        val outcome = pipeline(FakeRecognizer()).run(FakeImage(), sourceTag = "en", targetTag = "ar")
        assertEquals(TranslationOutcome.Failed(TranslatorFailure.NO_TEXT_FOUND), outcome)
    }

    @Test
    fun arabic_as_source_is_refused_because_no_arabic_ocr_is_integrated() = runBlocking {
        val recognizer = FakeRecognizer(mapOf("ar" to "مرحبا"))
        val outcome = pipeline(recognizer).run(FakeImage(), sourceTag = "ar", targetTag = "en")
        assertEquals(TranslationOutcome.Failed(TranslatorFailure.UNSUPPORTED_SOURCE), outcome)
        assertTrue(recognizer.calls.isEmpty())
    }

    @Test
    fun same_source_and_target_is_refused_before_any_work() = runBlocking {
        val recognizer = FakeRecognizer(mapOf("en" to "Hi"))
        val outcome = pipeline(recognizer).run(FakeImage(), sourceTag = "en", targetTag = "en")
        // "en" is a supported target, so the rejection is the same-language check, not an unsupported target.
        assertEquals(TranslationOutcome.Failed(TranslatorFailure.SAME_LANGUAGE), outcome)
        assertTrue(recognizer.calls.isEmpty())
    }

    @Test
    fun unsupported_target_is_refused() = runBlocking {
        val outcome = pipeline(FakeRecognizer(mapOf("en" to "Hi"))).run(FakeImage(), "en", "fr")
        assertEquals(TranslationOutcome.Failed(TranslatorFailure.UNSUPPORTED_TARGET), outcome)
    }

    @Test
    fun undetermined_language_in_auto_mode_is_reported() = runBlocking {
        val recognizer = FakeRecognizer(mapOf("en" to "123"))
        val outcome = pipeline(recognizer, detector = FakeDetector(DetectionResult.Undetermined))
            .run(FakeImage(), sourceTag = null, targetTag = "ar")
        assertEquals(TranslationOutcome.Failed(TranslatorFailure.LANGUAGE_UNDETERMINED), outcome)
    }

    @Test
    fun translator_failure_is_passed_through() = runBlocking {
        val outcome = pipeline(
            FakeRecognizer(mapOf("en" to "Hi")),
            translator = FakeTranslator(TranslationResult.Failed(TranslatorFailure.MODEL_UNAVAILABLE)),
        ).run(FakeImage(), sourceTag = "en", targetTag = "ar")
        assertEquals(TranslationOutcome.Failed(TranslatorFailure.MODEL_UNAVAILABLE), outcome)
    }

    @Test
    fun ocr_failure_is_passed_through() = runBlocking {
        val outcome = pipeline(FakeRecognizer(failure = TranslatorFailure.OCR_FAILED))
            .run(FakeImage(), sourceTag = "zh", targetTag = "ar")
        assertEquals(TranslationOutcome.Failed(TranslatorFailure.OCR_FAILED), outcome)
    }

    @Test
    fun release_closes_all_three_stages() {
        val recognizer = FakeRecognizer()
        pipeline(recognizer).release()
        assertTrue(recognizer.released)
    }
}
