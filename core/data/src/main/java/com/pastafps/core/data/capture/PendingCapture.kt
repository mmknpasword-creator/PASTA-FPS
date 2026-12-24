package com.pastafps.core.data.capture

import com.pastafps.core.model.capture.CaptureResult
import kotlinx.coroutines.CompletableDeferred

/**
 * Hands one capture result from [ScreenCaptureService] back to the waiting gateway call.
 * Process-scoped on purpose: the service is created by Android, not by our container.
 * Only one capture may be pending at a time.
 */
object PendingCapture {
    private val lock = Any()
    private var pending: CompletableDeferred<CaptureResult>? = null

    fun begin(): CompletableDeferred<CaptureResult> = synchronized(lock) {
        CompletableDeferred<CaptureResult>().also { pending = it }
    }

    fun complete(result: CaptureResult) {
        val deferred = synchronized(lock) {
            val current = pending
            pending = null
            current
        }
        deferred?.complete(result)
    }
}
