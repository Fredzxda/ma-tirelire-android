package org.matirelire.android

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Scope the dark fixed menu independently of the light, sage contextual controls. */
@Composable
internal fun OperationsHeaderTheme(content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme.copy(
        primary = Color(0xFFDAEBDF), onPrimary = Color(0xFF142D36),
        primaryContainer = Color(0xFFDAEBDF), onPrimaryContainer = Color(0xFF142D36),
        secondary = Color(0xFFDAEBDF), onSecondary = Color(0xFF142D36),
        secondaryContainer = Color(0xFF206859), onSecondaryContainer = Color.White,
        surface = Color(0xFF142D36), onSurface = Color.White,
        surfaceContainerLow = Color(0xFFDAEBDF), onSurfaceVariant = Color(0xFFDAEBDF),
        outline = Color.White, outlineVariant = Color.White,
        error = Color(0xFFFFB4AB), onError = Color(0xFF142D36))
    CompositionLocalProvider(LocalContentColor provides colors.onSurface) {
        MaterialTheme(colorScheme = colors, content = content)
    }
}

@Composable
internal fun OperationsPanelTheme(content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme.copy(
        primary = AppPalette.Teal, onPrimary = Color.White,
        primaryContainer = AppPalette.Sage, onPrimaryContainer = AppPalette.Ink,
        secondary = AppPalette.Teal, onSecondary = Color.White,
        secondaryContainer = AppPalette.Ivory, onSecondaryContainer = AppPalette.Ink,
        surface = AppPalette.Ivory, onSurface = AppPalette.Ink,
        surfaceContainerLow = AppPalette.Sage, onSurfaceVariant = AppPalette.Ink,
        outline = AppPalette.Teal, outlineVariant = AppPalette.Teal)
    CompositionLocalProvider(LocalContentColor provides AppPalette.Ink) {
        MaterialTheme(colorScheme = colors, shapes = MaterialTheme.shapes.copy(
            small = RoundedCornerShape(6.dp), extraSmall = RoundedCornerShape(6.dp)), content = content)
    }
}
