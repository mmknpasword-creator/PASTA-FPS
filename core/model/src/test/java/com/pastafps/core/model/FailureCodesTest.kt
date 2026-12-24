package com.pastafps.core.model

import com.pastafps.core.common.AppResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FailureCodesTest {
    @Test
    fun code_is_read_back_from_failure() {
        val failure = dbFailure(FailureCodes.CATEGORY_DUPLICATE)
        assertEquals(FailureCodes.CATEGORY_DUPLICATE, failure.code())
    }

    @Test
    fun code_is_null_for_non_string_reasons() {
        val failure = AppResult.Failure(com.pastafps.core.common.UnavailableReason.NeedsShizuku("op"))
        assertNull(failure.code())
    }
}
