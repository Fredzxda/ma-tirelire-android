package org.matirelire.android

import androidx.compose.runtime.Composable

@Composable
internal fun SettingsReferencesDestination(model: DemoViewModel, detail: SettingsDetail?) {
                if (detail == SettingsDetail.CATEGORY_CREATE || detail == SettingsDetail.PAYMENT_CREATE) {
                    val category = detail == SettingsDetail.CATEGORY_CREATE
                    val stateKey = "management-create-$category"
                    val parent = referenceMemory(model, "settings-reference-parent") { "" }.value
                    ReferenceCreateDialog(model, category, parent.ifBlank { null }, stateKey,
                        onCreated = { name ->
                            referenceMemory(model, "dialog-selected-$category") { "" }.value = name
                            settingsBack(model)
                        }, onDismiss = { settingsBack(model) }, embedded = true)
                } else SettingsReferencesPage(model, detail) { model.settingsDetail = it }
}
