package com.pastafps.core.data.capture

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.pastafps.core.data.R
import com.pastafps.core.model.capture.CaptureFailure
import com.pastafps.core.model.capture.CaptureResult
import com.pastafps.core.model.translator.BitmapImage
import com.pastafps.core.model.translator.isMostlyBlack
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Foreground service required by Android 14+ before a MediaProjection can create a virtual display.
 *
 * It runs only for one capture: it captures a single frame, reports it through [PendingCapture],
 * releases the projection, virtual display, and image reader, and stops itself. It never records
 * video, never writes files, and never sends data off the device.
 */
class ScreenCaptureService : Service() {

    private var workerThread: HandlerThread? = null
    private var worker: Handler? = null

    override fun onCreate() {
        super.onCreate()
        createChannelIfNeeded()
        workerThread = HandlerThread("pasta-fps-capture").also { it.start() }
        worker = Handler(workerThread!!.looper)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Must be called within a few seconds of starting the service.
        startForegroundCompat()

        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED) ?: Activity.RESULT_CANCELED
        val consent = intent?.let { readConsent(it) }
        when {
            resultCode != Activity.RESULT_OK -> finish(CaptureResult.Failed(CaptureFailure.CONSENT_DENIED))
            consent == null -> finish(CaptureResult.Failed(CaptureFailure.CONSENT_MISSING))
            else -> worker?.post { captureOneFrame(resultCode, consent) }
                ?: finish(CaptureResult.Failed(CaptureFailure.SERVICE_ERROR))
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        workerThread?.quitSafely()
        workerThread = null
        worker = null
        super.onDestroy()
    }

    private fun captureOneFrame(resultCode: Int, consent: Intent) {
        val handler = worker ?: return finish(CaptureResult.Failed(CaptureFailure.SERVICE_ERROR))
        var projection: MediaProjection? = null
        var display: VirtualDisplay? = null
        var reader: ImageReader? = null
        val delivered = AtomicBoolean(false)

        fun release() {
            display?.release()
            reader?.close()
            projection?.stop()
            display = null
            reader = null
            projection = null
        }

        fun deliverOnce(result: CaptureResult) {
            if (!delivered.compareAndSet(false, true)) return
            release()
            finish(result)
        }

        try {
            val manager = getSystemService(MediaProjectionManager::class.java)
                ?: return deliverOnce(CaptureResult.Failed(CaptureFailure.PROJECTION_UNAVAILABLE))
            val mp = manager.getMediaProjection(resultCode, consent)
                ?: return deliverOnce(CaptureResult.Failed(CaptureFailure.PROJECTION_UNAVAILABLE))
            projection = mp

            // Android 14+ requires a callback to be registered before a virtual display is created.
            mp.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() {
                    deliverOnce(CaptureResult.Failed(CaptureFailure.PROJECTION_UNAVAILABLE))
                }
            }, handler)

            val metrics = resources.displayMetrics
            val width = metrics.widthPixels
            val height = metrics.heightPixels
            val imageReader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
            reader = imageReader

            imageReader.setOnImageAvailableListener({ source ->
                val image = source.acquireLatestImage()
                val result = try {
                    if (image == null) {
                        CaptureResult.Failed(CaptureFailure.SERVICE_ERROR)
                    } else {
                        val bitmap = imageToBitmap(image)
                        if (isBlank(bitmap)) {
                            bitmap.recycle()
                            CaptureResult.Failed(CaptureFailure.BLANK_FRAME)
                        } else {
                            CaptureResult.Captured(BitmapImage(bitmap))
                        }
                    }
                } catch (e: Exception) {
                    CaptureResult.Failed(CaptureFailure.SERVICE_ERROR)
                } finally {
                    image?.close()
                }
                deliverOnce(result)
            }, handler)

            display = mp.createVirtualDisplay(
                "PastaFpsTurboCapture",
                width,
                height,
                metrics.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                imageReader.surface,
                null,
                handler,
            )

            // Watchdog: if no frame arrives, stop instead of holding the projection forever.
            handler.postDelayed({
                deliverOnce(CaptureResult.Failed(CaptureFailure.TIMEOUT))
            }, FRAME_WAIT_MS)
        } catch (e: SecurityException) {
            deliverOnce(CaptureResult.Failed(CaptureFailure.PROJECTION_UNAVAILABLE))
        } catch (e: Exception) {
            deliverOnce(CaptureResult.Failed(CaptureFailure.SERVICE_ERROR))
        }
    }

    /** Copies one RGBA frame into an ARGB bitmap, handling row padding. */
    private fun imageToBitmap(image: android.media.Image): Bitmap {
        val plane = image.planes[0]
        val rowPadding = plane.rowStride - plane.pixelStride * image.width
        val padded = Bitmap.createBitmap(
            image.width + rowPadding / plane.pixelStride,
            image.height,
            Bitmap.Config.ARGB_8888,
        )
        padded.copyPixelsFromBuffer(plane.buffer)
        val exact = Bitmap.createBitmap(padded, 0, 0, image.width, image.height)
        if (exact !== padded) padded.recycle()
        return exact
    }

    /** Samples a grid of pixels so the check stays cheap on large frames. */
    private fun isBlank(bitmap: Bitmap): Boolean {
        val columns = 16
        val rows = 16
        val samples = IntArray(columns * rows)
        var index = 0
        for (row in 0 until rows) {
            for (col in 0 until columns) {
                val x = (col * (bitmap.width - 1)) / (columns - 1)
                val y = (row * (bitmap.height - 1)) / (rows - 1)
                samples[index++] = bitmap.getPixel(x, y)
            }
        }
        return isMostlyBlack(samples)
    }

    private fun finish(result: CaptureResult) {
        PendingCapture.complete(result)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun startForegroundCompat() {
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_crop)
            .setContentTitle(getString(R.string.capture_notification_title))
            .setContentText(getString(R.string.capture_notification_text))
            .setOngoing(true)
            .build()
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, type)
    }

    private fun createChannelIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, getString(R.string.capture_channel_name), NotificationManager.IMPORTANCE_LOW),
        )
    }

    @Suppress("DEPRECATION")
    private fun readConsent(intent: Intent): Intent? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(EXTRA_CONSENT, Intent::class.java)
        } else {
            intent.getParcelableExtra(EXTRA_CONSENT)
        }

    companion object {
        const val EXTRA_RESULT_CODE = "com.pastafps.capture.RESULT_CODE"
        const val EXTRA_CONSENT = "com.pastafps.capture.CONSENT"
        private const val CHANNEL_ID = "pasta_fps_capture"
        private const val NOTIFICATION_ID = 4101
        private const val FRAME_WAIT_MS = 10_000L
    }
}
