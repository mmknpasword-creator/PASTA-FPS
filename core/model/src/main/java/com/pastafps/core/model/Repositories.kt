package com.pastafps.core.model

import com.pastafps.core.common.AppResult
import kotlinx.coroutines.flow.Flow

/**
 * Repository contracts. Feature modules depend only on these interfaces.
 * The Room implementation lives in :core:data and can be replaced without touching features.
 */
interface GameLibraryRepository {
    fun observeLibrary(): Flow<List<LibraryGame>>

    /** Emits the game with its profile, or null when it is not in the library (including after removal). */
    fun observeGame(packageName: String): Flow<LibraryGame?>

    /** Idempotent: adding a game that is already in the library succeeds without change. */
    suspend fun addGame(packageName: String, label: String): AppResult<Unit>

    /** Removes the library entry, its profile and its launch history. Never uninstalls the app. */
    suspend fun removeGame(packageName: String): AppResult<Unit>

    suspend fun setFavorite(packageName: String, favorite: Boolean): AppResult<Unit>

    suspend fun updateProfile(packageName: String, profile: GameProfile): AppResult<Unit>

    suspend fun recordLaunch(packageName: String, atEpochMillis: Long): AppResult<Unit>
}

interface CategoryRepository {
    fun observeCategories(): Flow<List<GameCategory>>

    /** Fails with [FailureCodes.CATEGORY_DUPLICATE] when the name already exists (case-insensitive). */
    suspend fun createCategory(name: String): AppResult<Long>

    /** Games assigned to the category keep their profile and become uncategorized. */
    suspend fun deleteCategory(id: Long): AppResult<Unit>
}

interface InstalledAppsRepository {
    /** Lists apps visible through the launcher intent filter. Excludes PASTA FPS itself. */
    suspend fun loadLaunchableApps(): AppResult<List<InstalledApp>>
}
