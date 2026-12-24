package com.pastafps.feature.shizuku.platform

import android.content.ComponentName
import android.content.ServiceConnection
import android.os.IBinder
import com.pastafps.feature.shizuku.domain.CommandOutcome
import com.pastafps.feature.shizuku.domain.CommandRunner
import com.pastafps.feature.shizuku.domain.OperationRegistry
import com.pastafps.feature.shizuku.domain.RunFailure
import com.pastafps.feature.shizuku.service.IShellService
import com.pastafps.feature.shizuku.service.ShellProtocol
import com.pastafps.feature.shizuku.service.ShizukuShellService
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku

/**
 * Runs an allowlisted command through Shizuku's supported UserService API.
 *
 * Shizuku.newProcess is private in 13.1.5 and is not used. Each command binds a
 * [ShizukuShellService] (which runs in Shizuku's process), calls it once, and unbinds.
 * The service enforces the allowlist, the output limit, and the timeout again.
 *
 * UNVERIFIED: Shizuku.UserServiceArgs, Shizuku.bindUserService and unbindUserService are called
 * as documented for the 13.x API. Confirm them against the built artifact (see the CI API dump step).
 */
class ShizukuProcessRunner(
    private val io: CoroutineDispatcher,
    private val appPackage: String,
) : CommandRunner {

    override suspend fun run(argv: List<String>, maxOutputBytes: Int, timeoutMs: Long): CommandOutcome {
        if (!OperationRegistry.isAllowedArgv(argv)) return CommandOutcome.Failed(RunFailure.ERROR)
        if (!ShellProtocol.limitsAreValid(maxOutputBytes, timeoutMs)) return CommandOutcome.Failed(RunFailure.ERROR)

        val args = Shizuku.UserServiceArgs(
            ComponentName(appPackage, ShizukuShellService::class.java.name),
        ).processNameSuffix("shell")

        val connection = ShellConnection()
        val bound = try {
            Shizuku.bindUserService(args, connection)
            true
        } catch (e: Throwable) {
            false
        }
        if (!bound) return CommandOutcome.Failed(RunFailure.NOT_CONNECTED)

        try {
            val service = withTimeoutOrNull(BIND_TIMEOUT_MS) { connection.service.await() }
                ?: return CommandOutcome.Failed(RunFailure.START_FAILED)

            // A binder call blocks, so it runs on the IO dispatcher. The service enforces timeoutMs itself.
            val reply = withContext(io) {
                try {
                    service.run(argv.toTypedArray(), maxOutputBytes, timeoutMs)
                } catch (e: Throwable) {
                    null
                }
            } ?: return CommandOutcome.Failed(RunFailure.ERROR)

            return ShellProtocol.replyToOutcome(
                error = reply.getString(ShellProtocol.KEY_ERROR),
                exitCode = reply.getInt(ShellProtocol.KEY_EXIT_CODE),
                output = reply.getString(ShellProtocol.KEY_OUTPUT).orEmpty(),
                truncated = reply.getBoolean(ShellProtocol.KEY_TRUNCATED),
                timedOut = reply.getBoolean(ShellProtocol.KEY_TIMED_OUT),
            )
        } finally {
            // Release the service process after every command so nothing stays bound.
            runCatching { Shizuku.unbindUserService(args, connection, true) }
        }
    }

    private class ShellConnection : ServiceConnection {
        val service = CompletableDeferred<IShellService?>()

        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            service.complete(binder?.let { IShellService.Stub.asInterface(it) })
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            service.complete(null)
        }
    }

    private companion object {
        const val BIND_TIMEOUT_MS = 10_000L
    }
}
