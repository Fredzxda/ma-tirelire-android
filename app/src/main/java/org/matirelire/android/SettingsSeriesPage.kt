package org.matirelire.android

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

@Composable
internal fun SettingsSeriesPage(model: DemoViewModel, enabled: Boolean) {
    val locale = LocalConfiguration.current.locales[0]
    SettingsBody("settings-series-body") {
        if (model.recurrenceBlocked) Text(stringResource(R.string.repeat_blocked), color = MaterialTheme.colorScheme.error)
        if (model.rules.isEmpty()) Text(stringResource(R.string.repeat_empty))
        model.rules.forEach { rule ->
            SettingsGroup {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(rule.description, style = MaterialTheme.typography.titleMedium)
                    Text(repeatLabel(rule.frequency))
                    Text(stringResource(R.string.repeat_next,
                        (if (rule.active) model.nextSeriesEditableDate(rule.id) else null)?.let { OperationDates.display(it.toString(), locale) }
                            ?: stringResource(R.string.repeat_stopped)))
                    if (enabled) SeriesNextDateButton(model, rule)
                    AppOutlinedButton(onClick = { model.setSeriesActive(rule.id, !rule.active) },
                        enabled = enabled && (rule.active || rule.copy(active = true).nextDate() != null)) {
                        Text(stringResource(if (rule.active) R.string.repeat_pause else R.string.repeat_resume))
                    }
                }
            }
        }
    }
}
