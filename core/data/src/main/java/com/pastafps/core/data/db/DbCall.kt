package com.pastafps.core.data.db

import android.database.sqlite.SQLiteException
import com.pastafps.core.common.AppResult
import com.pastafps.core.model.FailureCodes
import com.pastafps.core.model.dbFailure
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/**
 * Runs a database operation on the IO dispatcher and converts exceptions into typed failures.
 * Cancellation is always rethrown so structured concurrency keeps working.
 */
internal suspend fun <T> dbCall(
    io: CoroutineDispatcher,
    block: suspend () -> AppResult<T>,
): AppResult<T> = withContext(io) {
    try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: IllegalArgumentException) {
        dbFailure(FailureCodes.INVALID_INPUT)
    } catch (e: SQLiteException) {
        dbFailure(FailureCodes.DATABASE)
    }
}
