package com.pastafps.core.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [CategoryEntity::class, LibraryGameEntity::class, LaunchEventEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class LibraryDatabase : RoomDatabase() {
    abstract fun libraryDao(): LibraryDao
    abstract fun categoryDao(): CategoryDao

    companion object {
        const val FILE_NAME = "pasta_fps_library.db"

        fun create(context: Context): LibraryDatabase =
            Room.databaseBuilder(context.applicationContext, LibraryDatabase::class.java, FILE_NAME)
                .build()
    }
}
