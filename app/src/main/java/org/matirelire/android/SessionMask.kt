package org.matirelire.android

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag

/** Dispose visual dialogs and editable secrets while leaving the authenticated session in memory. */
@Composable
internal fun VaultSessionMask(covered: Boolean, content: @Composable () -> Unit) {
    if(covered) Surface(Modifier.fillMaxSize().testTag("vault-session-covered"),color=MaterialTheme.colorScheme.background) { }
    else content()
}
