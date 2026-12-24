package com.pastafps.core.model

const val MAX_PROFILE_NOTES = 500
const val MAX_CATEGORY_NAME = 40

/**
 * Performance modes the user can select per game. These values are STORED only in Phase 2.
 * They are applied by Game Turbo in a later phase; Phase 2 must not claim otherwise.
 */
enum class PerformanceMode { BALANCED, PERFORMANCE, BATTERY_SAVER, THERMAL_PROTECTION, CUSTOM }

data class GameProfile(
    val categoryId: Long? = null,
    val performanceMode: PerformanceMode = PerformanceMode.BALANCED,
    val notes: String = "",
)

/** A game in the PASTA FPS library. Removing it never uninstalls the app. */
data class LibraryGame(
    val packageName: String,
    val label: String,
    val addedAt: Long,
    val isFavorite: Boolean,
    val profile: GameProfile,
    val categoryName: String?,
    val lastLaunchedAt: Long?,
    val launchCount: Int,
)

data class GameCategory(val id: Long, val name: String)

/**
 * An app visible to PASTA FPS through package-visibility rules (a launcher entry).
 * [suggestedGame] is true when Android reports the app as a game (category or game flag).
 */
data class InstalledApp(
    val packageName: String,
    val label: String,
    val suggestedGame: Boolean,
)
