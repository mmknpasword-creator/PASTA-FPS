package com.pastafps.core.data.platform

import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.util.LruCache
import androidx.core.graphics.drawable.toBitmap
import com.pastafps.core.model.AppIconProvider
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/**
 * Loads launcher icons as bitmaps with a bounded LRU cache (size in KB, not entries).
 * Bitmaps are never recycled manually; the cache evicts them, so memory stays bounded.
 */
class PackageAppIconProvider(
    private val packageManager: PackageManager,
    private val io: CoroutineDispatcher,
    cacheSizeKb: Int = DEFAULT_CACHE_KB,
) : AppIconProvider {

    private val cache = object : LruCache<String, Bitmap>(cacheSizeKb) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    override suspend fun icon(packageName: String): Bitmap? = withContext(io) {
        cache.get(packageName)?.let { return@withContext it }
        try {
            val drawable = packageManager.getApplicationIcon(packageName)
            val bitmap = drawable.toBitmap(ICON_PX, ICON_PX)
            cache.put(packageName, bitmap)
            bitmap
        } catch (e: PackageManager.NameNotFoundException) {
            null
        }
    }

    private companion object {
        const val ICON_PX = 96
        const val DEFAULT_CACHE_KB = 4 * 1024
    }
}
