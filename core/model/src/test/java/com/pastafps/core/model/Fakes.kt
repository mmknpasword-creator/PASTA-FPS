package com.pastafps.core.model

import com.pastafps.core.common.AppResult
import com.pastafps.core.model.launch.AppAvailability
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Test double: records launch history writes and can be told to fail them. */
class FakeGameLibrary(initial: List<LibraryGame> = emptyList()) : GameLibraryRepository {
    val games = MutableStateFlow(initial)
    val launches = mutableListOf<Pair<String, Long>>()
    var recordLaunchResult: AppResult<Unit> = AppResult.Success(Unit)

    override fun observeLibrary(): Flow<List<LibraryGame>> = games
    override fun observeGame(packageName: String): Flow<LibraryGame?> =
        games.map { list -> list.firstOrNull { it.packageName == packageName } }

    override suspend fun addGame(packageName: String, label: String): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun removeGame(packageName: String): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun setFavorite(packageName: String, favorite: Boolean): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun updateProfile(packageName: String, profile: GameProfile): AppResult<Unit> = AppResult.Success(Unit)

    override suspend fun recordLaunch(packageName: String, atEpochMillis: Long): AppResult<Unit> {
        launches += packageName to atEpochMillis
        return recordLaunchResult
    }
}

/** Test double for the platform launcher: counts calls and returns a configured result. */
class FakeGameLauncher(var result: AppResult<Unit> = AppResult.Success(Unit)) : GameLauncher {
    var calls = 0
        private set
    val launchedPackages = mutableListOf<String>()

    override fun launch(packageName: String): AppResult<Unit> {
        calls++
        launchedPackages += packageName
        return result
    }
}

class FakeAvailabilityChecker(var status: AppAvailability = AppAvailability.AVAILABLE) : AppAvailabilityChecker {
    override suspend fun check(packageName: String): AppAvailability = status
}

fun sampleGame(
    packageName: String = "com.example.game",
    label: String = "Example Game",
    profile: GameProfile = GameProfile(),
    categoryName: String? = null,
) = LibraryGame(
    packageName = packageName,
    label = label,
    addedAt = 0L,
    isFavorite = false,
    profile = profile,
    categoryName = categoryName,
    lastLaunchedAt = null,
    launchCount = 0,
)

/** Test double for a captured frame. Tracks release so resource cleanup can be asserted. */
class FakeImage(override val width: Int = 1080, override val height: Int = 2400) : com.pastafps.core.model.translator.CapturedImage {
    var released = false
        private set
    override fun release() {
        released = true
    }
}
