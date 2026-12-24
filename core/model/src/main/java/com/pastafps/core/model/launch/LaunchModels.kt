package com.pastafps.core.model.launch

/**
 * Whether PASTA FPS can start a package right now. Derived from PackageManager facts
 * by the data layer and resolved here by [resolveAvailability] so the rule is testable.
 */
enum class AppAvailability { AVAILABLE, NOT_INSTALLED, DISABLED, NOT_LAUNCHABLE }

/**
 * Pure decision rule. NOT_INSTALLED also covers packages Android hides from PASTA FPS,
 * because the lookup cannot tell those cases apart (see docs/GAME_FOCUS.md).
 */
fun resolveAvailability(
    installed: Boolean,
    appEnabled: Boolean,
    disabledBySetting: Boolean,
    hasLauncherIntent: Boolean,
): AppAvailability = when {
    !installed -> AppAvailability.NOT_INSTALLED
    !appEnabled || disabledBySetting -> AppAvailability.DISABLED
    !hasLauncherIntent -> AppAvailability.NOT_LAUNCHABLE
    else -> AppAvailability.AVAILABLE
}

/** A game that PASTA FPS successfully asked Android to start. */
data class GameSession(
    val packageName: String,
    val label: String,
    val startedAtMillis: Long,
)

/** The only outcomes of a launch attempt. Each one maps to a clear user message. */
sealed interface LaunchOutcome {
    data class Started(val session: GameSession, val historyRecorded: Boolean) : LaunchOutcome
    data class Unavailable(val status: AppAvailability) : LaunchOutcome
    data class Failed(val code: String) : LaunchOutcome
}
