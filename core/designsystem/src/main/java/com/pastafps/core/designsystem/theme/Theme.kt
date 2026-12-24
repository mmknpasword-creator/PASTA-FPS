package com.pastafps.core.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val PastaDarkScheme = darkColorScheme(
    primary = PastaColors.Red,
    onPrimary = PastaColors.TextPrimary,
    secondary = PastaColors.Orange,
    onSecondary = PastaColors.Black,
    background = PastaColors.Black,
    onBackground = PastaColors.TextPrimary,
    surface = PastaColors.Charcoal,
    onSurface = PastaColors.TextPrimary,
    surfaceVariant = PastaColors.CharcoalRaised,
    onSurfaceVariant = PastaColors.TextSecondary,
    outline = PastaColors.Border,
    error = PastaColors.Error,
)

/**
 * PASTA FPS theme. Dark only in this milestone; the gaming identity is dark by design.
 * Layout direction is NOT forced here: it follows the app locale so Arabic renders RTL
 * and English renders LTR automatically.
 */
@Composable
fun PastaFpsTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PastaDarkScheme,
        typography = PastaTypography,
        content = content,
    )
}
