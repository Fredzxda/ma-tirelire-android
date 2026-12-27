package org.matirelire.android

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource

internal enum class ClearingFilter { ANY, CLEARED, UNCLEARED;
    fun accepts(row: DemoTransaction) = this == ANY || row.cleared == (this == CLEARED)
}
@Composable
internal fun ClearingFilterSelector(model: DemoViewModel) {
    var open by remember { mutableStateOf(false) }
    fun label(value: ClearingFilter) = when(value) {
        ClearingFilter.ANY -> R.string.search_clearing_any
        ClearingFilter.CLEARED -> R.string.search_clearing_cleared
        ClearingFilter.UNCLEARED -> R.string.search_clearing_uncleared
    }
    Box {
        AppOutlinedButton(onClick = { open = true }, modifier = Modifier.testTag("operations-clearing-filter"),
            shape = RoundedCornerShape(6.dp), border = BorderStroke(1.dp, AppPalette.Teal),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = AppPalette.Ivory, contentColor = AppPalette.Ink),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)) {
            Text(stringResource(label(model.clearingFilter)) + " ▾", maxLines = 1)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            ClearingFilter.entries.forEach { value ->
                DropdownMenuItem(text = { Text(stringResource(label(value))) }, modifier = Modifier.testTag("clearing-${value.name}"),
                    onClick = { model.clearingFilter = value; open = false })
            }
        }
    }
}
