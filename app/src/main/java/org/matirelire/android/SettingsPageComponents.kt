package org.matirelire.android

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** Navigation stays in the unlocked ViewModel, never in an Android saved-state Bundle. */
internal enum class SettingsDetail {
    CATEGORIES, PAYMENTS, CURRENCIES, CHEQUEBOOKS, CATEGORY_CREATE, PAYMENT_CREATE,
    SERIES, ALERT_THRESHOLDS, VALUE_CALENDAR, VALUE_EXCLUSIONS,
    BACKUP_CONFIGURATION, RESTORE, EXPORT_READ, RELEASE_NOTES, LICENSES, MAINTENANCE_PREPARE
}

@Composable
internal fun SettingsBody(tag: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).testTag(tag).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
}

@Composable
internal fun SettingsGroup(title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (title != null) Text(title, style = MaterialTheme.typography.labelLarge)
        Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            color = MaterialTheme.colorScheme.surface) {
            Column(content = content)
        }
    }
}

@Composable
internal fun SettingsValueRow(label: String, value: String? = null, modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {}) {
    Column {
        Row(modifier.fillMaxWidth().heightIn(min = 68.dp).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.titleSmall)
                if (!value.isNullOrEmpty()) Text(value, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            trailing()
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
internal fun SettingsLinkRow(label: String, value: String? = null, tag: String,
    enabled: Boolean = true, onClick: () -> Unit) {
    SettingsValueRow(label, value, Modifier.testTag(tag).clickable(enabled = enabled, role = Role.Button, onClick = onClick)) {
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ic_ui_chevron), null, Modifier.size(20.dp))
        }
    }
}

@Composable
internal fun SettingsSwitchRow(label: String, checked: Boolean, tag: String, value: String? = null,
    enabled: Boolean = true, onCheckedChange: (Boolean) -> Unit) {
    SettingsValueRow(label, value, Modifier.testTag(tag).toggleable(checked, enabled = enabled,
        role = Role.Switch, onValueChange = onCheckedChange)) {
        Switch(checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
internal fun SettingsRadioRow(label: String, selected: Boolean, tag: String, enabled: Boolean = true, onClick: () -> Unit) {
    SettingsValueRow(label, modifier = Modifier.testTag(tag).selectable(selected, enabled = enabled,
        role = Role.RadioButton, onClick = onClick)) {
        RadioButton(selected, onClick = null, enabled = enabled)
    }
}
