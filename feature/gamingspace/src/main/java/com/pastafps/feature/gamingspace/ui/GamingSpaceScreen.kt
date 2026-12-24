package com.pastafps.feature.gamingspace.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.item
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pastafps.core.designsystem.theme.PastaColors
import com.pastafps.core.model.AppIconProvider
import com.pastafps.core.model.LibraryGame
import com.pastafps.feature.gamingspace.GamingSpaceViewModel
import com.pastafps.feature.gamingspace.R
import com.pastafps.feature.gamingspace.focus.GameFocusDependencies
import com.pastafps.feature.gamingspace.state.GamingSpaceUiState
import com.pastafps.feature.gamingspace.state.LibraryFilter

/**
 * Gaming Space. Tapping a game's name opens Game Focus. Every control calls a real ViewModel action.
 */
@Composable
fun GamingSpaceScreen(
    viewModel: GamingSpaceViewModel,
    iconProvider: AppIconProvider,
    focusDependencies: GameFocusDependencies,
    onOpenTurbo: (String) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // System back closes Game Focus first, and only then leaves the app.
    BackHandler(enabled = state.focusPackage != null, onBack = viewModel::closeFocus)

    val focusPackage = state.focusPackage
    if (focusPackage != null) {
        GameFocusScreen(
            packageName = focusPackage,
            dependencies = focusDependencies,
            iconProvider = iconProvider,
            onBack = viewModel::closeFocus,
            onOpenTurbo = onOpenTurbo,
        )
        return
    }

    LibraryContent(state = state, viewModel = viewModel, iconProvider = iconProvider)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibraryContent(
    state: GamingSpaceUiState,
    viewModel: GamingSpaceViewModel,
    iconProvider: AppIconProvider,
) {
    val snackbarHost = remember { SnackbarHostState() }
    val shownText = state.message?.let { messageText(it) }
    LaunchedEffect(state.message?.token) {
        shownText?.let { snackbarHost.showSnackbar(it) }
    }

    Scaffold(
        containerColor = PastaColors.Black,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.gs_title)) },
                actions = {
                    IconButton(onClick = viewModel::openCategories) {
                        Icon(Icons.Filled.List, contentDescription = stringResource(R.string.gs_categories))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PastaColors.Black,
                    titleContentColor = PastaColors.TextPrimary,
                    actionIconContentColor = PastaColors.TextPrimary,
                ),
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = viewModel::openAddSheet,
                containerColor = PastaColors.Red,
                contentColor = PastaColors.TextPrimary,
            ) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.gs_fab_add))
            }
        },
        snackbarHost = { SnackbarHost(snackbarHost) },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
        ) {
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::setQuery,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text(stringResource(R.string.gs_search_hint)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setQuery("") }) {
                            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.gs_clear_search))
                        }
                    }
                },
            )
            Spacer(Modifier.height(10.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = state.filter == LibraryFilter.All,
                        onClick = { viewModel.setFilter(LibraryFilter.All) },
                        label = { Text(stringResource(R.string.gs_filter_all)) },
                    )
                }
                item {
                    FilterChip(
                        selected = state.filter == LibraryFilter.Favorites,
                        onClick = { viewModel.setFilter(LibraryFilter.Favorites) },
                        label = { Text(stringResource(R.string.gs_filter_favorites)) },
                    )
                }
                item {
                    FilterChip(
                        selected = state.filter == LibraryFilter.Recent,
                        onClick = { viewModel.setFilter(LibraryFilter.Recent) },
                        label = { Text(stringResource(R.string.gs_filter_recent)) },
                    )
                }
                items(state.categories, key = { it.id }) { category ->
                    FilterChip(
                        selected = state.filter == LibraryFilter.Category(category.id),
                        onClick = { viewModel.setFilter(LibraryFilter.Category(category.id)) },
                        label = { Text(category.name) },
                    )
                }
            }
            Spacer(Modifier.height(12.dp))

            when {
                state.totalCount == 0 -> EmptyMessage(
                    title = stringResource(R.string.gs_empty_library_title),
                    body = stringResource(R.string.gs_empty_library_body),
                )
                state.games.isEmpty() -> EmptyMessage(
                    title = stringResource(R.string.gs_empty_search),
                    body = null,
                )
                else -> LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 96.dp),
                ) {
                    items(state.games, key = { it.packageName }) { game ->
                        GameCard(
                            game = game,
                            iconProvider = iconProvider,
                            onLaunch = { viewModel.launchGame(game) },
                            onToggleFavorite = { viewModel.toggleFavorite(game) },
                            onEditProfile = { viewModel.openProfile(game.packageName) },
                            onOpenFocus = { viewModel.openFocus(game.packageName) },
                        )
                    }
                }
            }
        }
    }

    if (state.addSheetOpen) {
        AddGameSheet(
            query = state.addQuery,
            loading = state.addLoading,
            failed = state.addFailed,
            candidates = state.candidates,
            iconProvider = iconProvider,
            onQueryChange = viewModel::setAddQuery,
            onAdd = { app -> viewModel.addToLibrary(app) },
            onDismiss = viewModel::closeAddSheet,
        )
    }

    state.profileGame?.let { game ->
        GameProfileSheet(
            game = game,
            categories = state.categories,
            iconProvider = iconProvider,
            onSave = { profile -> viewModel.saveProfile(game.packageName, profile) },
            onRequestRemove = { viewModel.requestRemove(game.packageName) },
            onDismiss = viewModel::closeProfile,
        )
    }

    state.pendingRemoval?.let { game ->
        RemoveConfirmDialog(
            game = game,
            onConfirm = viewModel::confirmRemove,
            onCancel = viewModel::cancelRemove,
        )
    }

    if (state.categoriesOpen) {
        CategoriesDialog(
            categories = state.categories,
            onCreate = { name -> viewModel.createCategory(name) },
            onDelete = { id -> viewModel.deleteCategory(id) },
            onDismiss = viewModel::closeCategories,
        )
    }
}

@Composable
private fun EmptyMessage(title: String, body: String?) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 32.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = PastaColors.TextPrimary)
        if (body != null) {
            Spacer(Modifier.height(6.dp))
            Text(body, style = MaterialTheme.typography.bodyMedium, color = PastaColors.TextSecondary)
        }
    }
}

@Composable
private fun RemoveConfirmDialog(
    game: LibraryGame,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.gs_remove_title)) },
        text = { Text(stringResource(R.string.gs_remove_body, game.label)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.gs_confirm)) } },
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(R.string.gs_cancel)) } },
    )
}
