package org.matirelire.android

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import java.text.DateFormat
import java.util.Date

@Composable
internal fun SettingsVaultPage(vault: VaultController, activity: FragmentActivity, model: DemoViewModel,
    section: SettingsSection, detail: SettingsDetail?, onNavigate: (SettingsDetail) -> Unit) {
    SettingsBody("settings-vault-body") {
        if (vault.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        vault.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        when (detail) {
            SettingsDetail.BACKUP_CONFIGURATION -> BackupConfigurationPage(vault)
            SettingsDetail.RESTORE -> {
                RestorePicker(vault)
                if (vault.restorePending) RestoreForm(vault, activity)
            }
            SettingsDetail.EXPORT_READ -> SettingsExportReadPage(vault)
            SettingsDetail.RELEASE_NOTES -> {
                Text(stringResource(R.string.release_notes_changes))
                Text(stringResource(R.string.release_notes_test_title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.release_notes_tests))
            }
            SettingsDetail.LICENSES -> {
                val notices = remember(activity) {
                    activity.assets.open("licenses.txt").bufferedReader(Charsets.UTF_8).use { it.readText() }
                }
                Text(notices, style = MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("settings-licenses"))
            }
            SettingsDetail.MAINTENANCE_PREPARE -> {
                MaintenanceStatus(model)
                AppOutlinedButton(onClick = vault::migrateDates, enabled = !vault.busy,
                    modifier = Modifier.testTag("settings-normalize")) { Text(stringResource(R.string.date_migration_action)) }
            }
            else -> when (section) {
                SettingsSection.SECURITY -> SettingsGroup(stringResource(R.string.settings_protection)) {
                    SettingsValueRow(stringResource(R.string.settings_android_auth), stringResource(R.string.settings_active))
                    SettingsValueRow(stringResource(R.string.settings_short_resume), stringResource(R.string.settings_resume_limit))
                    SettingsAction(stringResource(R.string.vault_lock_now), "settings-lock", !vault.busy, vault::lock)
                }
                SettingsSection.BACKUPS -> SettingsGroup(stringResource(R.string.settings_encrypted_archives)) {
                    SettingsLinkRow(stringResource(R.string.settings_backup_folder),
                        stringResource(if (vault.directorySelected) R.string.vault_directory_selected else R.string.vault_choose_directory),
                        "settings-backup-folder", !vault.busy) { vault.pickDirectory?.invoke() }
                    SettingsLinkRow(stringResource(R.string.vault_backup_password),
                        stringResource(if (vault.backupConfigured) R.string.settings_configured else R.string.settings_not_configured),
                        "settings-backup-configuration", !vault.busy) { onNavigate(SettingsDetail.BACKUP_CONFIGURATION) }
                    val last = if (vault.lastBackupMillis > 0) DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(vault.lastBackupMillis))
                        else stringResource(R.string.vault_no_backup)
                    SettingsValueRow(stringResource(R.string.settings_last_backup), last)
                    SettingsAction(stringResource(R.string.vault_backup_now), "settings-backup-now", vault.backupConfigured && !vault.busy, vault::backupNow, true)
                    SettingsLinkRow(stringResource(R.string.settings_restore), stringResource(R.string.vault_restore_pick),
                        "settings-restore", !vault.busy) { onNavigate(SettingsDetail.RESTORE) }
                    SettingsLinkRow(stringResource(R.string.export_read), tag = "export-read", enabled = !vault.busy) { onNavigate(SettingsDetail.EXPORT_READ) }
                }
                SettingsSection.MAINTENANCE -> SettingsGroup(stringResource(R.string.date_migration_title)) {
                    MaintenanceStatus(model)
                    SettingsLinkRow(stringResource(R.string.date_migration_action), tag = "settings-maintenance-prepare",
                        enabled = !vault.busy) { onNavigate(SettingsDetail.MAINTENANCE_PREPARE) }
                }
                SettingsSection.ABOUT -> SettingsGroup(stringResource(R.string.brand)) {
                    SettingsValueRow(stringResource(R.string.settings_version), BuildConfig.VERSION_NAME)
                    SettingsLinkRow(stringResource(R.string.release_notes_open), tag = "settings-release-notes") { onNavigate(SettingsDetail.RELEASE_NOTES) }
                    SettingsLinkRow(stringResource(R.string.vault_licenses), tag = "settings-licenses-open") { onNavigate(SettingsDetail.LICENSES) }
                }
                else -> Unit
            }
        }
    }
}

@Composable
private fun MaintenanceStatus(model: DemoViewModel) {
    val unresolved = model.transactions.count { OperationDates.parse(it.date) == null && OperationDates.forOrdering(it.date) == null }
    SettingsValueRow(stringResource(R.string.settings_dates_to_check), unresolved.toString(), Modifier.testTag("settings-unresolved"))
}

@Composable
private fun SettingsAction(label: String, tag: String, enabled: Boolean, action: () -> Unit, primary: Boolean = false) {
    Column(Modifier.fillMaxWidth().padding(12.dp)) {
        if (primary) AppButton(onClick = action, enabled = enabled, modifier = Modifier.fillMaxWidth().testTag(tag)) { Text(label) }
        else AppOutlinedButton(onClick = action, enabled = enabled, modifier = Modifier.fillMaxWidth().testTag(tag)) { Text(label) }
    }
}

@Composable
private fun BackupConfigurationPage(vault: VaultController) {
    BackupConfigurationForm(vault.directorySelected, vault.busy, { vault.pickDirectory?.invoke() }, vault::configureBackup)
}

@Composable
internal fun BackupConfigurationForm(directorySelected: Boolean, busy: Boolean, onDirectory: () -> Unit, onSave: (String) -> Unit) {
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    ClearSecretsOnStop { password = ""; confirmation = "" }
    if (!directorySelected) AppOutlinedButton(onClick = onDirectory, enabled = !busy) {
        Text(stringResource(R.string.vault_choose_directory))
    }
    else {
        Text(stringResource(R.string.vault_directory_selected))
        SecretField(password, { password = it }, R.string.vault_backup_password, !busy, Modifier.testTag("settings-backup-password"))
        SecretField(confirmation, { confirmation = it }, R.string.vault_confirm_password, !busy, Modifier.testTag("settings-backup-confirm"))
        if (confirmation.isNotEmpty() && password != confirmation) Text(stringResource(R.string.vault_mismatch), color = MaterialTheme.colorScheme.error)
        AppButton(onClick = { onSave(password); password = ""; confirmation = "" },
            enabled = !busy && password.length >= 16 && password == confirmation,
            modifier = Modifier.testTag("settings-backup-save")) { Text(stringResource(R.string.vault_configure_backup)) }
    }
}

@Composable
private fun SettingsExportReadPage(vault: VaultController) {
    SettingsExportReadForm(vault.exports, vault.busy)
}

@Composable
internal fun SettingsExportReadForm(coordinator: ExportCoordinator, vaultBusy: Boolean) {
    var password by remember { mutableStateOf("") }
    var warning by remember { mutableStateOf(false) }
    ClearSecretsOnStop { password = ""; warning = false }
    SecretField(password, { password = it }, R.string.export_password, !coordinator.busy, Modifier.testTag("settings-export-password"))
    if (coordinator.busy) CircularProgressIndicator()
    AppButton(onClick = { warning = true }, enabled = password.isNotEmpty() && !vaultBusy && !coordinator.busy,
        modifier = Modifier.testTag("settings-export-read")) { Text(stringResource(R.string.export_choose_encrypted)) }
    if (warning) AlertDialog(onDismissRequest = { warning = false },
        title = { Text(stringResource(R.string.export_plain)) }, text = { Text(stringResource(R.string.export_plain_warning)) },
        confirmButton = { TextButton(onClick = {
            warning = false
            coordinator.requestSettingsInput(password)
            password = ""
        }) { Text(stringResource(R.string.export_plain_confirm)) } },
        dismissButton = { TextButton(onClick = { warning = false }) { Text(stringResource(android.R.string.cancel)) } },
        properties = androidx.compose.ui.window.DialogProperties(securePolicy = androidx.compose.ui.window.SecureFlagPolicy.SecureOn))
}
