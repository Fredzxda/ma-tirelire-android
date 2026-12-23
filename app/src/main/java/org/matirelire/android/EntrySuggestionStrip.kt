package org.matirelire.android

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Suggestions belong to the form's scroll area: no popup can cover the IME or following fields. */
@Composable
internal fun EntrySuggestionStrip(choices: List<Pair<String, String>>, tag: String, select: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).testTag(tag),
        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        choices.forEachIndexed { index, (text, itemTag) ->
            OutlinedButton(onClick = { select(index) }, modifier = Modifier.widthIn(max = 260.dp)
                .heightIn(min = 48.dp).testTag(itemTag)) {
                Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
