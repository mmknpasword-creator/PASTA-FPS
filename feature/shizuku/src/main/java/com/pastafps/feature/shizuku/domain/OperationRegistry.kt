package com.pastafps.feature.shizuku.domain

enum class Risk { NONE, LOW, HIGH }

enum class Reversibility {
    /** Read-only: nothing changes, so there is nothing to reverse. */
    NOT_APPLICABLE_READ_ONLY,
    REVERSIBLE,
    IRREVERSIBLE,
}

/**
 * One reviewed operation. The command is a fixed argument list. It never comes from the UI or from
 * any text input, so no user-supplied string can become part of a command.
 */
data class ShizukuOperation(
    val id: String,
    val title: String,
    val description: String,
    val argv: List<String>,
    val maxOutputBytes: Int,
    val timeoutMs: Long,
    val reversibility: Reversibility,
    val risk: Risk,
    val requirements: String,
    val compatibility: String,
    val risks: String,
    val expectedResult: String,
)

/**
 * The allowlist. Only read-only operations are included. No write, kernel, frequency, thermal,
 * or security operations exist in this version. Adding one needs a review and a device test first.
 */
object OperationRegistry {
    val operations: List<ShizukuOperation> = listOf(
        ShizukuOperation(
            id = "read_identity",
            title = "Shell identity check",
            description = "Runs the id command in the Shizuku shell to confirm the UID reported by the Shizuku service.",
            argv = listOf("id"),
            maxOutputBytes = 512,
            timeoutMs = 5_000L,
            reversibility = Reversibility.NOT_APPLICABLE_READ_ONLY,
            risk = Risk.NONE,
            requirements = "Shizuku running and authorized for PASTA FPS.",
            compatibility = "Any Android version that Shizuku supports.",
            risks = "None. Read-only.",
            expectedResult = "A line such as uid=2000(shell). A UID of 2000 means ADB shell, not root.",
        ),
        ShizukuOperation(
            id = "read_thermal_dump",
            title = "Thermal service report",
            description = "Reads the system thermal service report (dumpsys thermalservice). Shows the thermal state the system reports. It does not change any limit.",
            argv = listOf("dumpsys", "thermalservice"),
            maxOutputBytes = 65_536,
            timeoutMs = 10_000L,
            reversibility = Reversibility.NOT_APPLICABLE_READ_ONLY,
            risk = Risk.NONE,
            requirements = "Shizuku running and authorized for PASTA FPS.",
            compatibility = "Expected on Android 10+. Unverified on the OPPO A6x.",
            risks = "None. Read-only. Output is shown on screen only and is not stored.",
            expectedResult = "Text report from the thermal service. Output is truncated at 64 KB.",
        ),
        ShizukuOperation(
            id = "read_battery_dump",
            title = "Battery service report",
            description = "Reads the system battery service report (dumpsys battery). Shows charge and power state. It does not change any setting.",
            argv = listOf("dumpsys", "battery"),
            maxOutputBytes = 32_768,
            timeoutMs = 10_000L,
            reversibility = Reversibility.NOT_APPLICABLE_READ_ONLY,
            risk = Risk.NONE,
            requirements = "Shizuku running and authorized for PASTA FPS.",
            compatibility = "Expected on Android 8+. Unverified on the OPPO A6x.",
            risks = "None. Read-only. Output is shown on screen only and is not stored.",
            expectedResult = "Text report from the battery service. Output is truncated at 32 KB.",
        ),
    )

    private val byId: Map<String, ShizukuOperation> = operations.associateBy { it.id }

    fun find(id: String): ShizukuOperation? = byId[id]

    /** True only when the exact argument list matches a reviewed operation. */
    fun isAllowedArgv(argv: List<String>): Boolean = operations.any { it.argv == argv }
}
