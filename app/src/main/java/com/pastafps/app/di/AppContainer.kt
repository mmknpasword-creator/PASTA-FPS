package com.pastafps.app.di

import android.content.Context
import com.pastafps.core.common.DispatcherProvider
import com.pastafps.core.common.StandardDispatchers
import com.pastafps.core.data.db.LibraryDatabase
import com.pastafps.core.data.library.RoomCategoryRepository
import com.pastafps.core.data.library.RoomGameLibraryRepository
import com.pastafps.core.data.platform.PackageAppIconProvider
import com.pastafps.core.data.platform.PackageGameLauncher
import com.pastafps.core.data.platform.PackageInstalledAppsRepository
import com.pastafps.core.model.AppIconProvider
import com.pastafps.core.model.CategoryRepository
import com.pastafps.core.model.GameLauncher
import com.pastafps.core.model.GameLibraryRepository
import com.pastafps.core.model.InstalledAppsRepository

/**
 * Manual dependency container. Created once by the Application class.
 * Database and PackageManager adapters are constructed lazily and shared by all screens.
 */
class AppContainer(appContext: Context) {
    val dispatchers: DispatcherProvider = StandardDispatchers

    private val database: LibraryDatabase by lazy { LibraryDatabase.create(appContext) }

    val gameLibrary: GameLibraryRepository by lazy {
        RoomGameLibraryRepository(database, dispatchers.io)
    }
    val categories: CategoryRepository by lazy {
        RoomCategoryRepository(database, dispatchers.io)
    }
    val installedApps: InstalledAppsRepository by lazy {
        PackageInstalledAppsRepository(appContext.packageManager, appContext.packageName, dispatchers.io)
    }
    val gameLauncher: GameLauncher by lazy { PackageGameLauncher(appContext) }
    val appIcons: AppIconProvider by lazy {
        PackageAppIconProvider(appContext.packageManager, dispatchers.io)
    }
}
