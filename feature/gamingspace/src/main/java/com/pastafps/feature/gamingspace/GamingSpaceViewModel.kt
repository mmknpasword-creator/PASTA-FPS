package com.pastafps.feature.gamingspace

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pastafps.core.common.AppResult
import com.pastafps.core.model.CategoryRepository
import com.pastafps.core.model.FailureCodes
import com.pastafps.core.model.GameCategory
import com.pastafps.core.model.GameLibraryRepository
import com.pastafps.core.model.GameProfile
import com.pastafps.core.model.InstalledApp
import com.pastafps.core.model.InstalledAppsRepository
import com.pastafps.core.model.LibraryGame
import com.pastafps.core.model.MAX_CATEGORY_NAME
import com.pastafps.core.model.code
import com.pastafps.core.model.launch.LaunchGameUseCase
import com.pastafps.feature.gamingspace.state.GamingSpaceUiState
import com.pastafps.feature.gamingspace.state.InstalledLoad
import com.pastafps.feature.gamingspace.state.LibraryFilter
import com.pastafps.feature.gamingspace.state.MessageKind
import com.pastafps.feature.gamingspace.state.UiControls
import com.pastafps.feature.gamingspace.state.UiMessage
import com.pastafps.feature.gamingspace.state.applyFilter
import com.pastafps.feature.gamingspace.state.launchMessage
import com.pastafps.feature.gamingspace.state.matchesSearch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Owns Gaming Space state. No Android Context and no database references:
 * everything goes through the repository and use-case interfaces passed in.
 */
class GamingSpaceViewModel(
    private val library: GameLibraryRepository,
    private val categories: CategoryRepository,
    private val installedApps: InstalledAppsRepository,
    private val launchUseCase: LaunchGameUseCase,
) : ViewModel() {

    private val controls = MutableStateFlow(UiControls())

    val uiState: StateFlow<GamingSpaceUiState> = combine(
        library.observeLibrary(),
        categories.observeCategories(),
        controls,
    ) { games, cats, c -> buildState(games, cats, c) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GamingSpaceUiState())

    // ---- search and filter -------------------------------------------------

    fun setQuery(text: String) = controls.update { it.copy(query = text) }

    fun setFilter(filter: LibraryFilter) = controls.update { it.copy(filter = filter) }

    // ---- game focus (selection) -------------------------------------------

    fun openFocus(packageName: String) = controls.update { it.copy(focusPackage = packageName) }

    fun closeFocus() = controls.update { it.copy(focusPackage = null) }

    // ---- add-from-installed sheet -----------------------------------------

    fun openAddSheet() {
        controls.update { it.copy(addSheetOpen = true, addQuery = "") }
        loadInstalledApps()
    }

    fun closeAddSheet() = controls.update { it.copy(addSheetOpen = false) }

    fun setAddQuery(text: String) = controls.update { it.copy(addQuery = text) }

    private fun loadInstalledApps() {
        controls.update { it.copy(installed = InstalledLoad.Loading) }
        viewModelScope.launch {
            val result = installedApps.loadLaunchableApps()
            controls.update {
                it.copy(
                    installed = when (result) {
                        is AppResult.Success -> InstalledLoad.Loaded(result.value)
                        is AppResult.Failure -> InstalledLoad.Failed
                    },
                )
            }
        }
    }

    fun addToLibrary(app: InstalledApp) = viewModelScope.launch {
        when (library.addGame(app.packageName, app.label)) {
            is AppResult.Success -> post(MessageKind.ADDED)
            is AppResult.Failure -> post(MessageKind.ERROR)
        }
    }

    // ---- per-game profile --------------------------------------------------

    fun openProfile(packageName: String) = controls.update { it.copy(profilePackage = packageName) }

    fun closeProfile() = controls.update { it.copy(profilePackage = null) }

    fun saveProfile(packageName: String, profile: GameProfile) = viewModelScope.launch {
        val result = library.updateProfile(packageName, profile)
        controls.update { it.copy(profilePackage = null) }
        post(if (result is AppResult.Success) MessageKind.SAVED else MessageKind.ERROR)
    }

    fun toggleFavorite(game: LibraryGame) = viewModelScope.launch {
        if (library.setFavorite(game.packageName, !game.isFavorite) is AppResult.Failure) {
            post(MessageKind.ERROR)
        }
    }

    // ---- removal (confirmed; never uninstalls) -----------------------------

    fun requestRemove(packageName: String) = controls.update { it.copy(pendingRemovePackage = packageName) }

    fun cancelRemove() = controls.update { it.copy(pendingRemovePackage = null) }

    fun confirmRemove() {
        val packageName = controls.value.pendingRemovePackage ?: return
        viewModelScope.launch {
            val result = library.removeGame(packageName)
            controls.update { it.copy(pendingRemovePackage = null, profilePackage = null, focusPackage = null) }
            post(if (result is AppResult.Success) MessageKind.REMOVED else MessageKind.ERROR)
        }
    }

    // ---- launch (shared use case with Game Focus) -------------------------

    fun launchGame(game: LibraryGame) = viewModelScope.launch {
        val outcome = launchUseCase.launch(game)
        controls.update { it.copy(message = launchMessage(outcome, System.nanoTime())) }
    }

    // ---- categories ---------------------------------------------------------

    fun openCategories() = controls.update { it.copy(categoriesOpen = true) }

    fun closeCategories() = controls.update { it.copy(categoriesOpen = false) }

    fun createCategory(name: String) = viewModelScope.launch {
        val clean = name.trim()
        if (clean.isEmpty() || clean.length > MAX_CATEGORY_NAME) {
            post(MessageKind.CATEGORY_INVALID)
            return@launch
        }
        when (val result = categories.createCategory(clean)) {
            is AppResult.Success -> Unit
            is AppResult.Failure -> post(
                if (result.code() == FailureCodes.CATEGORY_DUPLICATE) MessageKind.CATEGORY_DUPLICATE
                else MessageKind.ERROR,
            )
        }
    }

    fun deleteCategory(id: Long) = viewModelScope.launch {
        if (categories.deleteCategory(id) is AppResult.Failure) post(MessageKind.ERROR)
    }

    // ---- helpers ------------------------------------------------------------

    private fun post(kind: MessageKind) =
        controls.update { it.copy(message = UiMessage(kind, System.nanoTime())) }

    private fun buildState(
        games: List<LibraryGame>,
        cats: List<GameCategory>,
        c: UiControls,
    ): GamingSpaceUiState {
        val inLibrary = games.mapTo(HashSet()) { it.packageName }
        val loadedApps: List<InstalledApp> = (c.installed as? InstalledLoad.Loaded)?.apps.orEmpty()
        val candidates = loadedApps
            .filter { it.packageName !in inLibrary && matchesSearch(it.label, it.packageName, c.addQuery) }
            .sortedWith(compareByDescending<InstalledApp> { it.suggestedGame }.thenBy { it.label.lowercase() })

        return GamingSpaceUiState(
            games = games.applyFilter(c.query, c.filter),
            totalCount = games.size,
            categories = cats,
            query = c.query,
            filter = c.filter,
            addSheetOpen = c.addSheetOpen,
            addQuery = c.addQuery,
            addLoading = c.installed == InstalledLoad.Loading || c.installed == InstalledLoad.NotLoaded,
            addFailed = c.installed == InstalledLoad.Failed,
            candidates = candidates,
            profileGame = c.profilePackage?.let { pkg -> games.firstOrNull { it.packageName == pkg } },
            pendingRemoval = c.pendingRemovePackage?.let { pkg -> games.firstOrNull { it.packageName == pkg } },
            categoriesOpen = c.categoriesOpen,
            focusPackage = c.focusPackage,
            message = c.message,
        )
    }

    companion object {
        /** Creates the ViewModel with its dependencies. The app module supplies them. */
        fun factory(
            library: GameLibraryRepository,
            categories: CategoryRepository,
            installedApps: InstalledAppsRepository,
            launchUseCase: LaunchGameUseCase,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                GamingSpaceViewModel(library, categories, installedApps, launchUseCase) as T
        }
    }
}
