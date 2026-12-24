package com.pastafps.core.data.library

import com.pastafps.core.common.AppResult
import com.pastafps.core.data.db.LibraryDatabase
import com.pastafps.core.data.db.LibraryGameEntity
import com.pastafps.core.data.db.LibraryGameRow
import com.pastafps.core.data.db.LaunchEventEntity
import com.pastafps.core.data.db.dbCall
import com.pastafps.core.model.GameLibraryRepository
import com.pastafps.core.model.GameProfile
import com.pastafps.core.model.LibraryGame
import com.pastafps.core.model.MAX_PROFILE_NOTES
import com.pastafps.core.model.PerformanceMode
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import androidx.room.withTransaction

class RoomGameLibraryRepository(
    private val db: LibraryDatabase,
    private val io: CoroutineDispatcher,
    private val clock: () -> Long = System::currentTimeMillis,
) : GameLibraryRepository {

    override fun observeLibrary(): Flow<List<LibraryGame>> =
        db.libraryDao().observeRows()
            .map { rows -> rows.map { it.toModel() } }
            .flowOn(io)

    override fun observeGame(packageName: String): Flow<LibraryGame?> =
        db.libraryDao().observeRow(packageName)
            .map { row -> row?.toModel() }
            .flowOn(io)

    override suspend fun addGame(packageName: String, label: String): AppResult<Unit> =
        dbCall(io) {
            require(packageName.isNotBlank()) { "packageName must not be blank" }
            db.libraryDao().insertGame(
                LibraryGameEntity(
                    packageName = packageName,
                    label = label.ifBlank { packageName },
                    addedAt = clock(),
                ),
            )
            AppResult.Success(Unit)
        }

    override suspend fun removeGame(packageName: String): AppResult<Unit> =
        dbCall(io) {
            db.withTransaction {
                db.libraryDao().deleteLaunchesFor(packageName)
                db.libraryDao().deleteGame(packageName)
            }
            AppResult.Success(Unit)
        }

    override suspend fun setFavorite(packageName: String, favorite: Boolean): AppResult<Unit> =
        dbCall(io) {
            db.libraryDao().setFavorite(packageName, favorite)
            AppResult.Success(Unit)
        }

    override suspend fun updateProfile(packageName: String, profile: GameProfile): AppResult<Unit> =
        dbCall(io) {
            require(profile.notes.length <= MAX_PROFILE_NOTES) { "notes too long" }
            db.libraryDao().updateProfile(
                packageName = packageName,
                categoryId = profile.categoryId,
                mode = profile.performanceMode.name,
                notes = profile.notes,
            )
            AppResult.Success(Unit)
        }

    override suspend fun recordLaunch(packageName: String, atEpochMillis: Long): AppResult<Unit> =
        dbCall(io) {
            db.withTransaction {
                db.libraryDao().touchLaunch(packageName, atEpochMillis)
                db.libraryDao().insertLaunch(LaunchEventEntity(packageName = packageName, launchedAt = atEpochMillis))
            }
            AppResult.Success(Unit)
        }
}

internal fun LibraryGameRow.toModel(): LibraryGame = LibraryGame(
    packageName = packageName,
    label = label,
    addedAt = addedAt,
    isFavorite = isFavorite,
    profile = GameProfile(
        categoryId = categoryId,
        performanceMode = parsePerformanceMode(performanceMode),
        notes = notes,
    ),
    categoryName = categoryName,
    lastLaunchedAt = lastLaunchedAt,
    launchCount = launchCount,
)

internal fun parsePerformanceMode(stored: String): PerformanceMode =
    PerformanceMode.entries.firstOrNull { it.name == stored } ?: PerformanceMode.BALANCED
