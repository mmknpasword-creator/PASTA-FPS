package com.pastafps.feature.shizuku.service

import android.os.Bundle
import com.pastafps.feature.shizuku.domain.OperationRegistry
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Runs inside the process that Shizuku starts (UID 2000 or 0, depending on how Shizuku was started).
 *
 * Every call is checked here again: argument list allowlist, limit ceilings, and a timeout that
 * destroys the process. Nothing received from the caller is ever passed to a shell interpreter;
 * the argument list is executed directly by ProcessBuilder.
 *
 * UNVERIFIED against Shizuku 13.1.5: the constructor and destroy convention follow Shizuku's
 * documented UserService pattern and have not been run on a device.
 */
class ShizukuShellService : IShellService.Stub() {

    override fun run(argv: Array<String>?, maxOutputBytes: Int, timeoutMs: Long): Bundle {
        val reply = Bundle()
        val arguments = argv?.toList().orEmpty()

        if (!OperationRegistry.isAllowedArgv(arguments)) {
            reply.putString(ShellProtocol.KEY_ERROR, ShellProtocol.ERROR_NOT_ALLOWLISTED)
            return reply
        }
        if (!ShellProtocol.limitsAreValid(maxOutputBytes, timeoutMs)) {
            reply.putString(ShellProtocol.KEY_ERROR, ShellProtocol.ERROR_INVALID_LIMITS)
            return reply
        }

        val process = try {
            ProcessBuilder(arguments).redirectErrorStream(true).start()
        } catch (e: IOException) {
            reply.putString(ShellProtocol.KEY_ERROR, ShellProtocol.ERROR_START_FAILED)
            return reply
        }

        var bytes = ByteArray(0)
        var truncated = false
        // Read concurrently so a full pipe cannot block the process while we wait for it.
        val reader = Thread {
            try {
                val (data, cut) = ShellProtocol.readBounded(process.inputStream, maxOutputBytes)
                bytes = data
                truncated = cut
            } catch (e: IOException) {
                // Stream closed after a timeout; keep what was read.
            }
        }
        reader.start()

        val finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
        if (!finished) {
            process.destroy()
            reader.join(READER_JOIN_MS)
            reply.putBoolean(ShellProtocol.KEY_TIMED_OUT, true)
            return reply
        }
        reader.join(READER_JOIN_MS)

        reply.putInt(ShellProtocol.KEY_EXIT_CODE, process.exitValue())
        reply.putString(ShellProtocol.KEY_OUTPUT, String(bytes, Charsets.UTF_8))
        reply.putBoolean(ShellProtocol.KEY_TRUNCATED, truncated)
        reply.putBoolean(ShellProtocol.KEY_TIMED_OUT, false)
        return reply
    }

    override fun destroy() {
        // Shizuku asks for destruction when the client unbinds with removal. Ending this process is the documented behavior.
        System.exit(0)
    }

    private companion object {
        const val READER_JOIN_MS = 2_000L
    }
}
