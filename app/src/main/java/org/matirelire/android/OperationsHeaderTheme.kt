package org.matirelire.android

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

/** The Accounts palette, scoped to the fixed controls so transaction cards keep their theme. */
@Composable
internal fun OperationsHeaderTheme(content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme.copy(
        primary = Color(0xFFDAEBDF), onPrimary = Color(0xFF142D36),
        primaryContainer = Color(0xFFDAEBDF), onPrimaryContainer = Color(0xFF142D36),
        secondary = Color(0xFFDAEBDF), onSecondary = Color(0xFF142D36),
        secondaryContainer = Color(0xFF206859), onSecondaryContainer = Color.White,
        surface = Color(0xFF142D36), onSurface = Color.White,
        surfaceContainerLow = Color(0xFF29434A), onSurfaceVariant = Color(0xFFDAEBDF),
        outline = Color(0xFFB9CEC8), outlineVariant = Color(0xFFB9CEC8),
        error = Color(0xFFFFB4AB), onError = Color(0xFF142D36))
    CompositionLocalProvider(LocalContentColor provides colors.onSurface) {
        MaterialTheme(colorScheme = colors, content = content)
    }
}
