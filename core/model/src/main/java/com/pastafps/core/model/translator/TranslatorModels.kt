package com.pastafps.core.model.translator

import android.graphics.Bitmap

/**
 * Language tags used by the translator. OCR support is listed explicitly, so Arabic is NOT
 * an OCR source: no Arabic text recognizer is integrated or verified.
 */
object TranslatorLanguages {
    const val ENGLISH = "en"
    const val CHINESE = "zh"
    const val JAPANESE = "ja"
    const val KOREAN = "ko"
    const val ARABIC = "ar"

    /** Languages the OCR stage can read. Each one is a separate recognizer. */
    val ocrSources: Set<String> = setOf(ENGLISH, CHINESE, JAPANESE, KOREAN)

    /** Targets offered in the UI. Arabic is the default. */
    val targets: Set<String> = setOf(ARABIC, ENGLISH)

    /** Order used when the source language is automatic. */
    val autoOrder: List<String> = listOf(ENGLISH, CHINESE, JAPANESE, KOREAN)
}

/** Pixel coordinates in the captured frame. Right and bottom are exclusive. */
data class PixelRect(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width: Int get() = right - left
    val height: Int get() = bottom - top
}

const val MIN_SELECTION_PX = 32

/**
 * Clamps a selection to the frame. Returns null when the result is smaller than [minSide] on
 * either side, because such a region cannot hold readable text.
 */
fun PixelRect.fitWithin(maxWidth: Int, maxHeight: Int, minSide: Int = MIN_SELECTION_PX): PixelRect? {
    val clamped = PixelRect(
        left = left.coerceIn(0, maxWidth),
        top = top.coerceIn(0, maxHeight),
        right = right.coerceIn(0, maxWidth),
        bottom = bottom.coerceIn(0, maxHeight),
    )
    return if (clamped.width >= minSide && clamped.height >= minSide) clamped else null
}

/** A frame held in memory for the duration of one translator session. Never written to disk. */
interface CapturedImage {
    val width: Int
    val height: Int
    fun release()
}

class BitmapImage(val bitmap: Bitmap) : CapturedImage {
    override val width: Int get() = bitmap.width
    override val height: Int get() = bitmap.height

    override fun release() {
        if (!bitmap.isRecycled) bitmap.recycle()
    }
}

interface ImageCropper {
    /** Returns a NEW image for the region. The caller releases it. */
    fun crop(image: CapturedImage, region: PixelRect): CapturedImage
}

/** Reasons a translator step failed. The UI maps each one to a clear message. */
enum class TranslatorFailure {
    NO_TEXT_FOUND,
    LANGUAGE_UNDETERMINED,
    SAME_LANGUAGE,
    UNSUPPORTED_SOURCE,
    UNSUPPORTED_TARGET,
    OCR_FAILED,
    DETECTION_FAILED,
    MODEL_UNAVAILABLE,
    TRANSLATION_FAILED,
}

sealed interface OcrResult {
    data class Text(val text: String) : OcrResult
    data class Failed(val reason: TranslatorFailure) : OcrResult
}

sealed interface DetectionResult {
    data class Detected(val tag: String) : DetectionResult
    data object Undetermined : DetectionResult
    data class Failed(val reason: TranslatorFailure) : DetectionResult
}

sealed interface TranslationResult {
    data class Translated(val text: String) : TranslationResult
    data class Failed(val reason: TranslatorFailure) : TranslationResult
}

/** OCR for one or more languages. Implemented with ML Kit in :core:data. */
interface TextRecognizer {
    val supportedLanguages: Set<String>
    suspend fun recognize(image: CapturedImage, languageTag: String): OcrResult
    fun release()
}

interface LanguageDetector {
    suspend fun detect(text: String): DetectionResult
    fun release()
}

interface Translator {
    suspend fun translate(text: String, sourceTag: String, targetTag: String): TranslationResult
    fun release()
}

sealed interface TranslationOutcome {
    data class Translated(
        val sourceTag: String,
        val targetTag: String,
        val originalText: String,
        val translatedText: String,
    ) : TranslationOutcome

    data class Failed(val reason: TranslatorFailure) : TranslationOutcome
}

/** Pure check: true when nearly every sampled pixel is dark, which suggests blocked capture. */
fun isMostlyBlack(argbSamples: IntArray, maxLuma: Int = 16, ratio: Double = 0.98): Boolean {
    if (argbSamples.isEmpty()) return false
    val dark = argbSamples.count { px ->
        val r = (px shr 16) and 0xFF
        val g = (px shr 8) and 0xFF
        val b = px and 0xFF
        (r + g + b) / 3 <= maxLuma
    }
    return dark.toDouble() / argbSamples.size >= ratio
}
