package com.pastafps.core.model.focus

import com.pastafps.core.model.GameProfile
import com.pastafps.core.model.PerformanceMode

/**
 * Explains each saved setting and whether it is in effect.
 *
 * Scope:
 *  - PASTA_FPS_ONLY: used inside the app (category, notes). Applied when saved.
 *  - DEVICE: would change the phone. In this version NO device setting is applied,
 *    because no verified supported API exists for PASTA FPS to use.
 */
enum class SettingKey { CATEGORY, PERFORMANCE_MODE, NOTES }

enum class SettingScope { PASTA_FPS_ONLY, DEVICE }

/** Why a device-scope setting is not applied. Each value must map to a real, stated limitation. */
enum class BlockReason {
    /** Needs Game Turbo's runtime control, which is not built yet. */
    NEEDS_GAME_TURBO_RUNTIME,

    /** Needs a supported system control (public API, or an authorized Shizuku operation later). */
    NEEDS_SUPPORTED_SYSTEM_CONTROL,
}

sealed interface SettingValue {
    data class Category(val name: String?) : SettingValue
    data class Mode(val mode: PerformanceMode) : SettingValue
    data class Notes(val text: String) : SettingValue
}

data class SettingReport(
    val key: SettingKey,
    val scope: SettingScope,
    val applied: Boolean,
    val value: SettingValue,
    val blockers: List<BlockReason>,
)

data class FocusReport(val settings: List<SettingReport>) {
    /** Number of settings that actually changed the device. Always 0 in this version. */
    val deviceSettingsApplied: Int
        get() = settings.count { it.scope == SettingScope.DEVICE && it.applied }
}

fun buildFocusReport(profile: GameProfile, categoryName: String?): FocusReport = FocusReport(
    listOf(
        SettingReport(
            key = SettingKey.CATEGORY,
            scope = SettingScope.PASTA_FPS_ONLY,
            applied = true,
            value = SettingValue.Category(categoryName),
            blockers = emptyList(),
        ),
        SettingReport(
            key = SettingKey.PERFORMANCE_MODE,
            scope = SettingScope.DEVICE,
            // Every mode is stored only. Selecting one does not touch CPU, GPU, thermal, or refresh-rate behavior.
            applied = false,
            value = SettingValue.Mode(profile.performanceMode),
            blockers = listOf(
                BlockReason.NEEDS_GAME_TURBO_RUNTIME,
                BlockReason.NEEDS_SUPPORTED_SYSTEM_CONTROL,
            ),
        ),
        SettingReport(
            key = SettingKey.NOTES,
            scope = SettingScope.PASTA_FPS_ONLY,
            applied = true,
            value = SettingValue.Notes(profile.notes),
            blockers = emptyList(),
        ),
    ),
)
