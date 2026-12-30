package org.matirelire.android

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
internal fun SettingsScreen(vault: VaultController, activity: FragmentActivity) {
    val model: DemoViewModel = viewModel()
    SettingsNavigation(model) { section, detail ->
        when (section) {
            SettingsSection.REFERENCES -> SettingsReferencesDestination(model, detail)
            SettingsSection.PLANNING -> when (detail) {
                SettingsDetail.SERIES -> SettingsSeriesPage(model, !vault.busy)
                SettingsDetail.ALERT_THRESHOLDS -> SettingsThresholdsPage(model, !vault.busy)
                else -> SettingsPlanningPage(model, vault) { model.settingsDetail = it }
            }
            SettingsSection.VALUE_DATES -> when (detail) {
                SettingsDetail.VALUE_CALENDAR -> SettingsValueCalendarPage(model, enabled = !vault.busy)
                SettingsDetail.VALUE_EXCLUSIONS -> SettingsValueExclusionsPage(model, enabled = !vault.busy)
                else -> SettingsValueDatesPage(model, { model.settingsDetail = it }, enabled = !vault.busy)
            }
            SettingsSection.DISPLAY -> SettingsDisplayPage(model, !vault.busy)
            else -> SettingsVaultPage(vault, activity, model, section, detail) { model.settingsDetail = it }
        }
    }
}

/** Navigation survives rotation only in the authenticated ViewModel. */
@Composable
internal fun SettingsNavigation(model: DemoViewModel, content: @Composable (SettingsSection, SettingsDetail?) -> Unit) {
    val section = model.settingsSection
    val detail = model.settingsDetail
    var information by remember(section, detail) { mutableStateOf(false) }
    val title = stringResource(detail?.let(::settingsDetailTitle) ?: section?.titleRes ?: R.string.settings)
    if (information) AlertDialog(onDismissRequest = { information = false },
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).testTag("settings-information-content"),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                settingsInformation(section, detail).forEach { Text(stringResource(it)) }
            }
        },
        confirmButton = { TextButton(onClick = { information = false }) { Text(stringResource(android.R.string.ok)) } },
        properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn))
    if (section == null) {
        SettingsOverview(onSelect = { model.settingsDetail = null; model.settingsSection = it }, onInfo = { information = true })
        return
    }
    BackHandler { settingsBack(model) }
    Column(Modifier.fillMaxSize()) {
        AppScreenHeader(title, Modifier.testTag("settings-header"), onBack = { settingsBack(model) },
            onInfo = { information = true })
        Box(Modifier.weight(1f).fillMaxWidth().testTag("settings-page")) {
            key(section, detail) { content(section, detail) }
        }
    }
}

internal fun settingsBack(model: DemoViewModel) {
    if (model.settingsDetail == SettingsDetail.CATEGORY_CREATE || model.settingsDetail == SettingsDetail.PAYMENT_CREATE) {
        val category = model.settingsDetail == SettingsDetail.CATEGORY_CREATE
        model.referenceUiStates.keys.removeAll { it.startsWith("management-create-$category") }
    }
    model.settingsDetail = when (model.settingsDetail) {
        SettingsDetail.CATEGORY_CREATE -> SettingsDetail.CATEGORIES
        SettingsDetail.PAYMENT_CREATE -> SettingsDetail.PAYMENTS
        null -> { model.settingsSection = null; null }
        else -> null
    }
}

internal fun settingsDetailTitle(detail: SettingsDetail): Int = when (detail) {
    SettingsDetail.CATEGORIES -> R.string.refs_categories
    SettingsDetail.PAYMENTS -> R.string.refs_payments
    SettingsDetail.CURRENCIES -> R.string.currency_settings_title
    SettingsDetail.CHEQUEBOOKS -> R.string.books_title
    SettingsDetail.CATEGORY_CREATE -> R.string.refs_new_category
    SettingsDetail.PAYMENT_CREATE -> R.string.refs_new_payment
    SettingsDetail.SERIES -> R.string.repeat_manage
    SettingsDetail.ALERT_THRESHOLDS -> R.string.settings_thresholds_title
    SettingsDetail.VALUE_CALENDAR -> R.string.value_closed_weekdays
    SettingsDetail.VALUE_EXCLUSIONS -> R.string.value_closed_dates
    SettingsDetail.BACKUP_CONFIGURATION -> R.string.vault_backup_password
    SettingsDetail.RESTORE -> R.string.vault_restore_pick
    SettingsDetail.EXPORT_READ -> R.string.export_read
    SettingsDetail.RELEASE_NOTES -> R.string.release_notes_open
    SettingsDetail.LICENSES -> R.string.vault_licenses
    SettingsDetail.MAINTENANCE_PREPARE -> R.string.date_migration_title
}

private fun settingsInformation(section: SettingsSection?, detail: SettingsDetail?): List<Int> = when {
    detail == SettingsDetail.CURRENCIES -> listOf(R.string.currency_local_only)
    detail == SettingsDetail.CHEQUEBOOKS -> listOf(R.string.books_information)
    detail == SettingsDetail.BACKUP_CONFIGURATION -> listOf(R.string.vault_setup_password_hint, R.string.vault_change_password_hint)
    detail == SettingsDetail.RESTORE -> listOf(R.string.vault_restore_description)
    detail == SettingsDetail.EXPORT_READ -> listOf(R.string.export_information, R.string.export_read_detail)
    detail == SettingsDetail.LICENSES -> listOf(R.string.vault_license_notice)
    section == SettingsSection.REFERENCES -> listOf(R.string.refs_accounts_hint, R.string.refs_transfer_protected, R.string.refs_remove_hint)
    section == SettingsSection.PLANNING -> listOf(R.string.anticipation_hint, R.string.alert_info, R.string.repeat_resume_hint)
    section == SettingsSection.VALUE_DATES -> listOf(R.string.value_info)
    section == SettingsSection.DISPLAY -> listOf(R.string.language_hint)
    section == SettingsSection.SECURITY -> listOf(R.string.security_detail, R.string.privacy_detail)
    section == SettingsSection.BACKUPS -> listOf(R.string.vault_local_directory_hint, R.string.vault_setup_password_hint, R.string.vault_weekly_hint, R.string.vault_restore_description)
    section == SettingsSection.MAINTENANCE -> listOf(R.string.date_migration_hint)
    section == SettingsSection.ABOUT -> listOf(R.string.vault_license_notice)
    else -> listOf(R.string.security_detail, R.string.privacy_detail, R.string.language_hint)
}
