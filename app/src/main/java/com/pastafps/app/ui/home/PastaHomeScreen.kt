package com.pastafps.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pastafps.app.R
import com.pastafps.core.designsystem.theme.PastaColors

/** Phase 1 placeholder home. Shows the module map so progress is visible on the device. */
@Composable
fun PastaHomeScreen(onOpenShizuku: () -> Unit = {}) {
    val modules = listOf(
        R.string.module_gaming_space to R.string.status_written,
        R.string.module_game_turbo to R.string.status_planned,
        R.string.module_translator to R.string.status_planned,
        R.string.module_shizuku to R.string.status_written,
        R.string.module_permissions to R.string.status_planned,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PastaColors.Black)
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Spacer(Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.home_title),
            style = MaterialTheme.typography.headlineMedium,
            color = PastaColors.Red,
        )
        Text(
            text = stringResource(R.string.home_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = PastaColors.TextSecondary,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.home_phase_label),
            style = MaterialTheme.typography.labelLarge,
            color = PastaColors.Orange,
        )
        Spacer(Modifier.height(8.dp))

        modules.forEach { (name, status) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PastaColors.Charcoal)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(name),
                    style = MaterialTheme.typography.titleMedium,
                    color = PastaColors.TextPrimary,
                )
                Text(
                    text = stringResource(status),
                    style = MaterialTheme.typography.bodyMedium,
                    color = PastaColors.TextSecondary,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.home_shizuku_optional),
            style = MaterialTheme.typography.bodySmall,
            color = PastaColors.TextSecondary,
        )
        Button(
            onClick = onOpenShizuku,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = PastaColors.Red),
        ) {
            Text(stringResource(R.string.module_shizuku))
        }
    }
}
