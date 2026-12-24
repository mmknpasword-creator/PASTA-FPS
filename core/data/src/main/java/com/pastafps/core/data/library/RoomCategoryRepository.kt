package com.pastafps.core.data.library

import android.database.sqlite.SQLiteConstraintException
import com.pastafps.core.common.AppResult
import com.pastafps.core.data.db.CategoryEntity
import com.pastafps.core.data.db.LibraryDatabase
import com.pastafps.core.data.db.dbCall
import com.pastafps.core.model.CategoryRepository
import com.pastafps.core.model.FailureCodes
import com.pastafps.core.model.GameCategory
import com.pastafps.core.model.MAX_CATEGORY_NAME
import com.pastafps.core.model.dbFailure
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

class RoomCategoryRepository(
    private val db: LibraryDatabase,
    private val io: CoroutineDispatcher,
) : CategoryRepository {

    override fun observeCategories(): Flow<List<GameCategory>> =
        db.categoryDao().observeAll()
            .map { list -> list.map { GameCategory(it.id, it.name) } }
            .flowOn(io)

    override suspend fun createCategory(name: String): AppResult<Long> {
        val clean = name.trim()
        if (clean.isEmpty() || clean.length > MAX_CATEGORY_NAME) {
            return dbFailure(FailureCodes.INVALID_INPUT)
        }
        return dbCall(io) {
            if (db.categoryDao().countByName(clean) > 0) {
                return@dbCall dbFailure(FailureCodes.CATEGORY_DUPLICATE)
            }
            try {
                AppResult.Success(db.categoryDao().insert(CategoryEntity(name = clean)))
            } catch (e: SQLiteConstraintException) {
                // Race fallback when two inserts pass the count check at the same time.
                dbFailure(FailureCodes.CATEGORY_DUPLICATE)
            }
        }
    }

    override suspend fun deleteCategory(id: Long): AppResult<Unit> =
        dbCall(io) {
            db.categoryDao().delete(id)
            AppResult.Success(Unit)
        }
}
