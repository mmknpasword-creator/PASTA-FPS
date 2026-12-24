package com.pastafps.core.data.ml

import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.languageid.LanguageIdentifier
import com.pastafps.core.model.translator.DetectionResult
import com.pastafps.core.model.translator.LanguageDetector
import com.pastafps.core.model.translator.TranslatorFailure
import kotlinx.coroutines.CancellationException

/** Language identification through ML Kit. "und" means the model could not decide. */
class MlKitLanguageDetector : LanguageDetector {

    // Created on demand, so a released detector can be used again by the next session.
    private var identifier: LanguageIdentifier? = null

    private fun client(): LanguageIdentifier =
        identifier ?: LanguageIdentification.getClient().also { identifier = it }

    override suspend fun detect(text: String): DetectionResult = try {
        val tag = client().identifyLanguage(text).await()
        if (tag == "und") DetectionResult.Undetermined
        else DetectionResult.Detected(tag.substringBefore('-'))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        DetectionResult.Failed(TranslatorFailure.DETECTION_FAILED)
    }

    override fun release() {
        identifier?.close()
        identifier = null
    }
}
