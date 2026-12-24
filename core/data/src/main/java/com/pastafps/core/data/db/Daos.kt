package com.pastafps.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LibraryDao {
    @Query(
        """
        SELECT lg.packageName, lg.label, lg.addedAt, lg.isFavorite, lg.categoryId,
               lg.performanceMode, lg.notes, lg.lastLaunchedAt, lg.launchCount,
               c.name AS categoryName
        FROM library_games lg
        LEFT JOIN categories c ON c.id = lg.categoryId
        ORDER BY lg.label COLLATE NOCASE
        """
    )
    fun observeRows(): Flow<List<LibraryGameRow>>

    @Query(
        """
        SELECT lg.packageName, lg.label, lg.addedAt, lg.isFavorite, lg.categoryId,
               lg.performanceMode, lg.notes, lg.lastLaunchedAt, lg.launchCount,
               c.name AS categoryName
        FROM library_games lg
        LEFT JOIN categories c ON c.id = lg.categoryId
        WHERE lg.packageName = :packageName
        """
    )
    fun observeRow(packageName: String): Flow<LibraryGameRow?>

    /** Returns -1 when the package is already present (IGNORE), which makes adds idempotent. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertGame(entity: LibraryGameEntity): Long

    @Query("DELETE FROM library_games WHERE packageName = :packageName")
    suspend fun deleteGame(packageName: String): Int

    @Query("DELETE FROM launch_events WHERE packageName = :packageName")
    suspend fun deleteLaunchesFor(packageName: String): Int

    @Query("UPDATE library_games SET isFavorite = :favorite WHERE packageName = :packageName")
    suspend fun setFavorite(packageName: String, favorite: Boolean): Int

    @Query(
        """
        UPDATE library_games
        SET categoryId = :categoryId, performanceMode = :mode, notes = :notes
        WHERE packageName = :packageName
        """
    )
    suspend fun updateProfile(packageName: String, categoryId: Long?, mode: String, notes: String): Int

    @Query(
        """
        UPDATE library_games
        SET lastLaunchedAt = :launchedAt, launchCount = launchCount + 1
        WHERE packageName = :packageName
        """
    )
    suspend fun touchLaunch(packageName: String, launchedAt: Long): Int

    @Insert
    suspend fun insertLaunch(event: LaunchEventEntity): Long
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT COUNT(*) FROM categories WHERE name = :name COLLATE NOCASE")
    suspend fun countByName(name: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: CategoryEntity): Long

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun delete(id: Long): Int
}
