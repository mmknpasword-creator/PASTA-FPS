package com.pastafps.core.data.capture

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import androidx.core.content.ContextCompat
import com.pastafps.core.model.capture.CaptureFailure
import com.pastafps.core.model.capture.CaptureResult
import com.pastafps.core.model.capture.ScreenCaptureGateway
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout

/**
 * Starts one capture. Each call needs fresh consent from the caller; the consent Intent is
 * never stored by this class.
 */
class MediaProjectionCaptureGateway(private val context: Context) : ScreenCaptureGateway {

    override fun consentIntent(): Intent =
        context.getSystemService(MediaProjectionManager::class.java).createScreenCaptureIntent()

    override suspend fun capture(resultCode: Int, consent: Intent): CaptureResult {
        if (resultCode != Activity.RESULT_OK) {
            return CaptureResult.Failed(CaptureFailure.CONSENT_DENIED)
        }
        val deferred = PendingCapture.begin()
        val intent = Intent(context, ScreenCaptureService::class.java)
            .putExtra(ScreenCaptureService.EXTRA_RESULT_CODE, resultCode)
            .putExtra(ScreenCaptureService.EXTRA_CONSENT, consent)
        return try {
            ContextCompat.startForegroundService(context, intent)
            withTimeout(CAPTURE_TIMEOUT_MS) { deferred.await() }
        } catch (e: TimeoutCancellationException) {
            PendingCapture.complete(CaptureResult.Failed(CaptureFailure.TIMEOUT))
            CaptureResult.Failed(CaptureFailure.TIMEOUT)
        } catch (e: CancellationException) {
            throw e
        } catch (e: SecurityException) {
            CaptureResult.Failed(CaptureFailure.PROJECTION_UNAVAILABLE)
        } catch (e: IllegalStateException) {
            // Android refuses to start a foreground service from the background.
            CaptureResult.Failed(CaptureFailure.SERVICE_ERROR)
        }
    }

    private companion object {
        const val CAPTURE_TIMEOUT_MS = 15_000L
    }
}
