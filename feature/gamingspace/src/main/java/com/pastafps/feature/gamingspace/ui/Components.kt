package com.pastafps.feature.gamingspace.ui

import android.text.format.DateUtils
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pastafps.core.designsystem.theme.PastaColors
import com.pastafps.core.model.AppIconProvider
import com.pastafps.core.model.GameCategory
import com.pastafps.core.model.GameProfile
import com.pastafps.core.model.InstalledApp
import com.pastafps.core.model.LibraryGame
import com.pastafps.core.model.MAX_PROFILE_NOTES
import com.pastafps.core.model.PerformanceMode
import com.pastafps.feature.gamingspace.R

@Composable
fun AppIcon(packageName: String, provider: AppIconProvider, modifier: Modifier = Modifier) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = packageName) {
        value = provider.icon(packageName)?.asImageBitmap()
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(PastaColors.CharcoalRaised),
        contentAlignment = Alignment.Center,
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(bitmap = loaded, contentDescription = null, modifier = Modifier.fillMaxWidth())
        } else {
            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = PastaColors.TextSecondary)
        }
    }
}

@Composable
fun GameCard(
    game: LibraryGame,
    iconProvider: AppIconProvider,
    onLaunch: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenFocus: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = PastaColors.Charcoal),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(game.packageName, iconProvider, Modifier.size(52.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f).clickable(onClick = onOpenFocus)) {
                Text(
                    text = game.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = PastaColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = game.categoryName ?: stringResource(R.string.gs_no_category),
                    style = MaterialTheme.typography.bodySmall,
                    color = PastaColors.Orange,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = lastPlayedText(game),
                    style = MaterialTheme.typography.bodySmall,
                    color = PastaColors.TextSecondary,
                )
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    Icons.Filled.Star,
                    contentDescription = stringResource(
                        if (game.isFavorite) R.string.gs_favorite_remove else R.string.gs_favorite_add,
                    ),
                    tint = if (game.isFavorite) PastaColors.Orange else PastaColors.TextSecondary,
                )
            }
            IconButton(onClick = onEditProfile) {
                Icon(
                    Icons.Filled.Edit,
                    contentDescription = stringResource(R.string.gs_edit_profile),
                    tint = PastaColors.TextSecondary,
                )
            }
            IconButton(onClick = onLaunch) {
                Icon(
                    Icons.Filled.PlayArrow,
                    contentDescription = stringResource(R.string.gs_launch),
                    tint = PastaColors.Red,
                )
            }
        }
    }
}

@Composable
private fun lastPlayedText(game: LibraryGame): String {
    val last = game.lastLaunchedAt ?: return stringResource(R.string.gs_never_played)
    val relative = DateUtils.getRelativeTimeSpanString(
        last,
        System.currentTimeMillis(),
        DateUtils.MINUTE_IN_MILLIS,
    ).toString()
    return stringResource(R.string.gs_last_played, relative)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddGameSheet(
    query: String,
    loading: Boolean,
    failed: Boolean,
    candidates: List<InstalledApp>,
    iconProvider: AppIconProvider,
    onQueryChange: (String) -> Unit,
    onAdd: (InstalledApp) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = PastaColors.Charcoal) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(stringResource(R.string.gs_add_title), style = MaterialTheme.typography.titleLarge, color = PastaColors.TextPrimary)
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.gs_add_limit), style = MaterialTheme.typography.bodySmall, color = PastaColors.TextSecondary)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text(stringResource(R.string.gs_add_hint)) },
            )
            Spacer(Modifier.height(10.dp))
            when {
                loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(color = PastaColors.Red, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(R.string.gs_loading_apps), color = PastaColors.TextSecondary)
                }
                failed -> Text(stringResource(R.string.gs_msg_error), color = PastaColors.Error)
                candidates.isEmpty() -> Text(stringResource(R.string.gs_no_apps), color = PastaColors.TextSecondary)
                else -> LazyColumn(
                    modifier = Modifier.heightIn(max = 420.dp),
                    verticalArrangement = spacedBy(8.dp),
                ) {
                    items(candidates, key = { it.packageName }) { app ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppIcon(app.packageName, iconProvider, Modifier.size(40.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.label, color = PastaColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (app.suggestedGame) {
                                    Text(stringResource(R.string.gs_suggested), style = MaterialTheme.typography.labelSmall, color = PastaColors.Orange)
                                }
                            }
                            Button(
                                onClick = { onAdd(app) },
                                colors = ButtonDefaults.buttonColors(containerColor = PastaColors.Red),
                            ) { Text(stringResource(R.string.gs_add_button)) }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameProfileSheet(
    game: LibraryGame,
    categories: List<GameCategory>,
    iconProvider: AppIconProvider,
    onSave: (GameProfile) -> Unit,
    onRequestRemove: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    var categoryId by remember(game.packageName) { mutableStateOf(game.profile.categoryId) }
    var mode by remember(game.packageName) { mutableStateOf(game.profile.performanceMode) }
    var notes by remember(game.packageName) { mutableStateOf(game.profile.notes) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = PastaColors.Charcoal) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(game.packageName, iconProvider, Modifier.size(48.dp))
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(game.label, style = MaterialTheme.typography.titleLarge, color = PastaColors.TextPrimary)
                    Text(game.packageName, style = MaterialTheme.typography.bodySmall, color = PastaColors.TextSecondary)
                }
            }
            Spacer(Modifier.height(16.dp))

            Text(stringResource(R.string.gs_profile_category), style = MaterialTheme.typography.labelLarge, color = PastaColors.TextPrimary)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = categoryId == null,
                    onClick = { categoryId = null },
                    label = { Text(stringResource(R.string.gs_no_category)) },
                )
                categories.forEach { category ->
                    FilterChip(
                        selected = categoryId == category.id,
                        onClick = { categoryId = category.id },
                        label = { Text(category.name) },
                    )
                }
            }
            Spacer(Modifier.height(16.dp))

            Text(stringResource(R.string.gs_profile_mode), style = MaterialTheme.typography.labelLarge, color = PastaColors.TextPrimary)
            PerformanceMode.entries.forEach { option ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(selected = mode == option, role = Role.RadioButton, onClick = { mode = option })
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = mode == option, onClick = null)
                    Spacer(Modifier.width(8.dp))
                    Text(modeLabel(option), color = PastaColors.TextPrimary)
                }
            }
            Text(
                stringResource(R.string.gs_profile_mode_note),
                style = MaterialTheme.typography.bodySmall,
                color = PastaColors.TextSecondary,
            )
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(MAX_PROFILE_NOTES) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.gs_profile_notes)) },
                minLines = 2,
                maxLines = 4,
            )
            Spacer(Modifier.height(16.dp))

            Button(
                onClick = { onSave(GameProfile(categoryId, mode, notes)) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = PastaColors.Red),
            ) { Text(stringResource(R.string.gs_save)) }
            Spacer(Modifier.height(4.dp))
            if (onRequestRemove != null) TextButton(
                onClick = onRequestRemove,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.textButtonColors(contentColor = PastaColors.Error),
            ) { Text(stringResource(R.string.gs_remove)) }
        }
    }
}

@Composable
internal fun modeLabel(mode: PerformanceMode): String = stringResource(
    when (mode) {
        PerformanceMode.BALANCED -> R.string.gs_mode_balanced
        PerformanceMode.PERFORMANCE -> R.string.gs_mode_performance
        PerformanceMode.BATTERY_SAVER -> R.string.gs_mode_battery
        PerformanceMode.THERMAL_PROTECTION -> R.string.gs_mode_thermal
        PerformanceMode.CUSTOM -> R.string.gs_mode_custom
    },
)

@Composable
fun CategoriesDialog(
    categories: List<GameCategory>,
    onCreate: (String) -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var newName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.gs_categories_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it.take(MAX_CATEGORY_NAME_UI) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        label = { Text(stringResource(R.string.gs_category_name)) },
                    )
                    TextButton(onClick = {
                        onCreate(newName)
                        newName = ""
                    }) { Text(stringResource(R.string.gs_category_add)) }
                }
                if (categories.isEmpty()) {
                    Text(stringResource(R.string.gs_no_categories), color = PastaColors.TextSecondary)
                }
                categories.forEach { category ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(category.name, modifier = Modifier.weight(1f), color = PastaColors.TextPrimary)
                        IconButton(onClick = { onDelete(category.id) }) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = stringResource(R.string.gs_category_delete),
                                tint = PastaColors.Error,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.gs_done)) } },
    )
}

private const val MAX_CATEGORY_NAME_UI = 40
