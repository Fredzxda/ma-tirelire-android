package org.matirelire.android

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy

@Composable internal fun EntryTemplateButton(model: DemoViewModel, tint: androidx.compose.ui.graphics.Color = LocalContentColor.current) {
    IconButton(onClick = { model.templateUi = TemplateUi(open = true) }, modifier = Modifier.testTag("entry-templates")) {
        Icon(androidx.compose.ui.res.painterResource(R.drawable.ic_entry_templates),
            contentDescription = stringResource(R.string.templates_title),
            tint = tint)
    }
}

@Composable internal fun EntryTemplateDialog(model: DemoViewModel) {
    val state = model.templateUi
    if (!state.open) return
    val locale = LocalConfiguration.current.locales[0]
    val shortcutError = when (state.shortcutProblem(model.entryTemplates)) {
        TemplateShortcutProblem.FORMAT -> R.string.templates_shortcut_format
        TemplateShortcutProblem.DUPLICATE -> R.string.templates_shortcut_duplicate
        null -> null
    }
    Dialog(onDismissRequest = { model.templateUi = TemplateUi() }, properties = DialogProperties(
        securePolicy = SecureFlagPolicy.SecureOn, usePlatformDefaultWidth = false)) {
        Surface(Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(12.dp), shape = MaterialTheme.shapes.large) {
            Column(Modifier.heightIn(max = 600.dp).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row {
                    Text(stringResource(R.string.templates_title), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { model.templateUi = if (state.saving) state.copy(saving = false, error = false) else state.startSaving() }, modifier = Modifier.testTag("template-remember")) {
                        Text(stringResource(if (state.saving) R.string.cancel else R.string.templates_save_current))
                    }
                }
                if (state.saving) {
                    OutlinedTextField(state.name, { model.templateUi = state.copy(name = it.take(60), error = false, replaceId = null) },
                        label = { Text(stringResource(R.string.templates_name)) }, modifier = Modifier.fillMaxWidth().testTag("template-name"))
                    OutlinedTextField(state.shortcut, { model.templateUi = state.copy(shortcut = it, error = false) },
                        isError = shortcutError != null,
                        supportingText = { if (shortcutError != null) Text(stringResource(shortcutError)) },
                        label = { Text(stringResource(R.string.templates_shortcut)) }, modifier = Modifier.fillMaxWidth().testTag("template-shortcut"))
                    Row { Checkbox(state.autoSave, { model.templateUi = state.copy(autoSave = it) }); Text(stringResource(R.string.templates_auto)) }
                    TextButton(onClick = {
                        val existing = model.entryTemplates.firstOrNull { it.name.equals(state.name.trim(), true) }
                        if (existing != null && state.replaceId != existing.id) model.templateUi = state.copy(replaceId = existing.id)
                        else if (!model.saveTemplate(locale, existing?.id)) model.templateUi = state.copy(error = true)
                    }, enabled = shortcutError == null, modifier = Modifier.testTag("template-save")) { Text(stringResource(if (state.replaceId == null) R.string.save else R.string.templates_replace)) }
                    if (state.replaceId != null) Text(stringResource(R.string.templates_replace_warning))
                } else {
                    OutlinedTextField(state.query, { model.templateUi = state.copy(query = it, error = false) },
                        label = { Text(stringResource(R.string.templates_find)) }, modifier = Modifier.fillMaxWidth().testTag("template-search"))
                    model.entryTemplates.filter { it.name.contains(state.query, true) || it.shortcut.contains(state.query, true) }.forEach { t ->
                        Row(Modifier.fillMaxWidth()) {
                            TextButton(onClick = { if (!model.applyTemplate(t.id, locale)) model.templateUi = state.copy(error = true) },
                                enabled = model.draft?.editingId == null && !model.isArchived(t.account) && t.target?.let(model::isArchived) != true,
                                modifier = Modifier.weight(1f).testTag("template-apply-${t.id}")) {
                                Column { Text(t.name); Text(model.accountNames.getOrNull(t.account).orEmpty() +
                                    (if (t.shortcut.isEmpty()) "" else " · " + t.shortcut), style = MaterialTheme.typography.labelSmall) }
                            }
                            IconButton(onClick = { model.templateUi = state.copy(deleteId = t.id) }) {
                                Icon(androidx.compose.ui.res.painterResource(R.drawable.ic_delete), stringResource(R.string.delete_action))
                            }
                        }
                    }
                }
                if (state.error) Text(stringResource(R.string.templates_error), color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { model.templateUi = state.copy(deleteId = "help") }) { Text(stringResource(R.string.templates_info)) }
                TextButton(onClick = { model.templateUi = TemplateUi() }, modifier = Modifier.testTag("templates-close")) { Text(stringResource(R.string.templates_close)) }
            }
        }
    }
    if (state.deleteId != null) AlertDialog(onDismissRequest = { model.templateUi = state.copy(deleteId = null) },
        title = { Text(stringResource(if (state.deleteId == "help") R.string.templates_info else R.string.delete_action)) },
        text = { Text(stringResource(if (state.deleteId == "help") R.string.templates_help else R.string.templates_delete_warning), modifier = Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = { TextButton(onClick = {
            if (state.deleteId != "help") { model.entryTemplates.removeAll { it.id == state.deleteId }; model.onChange?.invoke() }
            model.templateUi = state.copy(deleteId = null)
        }) { Text(stringResource(if (state.deleteId == "help") R.string.templates_close else R.string.delete_action)) } },
        dismissButton = { if (state.deleteId != "help") TextButton(onClick = { model.templateUi = state.copy(deleteId = null) }) { Text(stringResource(R.string.cancel)) } },
        properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn))
}
