package com.pastafps.core.data.ml

import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.pastafps.core.model.translator.BitmapImage
import com.pastafps.core.model.translator.CapturedImage
import com.pastafps.core.model.translator.OcrResult
import com.pastafps.core.model.translator.TranslatorFailure
import com.pastafps.core.model.translator.TranslatorLanguages
import com.google.mlkit.vision.text.TextRecognizer as MlTextRecognizer
import com.pastafps.core.model.translator.TextRecognizer
import kotlinx.coroutines.CancellationException

/**
 * OCR through ML Kit, one recognizer per script. Runs on-device.
 * Arabic is intentionally absent from [supportedLanguages].
 */
class MlKitTextRecognizer : TextRecognizer {

    override val supportedLanguages: Set<String> = TranslatorLanguages.ocrSources
    private val recognizers = HashMap<String, MlTextRecognizer>()

    private fun recognizerFor(tag: String): MlTextRecognizer? {
        recognizers[tag]?.let { return it }
        val created: MlTextRecognizer = when (tag) {
            TranslatorLanguages.ENGLISH -> TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            TranslatorLanguages.CHINESE -> TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())
            TranslatorLanguages.JAPANESE -> TextRecognition.getClient(JapaneseTextRecognizerOptions.Builder().build())
            TranslatorLanguages.KOREAN -> TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build())
            else -> return null
        }
        recognizers[tag] = created
        return created
    }

    override suspend fun recognize(image: CapturedImage, languageTag: String): OcrResult {
        val bitmap = (image as? BitmapImage)?.bitmap
            ?: return OcrResult.Failed(TranslatorFailure.OCR_FAILED)
        val recognizer = recognizerFor(languageTag)
            ?: return OcrResult.Failed(TranslatorFailure.UNSUPPORTED_SOURCE)
        return try {
            val text = recognizer.process(InputImage.fromBitmap(bitmap, 0)).await()
            OcrResult.Text(text.text)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            OcrResult.Failed(TranslatorFailure.OCR_FAILED)
        }
    }

    override fun release() {
        recognizers.values.forEach { it.close() }
        recognizers.clear()
    }
}
