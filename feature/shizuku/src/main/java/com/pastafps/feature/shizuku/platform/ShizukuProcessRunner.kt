package com.pastafps.feature.shizuku.platform

import com.pastafps.feature.shizuku.domain.CommandOutcome
import com.pastafps.feature.shizuku.domain.CommandRunner
import com.pastafps.feature.shizuku.domain.OperationRegistry
import com.pastafps.feature.shizuku.domain.RunFailure
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.TimeUnit

/**
 * Runs an allowlisted command through the official Shizuku API (Shizuku.newProcess).
 *
 * Only argument lists that exactly match [OperationRegistry] are started. Output is read through a
 * bounded buffer and the remainder is drained and discarded. A timeout destroys the process.
 *
 * UNVERIFIED: Shizuku.newProcess is called as documented for API 13.x. Confirm the signature
 * against the pinned version on the device build.
 */
class ShizukuProcessRunner(private val io: CoroutineDispatcher) : CommandRunner {

    override suspend fun run(argv: List<String>, maxOutputBytes: Int, timeoutMs: Long): CommandOutcome {
        if (!OperationRegistry.isAllowedArgv(argv)) {
            return CommandOutcome.Failed(RunFailure.ERROR)
        }
        return coroutineScope {
            val process = withContext(io) {
                try {
                    Shizuku.newProcess(argv.toTypedArray(), null, null)
                } catch (e: Throwable) {
                    null
                }
            } ?: return@coroutineScope CommandOutcome.Failed(RunFailure.START_FAILED)

            val reader = async(io) { readBounded(process.inputStream, maxOutputBytes) }

            // waitFor with a timeout returns on time; it does not block the coroutine past the deadline.
            val finished = withContext(io) { process.waitFor(timeoutMs, TimeUnit.MILLISECONDS) }
            if (!finished) {
                process.destroy()
                runCatching { process.inputStream.close() }
                return@coroutineScope CommandOutcome.Failed(RunFailure.TIMEOUT)
            }

            val bounded = reader.await()
            CommandOutcome.Completed(process.exitValue(), bounded.text, bounded.truncated)
        }
    }

    private data class Bounded(val text: String, val truncated: Boolean)

    private fun readBounded(stream: InputStream, maxBytes: Int): Bounded {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(4096)
        var truncated = false
        try {
            while (true) {
                val read = stream.read(buffer)
                if (read < 0) break
                val room = maxBytes - out.size()
                if (room > 0) {
                    val keep = minOf(read, room)
                    out.write(buffer, 0, keep)
                    if (read > room) truncated = true
                } else {
                    truncated = true
                }
            }
        } catch (e: IOException) {
            // The stream was closed after a timeout. Keep what was read.
        }
        return Bounded(String(out.toByteArray(), Charsets.UTF_8), truncated)
    }
}
