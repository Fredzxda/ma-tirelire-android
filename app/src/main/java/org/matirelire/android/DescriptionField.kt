package org.matirelire.android

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource

@Composable
internal fun EntryDescriptionSuggestions(model: DemoViewModel, draft: EntryDraft, modifier: Modifier = Modifier) {
    var anchor by remember { mutableStateOf(Rect.Zero) }
    var focused by remember { mutableStateOf(false) }
    var dismissed by remember { mutableStateOf(false) }
    val choices = model.descriptionSuggestions(draft.description)
    Column(modifier) {
        PinnedLabelField(draft.description, {
            dismissed = false
            model.changeDescription(it)
        }, stringResource(R.string.description), Modifier.fillMaxWidth().testTag("entry-description").onGloballyPositioned { anchor = Rect(it.positionInRoot(), it.size.toSize()) }
            .onFocusChanged {
                val lostFocus = focused && !it.isFocused
                focused = it.isFocused
                if (lostFocus) model.completeDescription()
            }, maxLength = 100)
        EntrySuggestions(focused && !dismissed, choices.map { it.description to "description-suggestion-${it.id}" }, "description-suggestions", anchor) {
                model.selectDescription(choices[it].id); dismissed = true
            }
    }
}
