package com.pastafps.feature.shizuku

import com.pastafps.feature.shizuku.domain.OperationRegistry
import com.pastafps.feature.shizuku.domain.Reversibility
import com.pastafps.feature.shizuku.domain.Risk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** NOT RUN: no compiler available. Guards the allowlist itself. */
class OperationAllowlistTest {

    @Test
    fun every_operation_is_read_only_and_has_no_risk() {
        OperationRegistry.operations.forEach { op ->
            assertEquals("op=${op.id}", Reversibility.NOT_APPLICABLE_READ_ONLY, op.reversibility)
            assertEquals("op=${op.id}", Risk.NONE, op.risk)
        }
    }

    @Test
    fun every_operation_documents_its_requirements_and_results() {
        OperationRegistry.operations.forEach { op ->
            assertTrue(op.requirements.isNotBlank())
            assertTrue(op.compatibility.isNotBlank())
            assertTrue(op.risks.isNotBlank())
            assertTrue(op.expectedResult.isNotBlank())
        }
    }

    @Test
    fun operation_ids_are_unique() {
        val ids = OperationRegistry.operations.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun no_operation_uses_a_shell_interpreter_or_privilege_escalation() {
        val forbidden = setOf("sh", "bash", "su", "toybox", "setprop", "settings", "echo", "rm", "chmod")
        OperationRegistry.operations.forEach { op ->
            assertFalse("op=${op.id} uses ${op.argv.first()}", op.argv.first() in forbidden)
        }
    }

    @Test
    fun no_operation_writes_to_kernel_frequency_thermal_or_settings_paths() {
        val banned = listOf("/sys", "/proc", "scaling", "governor", "cpufreq", "thermal_zone", "put ", "write")
        OperationRegistry.operations.forEach { op ->
            val joined = op.argv.joinToString(" ")
            banned.forEach { word -> assertFalse("op=${op.id} contains $word", joined.contains(word)) }
        }
    }

    @Test
    fun only_exact_reviewed_argument_lists_are_allowed() {
        assertTrue(OperationRegistry.isAllowedArgv(listOf("id")))
        assertTrue(OperationRegistry.isAllowedArgv(listOf("dumpsys", "battery")))
        assertFalse(OperationRegistry.isAllowedArgv(listOf("id", "-a")))
        assertFalse(OperationRegistry.isAllowedArgv(listOf("sh", "-c", "id")))
        assertFalse(OperationRegistry.isAllowedArgv(emptyList()))
    }

    @Test
    fun unknown_operation_ids_are_not_found() {
        assertNull(OperationRegistry.find("run_arbitrary_command"))
        assertNotNull(OperationRegistry.find("read_identity"))
    }
}
