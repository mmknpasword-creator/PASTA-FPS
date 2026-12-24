package com.pastafps.feature.gamingspace.state

import com.pastafps.core.model.GameCategory
import com.pastafps.core.model.InstalledApp
import com.pastafps.core.model.LibraryGame
import com.pastafps.core.model.launch.AppAvailability

sealed interface LibraryFilter {
    data object All : LibraryFilter
    data object Favorites : LibraryFilter
    data object Recent : LibraryFilter
    data class Category(val id: Long) : LibraryFilter
}

/** Result of loading the installed-app list for the "add game" sheet. */
sealed interface InstalledLoad {
    data object NotLoaded : InstalledLoad
    data object Loading : InstalledLoad
    data class Loaded(val apps: List<InstalledApp>) : InstalledLoad
    data object Failed : InstalledLoad
}

enum class MessageKind {
    ADDED, REMOVED, SAVED,
    LAUNCHED, HISTORY_NOT_SAVED, LAUNCH_UNAVAILABLE, LAUNCH_NOT_VISIBLE, LAUNCH_FAILED,
    CATEGORY_DUPLICATE, CATEGORY_INVALID, ERROR,
}

/**
 * [token] changes for every message so repeated identical messages still show.
 * [availability] is set only for [MessageKind.LAUNCH_UNAVAILABLE] and says why.
 */
data class UiMessage(
    val kind: MessageKind,
    val token: Long,
    val availability: AppAvailability? = null,
)

data class GamingSpaceUiState(
    val games: List<LibraryGame> = emptyList(),
    val totalCount: Int = 0,
    val categories: List<GameCategory> = emptyList(),
    val query: String = "",
    val filter: LibraryFilter = LibraryFilter.All,
    val addSheetOpen: Boolean = false,
    val addQuery: String = "",
    val addLoading: Boolean = false,
    val addFailed: Boolean = false,
    val candidates: List<InstalledApp> = emptyList(),
    val profileGame: LibraryGame? = null,
    val pendingRemoval: LibraryGame? = null,
    val categoriesOpen: Boolean = false,
    val focusPackage: String? = null,
    val message: UiMessage? = null,
)

/** Controls owned by the ViewModel; combined with repository data into [GamingSpaceUiState]. */
data class UiControls(
    val query: String = "",
    val filter: LibraryFilter = LibraryFilter.All,
    val addSheetOpen: Boolean = false,
    val addQuery: String = "",
    val installed: InstalledLoad = InstalledLoad.NotLoaded,
    val profilePackage: String? = null,
    val pendingRemovePackage: String? = null,
    val categoriesOpen: Boolean = false,
    val focusPackage: String? = null,
    val message: UiMessage? = null,
)

/** Case-insensitive match on label or package name. An empty query matches everything. */
fun matchesSearch(label: String, packageName: String, query: String): Boolean {
    val q = query.trim()
    return q.isEmpty() ||
        label.contains(q, ignoreCase = true) ||
        packageName.contains(q, ignoreCase = true)
}

/** Applies the chip filter and search text. Recent sorts by last launch, newest first. */
fun List<LibraryGame>.applyFilter(query: String, filter: LibraryFilter): List<LibraryGame> {
    val inFilter = filter { game ->
        when (filter) {
            LibraryFilter.All -> true
            LibraryFilter.Favorites -> game.isFavorite
            LibraryFilter.Recent -> game.lastLaunchedAt != null
            is LibraryFilter.Category -> game.profile.categoryId == filter.id
        }
    }
    val matched = inFilter.filter { matchesSearch(it.label, it.packageName, query) }
    return if (filter == LibraryFilter.Recent) {
        matched.sortedByDescending { it.lastLaunchedAt ?: 0L }
    } else {
        matched
    }
}
