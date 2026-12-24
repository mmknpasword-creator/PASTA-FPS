package com.pastafps.core.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "categories",
    indices = [Index(value = ["name"], unique = true)],
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
)

@Entity(
    tableName = "library_games",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("categoryId")],
)
data class LibraryGameEntity(
    @PrimaryKey val packageName: String,
    val label: String,
    val addedAt: Long,
    val isFavorite: Boolean = false,
    val categoryId: Long? = null,
    val performanceMode: String = "BALANCED",
    val notes: String = "",
    val lastLaunchedAt: Long? = null,
    val launchCount: Int = 0,
)

/** One row per launch. Kept so the user can review usage history. */
@Entity(
    tableName = "launch_events",
    indices = [Index("packageName")],
)
data class LaunchEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val launchedAt: Long,
)

/** Join result for the library list. Column names must match the query in [LibraryDao]. */
data class LibraryGameRow(
    val packageName: String,
    val label: String,
    val addedAt: Long,
    val isFavorite: Boolean,
    val categoryId: Long?,
    val performanceMode: String,
    val notes: String,
    val lastLaunchedAt: Long?,
    val launchCount: Int,
    val categoryName: String?,
)
