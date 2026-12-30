package org.matirelire.android

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
internal fun EntryParty(model: DemoViewModel, draft: EntryDraft, modifier: Modifier = Modifier) {
    var anchor by remember { mutableStateOf(Rect.Zero) }
    var focused by remember { mutableStateOf(false) }
    var dismissed by remember { mutableStateOf(false) }
    val choices = PartySuggestions.find(model.transactions, draft)
    Column(modifier) {
        PinnedLabelField(draft.merchant, { dismissed = false; model.changeParty(it) }, stringResource(R.string.entry_merchant),
            Modifier.fillMaxWidth().testTag("entry-merchant").onGloballyPositioned { anchor = Rect(it.positionInRoot(), it.size.toSize()) }.onFocusChanged { focused = it.isFocused }, maxLength = 100)
        EntrySuggestions(focused && !dismissed, choices.mapIndexed { index, value -> value to "party-suggestion-$index" }, "party-suggestions", anchor) {
                model.selectParty(choices[it]); dismissed = true
            }
    }
}

@Composable
internal fun EntryHelp(draft: EntryDraft, linked: Boolean, recurring: Boolean = false) {
    var open by remember { mutableStateOf(false) }
    val informationLabel = stringResource(R.string.entry_information_title)
    IconButton(onClick = { open = true }, modifier = Modifier.testTag("entry-information").semantics { contentDescription = informationLabel }) {
        androidx.compose.material3.Icon(androidx.compose.ui.res.painterResource(R.drawable.ic_ui_info), null,
            tint = androidx.compose.ui.graphics.Color.White)
    }
    if (open) AlertDialog(onDismissRequest = { open = false }, title = { Text(stringResource(R.string.entry_information_title)) },
        text = { Column(Modifier.verticalScroll(rememberScrollState()).testTag("entry-information-content"), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.entry_party_information))
            if (recurring) Text(stringResource(R.string.repeat_scope_hint))
            Text(stringResource(if (recurring) R.string.repeat_remaining_hint else R.string.repeat_limits_hint))
            Text(stringResource(R.string.repeat_confirm_hint))
            if (draft.transferTarget != null) Text(stringResource(if (linked) R.string.transfer_edit_hint else R.string.transfer_conversion_hint))
        } }, confirmButton = { TextButton(onClick = { open = false }) { Text(stringResource(android.R.string.ok)) } },
        properties = androidx.compose.ui.window.DialogProperties(securePolicy = androidx.compose.ui.window.SecureFlagPolicy.SecureOn))
}
