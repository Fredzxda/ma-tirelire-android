package org.matirelire.android

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

internal enum class SettingsSection(val titleRes: Int, val detailRes: Int) {
    REFERENCES(R.string.visual_references, R.string.visual_references_detail),
    PLANNING(R.string.visual_planning, R.string.visual_planning_detail),
    VALUE_DATES(R.string.visual_value_dates, R.string.visual_value_dates_detail),
    DISPLAY(R.string.visual_display, R.string.visual_display_detail),
    SECURITY(R.string.visual_security, R.string.visual_security_detail),
    BACKUPS(R.string.visual_backups, R.string.visual_backups_detail),
    MAINTENANCE(R.string.visual_maintenance, R.string.visual_maintenance_detail),
    ABOUT(R.string.visual_about, R.string.visual_about_detail)
}

@Composable
internal fun SettingsOverview(onSelect: (SettingsSection) -> Unit, onInfo: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        AppScreenHeader(stringResource(R.string.settings), onInfo = onInfo)
        LazyColumn(Modifier.fillMaxSize().testTag("settings-overview"),
            contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text(stringResource(R.string.visual_usage), style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                SettingsGroup(listOf(SettingsSection.REFERENCES, SettingsSection.PLANNING,
                    SettingsSection.VALUE_DATES, SettingsSection.DISPLAY), onSelect)
            }
            item {
                Text(stringResource(R.string.visual_vault), style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                SettingsGroup(listOf(SettingsSection.SECURITY, SettingsSection.BACKUPS, SettingsSection.MAINTENANCE), onSelect)
            }
            item { SettingsGroup(listOf(SettingsSection.ABOUT), onSelect) }
            item {
                Text(stringResource(R.string.visual_version, BuildConfig.VERSION_NAME),
                    Modifier.fillMaxWidth().padding(8.dp), style = MaterialTheme.typography.bodySmall,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    }
}

@Composable
private fun SettingsGroup(sections: List<SettingsSection>, onSelect: (SettingsSection) -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        color = MaterialTheme.colorScheme.surface) {
        Column {
            sections.forEachIndexed { index, section ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(Modifier.fillMaxWidth().heightIn(min = 64.dp)
                    .testTag("settings-section-$section").clickable { onSelect(section) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(8.dp), color = AppPalette.Sage) {
                        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) { AppSectionIcon(section) }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(section.titleRes), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(section.detailRes), style = MaterialTheme.typography.bodySmall)
                    }
                    Icon(painterResource(R.drawable.ic_ui_chevron), null, Modifier.size(20.dp))
                }
            }
        }
    }
}
