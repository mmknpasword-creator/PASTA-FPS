package com.pastafps.core.model.capture

import android.content.Intent
import com.pastafps.core.model.translator.CapturedImage

/**
 * One-shot screen capture. The user must press a button, then approve Android's consent dialog.
 * Consent is requested every time; a previous approval is never reused.
 */
interface ScreenCaptureGateway {
    /** Intent for Android's consent dialog. Launch it with startActivityForResult. */
    fun consentIntent(): Intent

    /** Captures exactly one frame. Call only after the consent result is RESULT_OK. */
    suspend fun capture(resultCode: Int, consent: Intent): CaptureResult
}

enum class CaptureFailure {
    CONSENT_DENIED,
    CONSENT_MISSING,
    TIMEOUT,
    PROJECTION_UNAVAILABLE,

    /** Every sampled pixel was black. This usually means the app blocks capture (FLAG_SECURE) or shows protected video. */
    BLANK_FRAME,
    SERVICE_ERROR,
}

sealed interface CaptureResult {
    data class Captured(val image: CapturedImage) : CaptureResult
    data class Failed(val reason: CaptureFailure) : CaptureResult
}
