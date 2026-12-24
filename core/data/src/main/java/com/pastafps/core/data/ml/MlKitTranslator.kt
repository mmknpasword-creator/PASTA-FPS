package com.pastafps.core.data.ml

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import com.pastafps.core.model.translator.TranslationResult
import com.pastafps.core.model.translator.TranslatorFailure
import com.pastafps.core.model.translator.Translator
import kotlinx.coroutines.CancellationException
import com.google.mlkit.nl.translate.Translator as MlTranslator

/**
 * On-device translation through ML Kit.
 *
 * The first use of a language pair downloads its model (network required). Later uses work
 * offline. Each pair keeps one translator until [release] closes them all.
 *
 * Pairs are not claimed as verified. Only the pairs listed in KNOWN_LIMITATIONS.md are
 * expected to work, and that list is still unverified on a device.
 */
class MlKitTranslator : Translator {

    private val translators = HashMap<String, MlTranslator>()

    private fun translatorFor(sourceTag: String, targetTag: String): MlTranslator {
        val key = "$sourceTag>$targetTag"
        translators[key]?.let { return it }
        val options = TranslatorOptions.Builder()
            .setSourceLanguage(sourceTag)
            .setTargetLanguage(targetTag)
            .build()
        return Translation.getClient(options).also { translators[key] = it }
    }

    override suspend fun translate(text: String, sourceTag: String, targetTag: String): TranslationResult {
        val translator = translatorFor(sourceTag, targetTag)
        try {
            translator.downloadModelIfNeeded(DownloadConditions.Builder().build()).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return TranslationResult.Failed(TranslatorFailure.MODEL_UNAVAILABLE)
        }
        return try {
            TranslationResult.Translated(translator.translate(text).await())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            TranslationResult.Failed(TranslatorFailure.TRANSLATION_FAILED)
        }
    }

    override fun release() {
        translators.values.forEach { it.close() }
        translators.clear()
    }
}
