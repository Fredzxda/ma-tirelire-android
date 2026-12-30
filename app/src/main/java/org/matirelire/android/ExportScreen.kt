package org.matirelire.android

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy

/** Registered outside the gate's content: a picker can outlive a session or rotation. */
@Composable
internal fun ExportFileHost(vault: VaultController) {
    val coordinator = vault.exports
    val input = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument(), coordinator::selectInput)
    val encryptedOutput = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream"),
        coordinator::selectDestination)
    val csvOutput = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv"),
        coordinator::selectDestination)
    val settingsModel: DemoViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val allowed = vault.unlocked && !vault.concealed
    LaunchedEffect(settingsModel.destination.intValue, settingsModel.settingsDetail, coordinator.settingsRead) {
        if (settingsModel.destination.intValue != 3 || settingsModel.settingsDetail != SettingsDetail.EXPORT_READ)
            coordinator.leaveSettingsRead()
    }
    LaunchedEffect(coordinator.inputRequested, allowed) {
        if (allowed && coordinator.inputRequested) {
            coordinator.consumeInputRequest()
            try { input.launch(arrayOf("application/octet-stream", "*/*")) }
            catch (_: Exception) { coordinator.clear() }
        }
    }
    LaunchedEffect(coordinator.outputName, allowed) {
        if (allowed) coordinator.outputName?.let { name ->
            coordinator.consumeOutputName()
            try {
                if (name.endsWith(".mtcsv")) encryptedOutput.launch(name) else csvOutput.launch(name)
            } catch (_: Exception) { coordinator.clear() }
        }
    }
    LaunchedEffect(coordinator.destination, allowed) {
        if (allowed && coordinator.destination != null) coordinator.writeDestination()
    }
    if (!allowed) return
    coordinator.source?.takeUnless { it == ExportSource.EncryptedFile && settingsModel.settingsDetail == SettingsDetail.EXPORT_READ }?.let { selection ->
        val locale = LocalConfiguration.current.locales[0]
        ExportOptionsDialog(selection, coordinator.busy, coordinator::clear,
            onExport = { encrypted, password -> coordinator.prepare(encrypted, password, locale) },
            onRead = { password ->
                if (coordinator.prepareInput(password)) input.launch(arrayOf("application/octet-stream", "*/*"))
            })
    }
    coordinator.feedback?.let { message ->
        AlertDialog(onDismissRequest = coordinator::dismissFeedback,
            text = { Text(stringResource(message)) },
            confirmButton = { TextButton(onClick = coordinator::dismissFeedback) { Text(stringResource(android.R.string.ok)) } },
            properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn))
    }
}

@Composable
internal fun ExportOptionsDialog(source: ExportSource, busy: Boolean, onCancel: () -> Unit,
    onExport: (Boolean, String) -> Unit, onRead: (String) -> Unit) {
    var encrypted by remember(source) { mutableStateOf(true) }
    var password by remember(source) { mutableStateOf("") }
    var confirmation by remember(source) { mutableStateOf("") }
    var warning by remember(source) { mutableStateOf(false) }
    val reading = source == ExportSource.EncryptedFile
    Dialog(onDismissRequest = { if (!busy) onCancel() }, properties = DialogProperties(
        usePlatformDefaultWidth = false, decorFitsSystemWindows = false, securePolicy = SecureFlagPolicy.SecureOn)) {
        Surface(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).imePadding()) {
            Column(Modifier.fillMaxSize()) {
                AppScreenHeader(stringResource(if (reading) R.string.export_read else R.string.export_title),
                    onBack = if (busy) null else onCancel)
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)
                    .testTag("export-options"), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    InformationHeader(R.string.export_title, listOf(R.string.export_information))
                    when (source) {
                        is ExportSource.Operations -> Text(stringResource(R.string.export_row_count, source.rows.size))
                        is ExportSource.Report -> Text(OperationDates.display(source.preferences.from, LocalConfiguration.current.locales[0]) +
                            " – " + OperationDates.display(source.preferences.until, LocalConfiguration.current.locales[0]) +
                            " · " + source.result.currency)
                        ExportSource.EncryptedFile -> Text(stringResource(R.string.export_read_detail))
                    }
                    if (!reading) AppSegments(values = listOf(true, false), selectedValue = encrypted,
                        label = { stringResource(if (it) R.string.export_encrypted else R.string.export_plain) },
                        tag = "export-format", onSelect = { encrypted = it; password = ""; confirmation = "" },
                        enabled = { !busy })
                    if (encrypted || reading) {
                        SecretField(password, { password = it }, R.string.export_password, !busy,
                            Modifier.testTag("export-password"))
                        if (!reading) SecretField(confirmation, { confirmation = it }, R.string.vault_confirm_password, !busy,
                            Modifier.testTag("export-password-confirm"))
                    }
                    if (busy) CircularProgressIndicator(Modifier.testTag("export-busy"))
                    AppButton(onClick = {
                        if (reading || !encrypted) warning = true
                        else { onExport(true, password); password = ""; confirmation = "" }
                    }, enabled = !busy && (if (reading) password.isNotEmpty()
                        else !encrypted || (password.length >= 16 && password == confirmation)),
                        modifier = Modifier.fillMaxWidth().testTag("export-save")) {
                        Text(stringResource(if (reading) R.string.export_choose_encrypted else R.string.export_choose_destination))
                    }
                    AppOutlinedButton(onClick = onCancel, enabled = !busy,
                        modifier = Modifier.fillMaxWidth().testTag("export-cancel")) { Text(stringResource(android.R.string.cancel)) }
                }
            }
        }
    }
    if (warning) AlertDialog(onDismissRequest = { warning = false },
        title = { Text(stringResource(R.string.export_plain)) },
        text = { Text(stringResource(R.string.export_plain_warning), Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = { TextButton(onClick = {
            warning = false
            if (reading) onRead(password) else onExport(false, "")
            password = ""; confirmation = ""
        }, modifier = Modifier.testTag("export-confirm-plain")) { Text(stringResource(R.string.export_plain_confirm)) } },
        dismissButton = { TextButton(onClick = { warning = false }, modifier = Modifier.testTag("export-cancel-plain")) {
            Text(stringResource(android.R.string.cancel))
        } }, properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn))
}
