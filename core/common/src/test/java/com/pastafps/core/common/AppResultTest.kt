package com.pastafps.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppResultTest {
    @Test
    fun map_transforms_success_value() {
        val result = AppResult.Success(2).map { it * 3 }
        assertEquals(AppResult.Success(6), result)
    }

    @Test
    fun map_keeps_failure_reason_unchanged() {
        val failure = AppResult.Failure(UnavailableReason.NeedsShizuku("op"))
        val mapped = failure.map { "ignored" }
        assertTrue(mapped is AppResult.Failure)
        assertEquals(FeatureStatus.REQUIRES_SHIZUKU, (mapped as AppResult.Failure).reason.status)
    }
}
