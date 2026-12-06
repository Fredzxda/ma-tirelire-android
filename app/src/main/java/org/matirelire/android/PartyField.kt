package org.matirelire.android

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties

@Composable
internal fun EntryParty(model: DemoViewModel, draft: EntryDraft, modifier: Modifier = Modifier) {
    var focused by remember { mutableStateOf(false) }
    var dismissed by remember { mutableStateOf(false) }
    val choices = PartySuggestions.find(model.transactions, draft)
    Box(modifier) {
        PinnedLabelField(draft.merchant, { dismissed = false; model.changeParty(it) }, stringResource(R.string.entry_merchant),
            Modifier.fillMaxWidth().testTag("entry-merchant").onFocusChanged { focused = it.isFocused }, maxLength = 100)
        DropdownMenu(expanded = focused && !dismissed && choices.isNotEmpty(), onDismissRequest = { dismissed = true },
            modifier = Modifier.heightIn(max = 240.dp), properties = PopupProperties(focusable = false)) {
            choices.forEachIndexed { index, value ->
                DropdownMenuItem(text = { Text(value) }, modifier = Modifier.testTag("party-suggestion-$index"),
                    onClick = { model.selectParty(value); dismissed = true })
            }
        }
    }
}

@Composable
internal fun EntryHelp(draft: EntryDraft, linked: Boolean) {
    var open by remember { mutableStateOf(false) }
    val informationLabel = stringResource(R.string.entry_information_title)
    IconButton(onClick = { open = true }, modifier = Modifier.testTag("entry-information").semantics { contentDescription = informationLabel }) {
        Text("ⓘ", modifier = Modifier, style = MaterialTheme.typography.titleLarge)
    }
    if (open) AlertDialog(onDismissRequest = { open = false }, title = { Text(stringResource(R.string.entry_information_title)) },
        text = { Column(Modifier.verticalScroll(rememberScrollState()).testTag("entry-information-content"), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.entry_party_information))
            if (draft.transferTarget != null) Text(stringResource(if (linked) R.string.transfer_edit_hint else R.string.transfer_conversion_hint))
        } }, confirmButton = { TextButton(onClick = { open = false }) { Text(stringResource(android.R.string.ok)) } },
        properties = androidx.compose.ui.window.DialogProperties(securePolicy = androidx.compose.ui.window.SecureFlagPolicy.SecureOn))
}
