package com.pastafps.feature.gamingspace

import com.pastafps.core.common.AppResult
import com.pastafps.core.model.AppAvailabilityChecker
import com.pastafps.core.model.CategoryRepository
import com.pastafps.core.model.GameCategory
import com.pastafps.core.model.GameLauncher
import com.pastafps.core.model.GameLibraryRepository
import com.pastafps.core.model.GameProfile
import com.pastafps.core.model.LibraryGame
import com.pastafps.core.model.launch.AppAvailability
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

class FakeGameLibrary(initial: List<LibraryGame> = emptyList()) : GameLibraryRepository {
    val games = MutableStateFlow(initial)
    val launches = mutableListOf<Pair<String, Long>>()
    val profileUpdates = mutableListOf<Pair<String, GameProfile>>()

    override fun observeLibrary(): Flow<List<LibraryGame>> = games
    override fun observeGame(packageName: String): Flow<LibraryGame?> =
        games.map { list -> list.firstOrNull { it.packageName == packageName } }

    override suspend fun addGame(packageName: String, label: String): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun removeGame(packageName: String): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun setFavorite(packageName: String, favorite: Boolean): AppResult<Unit> = AppResult.Success(Unit)

    override suspend fun updateProfile(packageName: String, profile: GameProfile): AppResult<Unit> {
        profileUpdates += packageName to profile
        return AppResult.Success(Unit)
    }

    override suspend fun recordLaunch(packageName: String, atEpochMillis: Long): AppResult<Unit> {
        launches += packageName to atEpochMillis
        return AppResult.Success(Unit)
    }
}

class FakeCategories : CategoryRepository {
    override fun observeCategories(): Flow<List<GameCategory>> = flowOf(emptyList())
    override suspend fun createCategory(name: String): AppResult<Long> = AppResult.Success(1L)
    override suspend fun deleteCategory(id: Long): AppResult<Unit> = AppResult.Success(Unit)
}

class FakeAvailability(var status: AppAvailability) : AppAvailabilityChecker {
    override suspend fun check(packageName: String): AppAvailability = status
}

class FakeLauncher(var result: AppResult<Unit> = AppResult.Success(Unit)) : GameLauncher {
    var calls = 0
    override fun launch(packageName: String): AppResult<Unit> {
        calls++
        return result
    }
}

fun focusGame(profile: GameProfile = GameProfile()) = LibraryGame(
    packageName = "com.example.game",
    label = "Example",
    addedAt = 0L,
    isFavorite = false,
    profile = profile,
    categoryName = null,
    lastLaunchedAt = null,
    launchCount = 0,
)
