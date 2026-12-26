package org.matirelire.android

import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

internal fun ComponentActivity.configureSystemBars() {
    enableEdgeToEdge(
        statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT))
    window.isNavigationBarContrastEnforced = false
}

/** White Android status icons always have an opaque dark backing; consume safe insets only once. */
@Composable
internal fun SystemBarFrame(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0xFF142D36))
        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))) {
        content()
    }
}
