package org.matirelire.android

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

@Composable
internal fun SettingsReferencesPage(model: DemoViewModel, detail: SettingsDetail?, navigate: (SettingsDetail) -> Unit) {
    when (detail) {
        SettingsDetail.CATEGORIES, SettingsDetail.PAYMENTS -> {
            val category = detail == SettingsDetail.CATEGORIES
            ReferenceManagementPage(model, category) { parent ->
                referenceMemory(model, "settings-reference-parent") { "" }.value = parent.orEmpty()
                navigate(if (category) SettingsDetail.CATEGORY_CREATE else SettingsDetail.PAYMENT_CREATE)
            }
        }
        SettingsDetail.CURRENCIES -> SettingsBody("settings-currencies-body") { CurrencySettings(model, showInformation = false) }
        SettingsDetail.CHEQUEBOOKS -> ChequebookPage(model)
        else -> SettingsBody("settings-references-body") {
            SettingsGroup(stringResource(R.string.settings_catalogues)) {
                SettingsLinkRow(stringResource(R.string.refs_categories), stringResource(R.string.settings_categories_detail), tag = "settings-categories") { navigate(SettingsDetail.CATEGORIES) }
                SettingsLinkRow(stringResource(R.string.refs_payments), stringResource(R.string.settings_payments_detail), tag = "settings-payments") { navigate(SettingsDetail.PAYMENTS) }
                SettingsLinkRow(stringResource(R.string.currency_settings_title), stringResource(R.string.settings_currencies_detail), tag = "settings-currencies") { navigate(SettingsDetail.CURRENCIES) }
                SettingsLinkRow(stringResource(R.string.books_title), stringResource(R.string.settings_chequebooks_detail), tag = "settings-chequebooks") { navigate(SettingsDetail.CHEQUEBOOKS) }
            }
        }
    }
}
