package org.matirelire.android

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.matirelire.android.domain.Money
import java.time.*
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle

@Composable
internal fun SettingsPlanningPage(model: DemoViewModel, vault: VaultController, onNavigate: (SettingsDetail) -> Unit) {
    val context = LocalContext.current
    var revision by remember { mutableIntStateOf(0) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { revision++; vault.refreshAlerts() }
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) { revision++; vault.refreshAlerts() }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    val available = remember(revision) { ReminderDelivery.available(context) }
    SettingsPlanningContent(model, available, !vault.busy, vault.alertScheduleProblem, {
        ReminderDelivery.channel(context)
        if (Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        else context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
    }, {
        context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
    }, vault::postTestReminder, onNavigate)
}

@Composable
internal fun SettingsPlanningContent(model: DemoViewModel, available: Boolean, enabled: Boolean,
    scheduleFailed: Boolean, permission: () -> Unit, systemSettings: () -> Unit, test: () -> Unit,
    onNavigate: (SettingsDetail) -> Unit) {
    val settings = model.alertSettings
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    var picker by remember { mutableStateOf<TimePickerDialog?>(null) }
    DisposableEffect(Unit) { onDispose { picker?.dismiss() } }
    SettingsBody("settings-planning-body") {
        SettingsGroup(stringResource(R.string.anticipation_title)) {
            UsageChoice(stringResource(R.string.settings_generate), model.anticipation, Anticipation.entries,
                { stringResource(when(it) {
                    Anticipation.DUE -> R.string.anticipation_due
                    Anticipation.MONTH_END -> R.string.anticipation_month_end
                    Anticipation.DAYS_15 -> R.string.anticipation_15
                    Anticipation.DAYS_30 -> R.string.anticipation_30
                }) }, "settings-anticipation", enabled) { model.setAnticipation(it) }
            SettingsLinkRow(stringResource(R.string.repeat_manage), tag = "settings-series", enabled = enabled) { onNavigate(SettingsDetail.SERIES) }
        }
        if (model.recurrenceBlocked) Text(stringResource(R.string.repeat_blocked), color = MaterialTheme.colorScheme.error)
        SettingsGroup(stringResource(R.string.alert_title)) {
            SettingsSwitchRow(stringResource(R.string.alert_enabled), settings.enabled, "alerts-enabled", enabled = enabled) {
                model.setAlertSettings(settings.copy(enabled = it))
                if (it && !available) permission()
            }
            SettingsSwitchRow(stringResource(R.string.alert_recurring), settings.recurring, "alerts-recurring", enabled = enabled) {
                model.setAlertSettings(settings.copy(recurring = it))
            }
            SettingsSwitchRow(stringResource(R.string.alert_operations), settings.operations, "alerts-operations", enabled = enabled) {
                model.setAlertSettings(settings.copy(operations = it))
            }
            UsageChoice(stringResource(R.string.settings_lead), settings.leadDays, listOf(0,1,3,7,14,30),
                { stringResource(R.string.alert_lead, it) }, "alerts-days", enabled) { model.setAlertSettings(settings.copy(leadDays = it)) }
            SettingsLinkRow(stringResource(R.string.settings_time),
                LocalTime.of(settings.hour, settings.minute).format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)),
                "alerts-time", enabled) {
                picker = TimePickerDialog(context, { _, h, m -> model.setAlertSettings(model.alertSettings.copy(hour = h, minute = m)) },
                    settings.hour, settings.minute, android.text.format.DateFormat.is24HourFormat(context)).apply {
                    show(); window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }
            SettingsLinkRow(stringResource(R.string.alert_threshold), tag = "settings-thresholds", enabled = enabled) { onNavigate(SettingsDetail.ALERT_THRESHOLDS) }
            SettingsLinkRow(stringResource(R.string.alert_android_settings),
                stringResource(if (available && !scheduleFailed) R.string.alert_delivery_enabled else R.string.alert_delivery_disabled),
                "settings-notifications", enabled) { if (available) systemSettings() else permission() }
        }
        AppOutlinedButton(onClick = test, enabled = enabled && settings.enabled && available,
            modifier = Modifier.testTag("alerts-test")) { Text(stringResource(R.string.alert_test)) }
    }
}

@Composable
internal fun SettingsThresholdsPage(model: DemoViewModel, enabled: Boolean = true) {
    val locale = LocalConfiguration.current.locales[0]
    var selected by referenceMemory(model, "settings-threshold-account") { model.activeAccountIndices().firstOrNull() ?: 0 }
    var threshold by referenceMemory(model, "settings-threshold-input-$selected") {
        model.alertSettings.thresholds[selected].orEmpty().replace('.', java.text.DecimalFormatSymbols.getInstance(locale).decimalSeparator)
    }
    var failed by referenceMemory(model, "settings-threshold-error-$selected") { false }
    SettingsBody("settings-thresholds-body") {
        UsageChoice(stringResource(R.string.accounts), selected, model.activeAccountIndices(),
            { model.accountNames.getOrNull(it).orEmpty() }, "alerts-account", enabled) { selected = it }
        if (selected in model.openings.indices && !model.isArchived(selected)) {
            PinnedLabelField(threshold, { threshold = it; failed = false },
                stringResource(R.string.alert_threshold_value, model.currencyCode(selected)),
                Modifier.fillMaxWidth().testTag("alerts-threshold"), readOnly = !enabled,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), maxLength = 30)
            if (failed) Text(stringResource(R.string.alert_invalid_threshold), color = MaterialTheme.colorScheme.error)
            AppButton(onClick = {
                val parsed = Money.parseOpening(threshold, locale, model.currencyDigits(selected))
                failed = parsed == null || !model.setAlertSettings(model.alertSettings.copy(
                    thresholds = model.alertSettings.thresholds + (selected to parsed.stripTrailingZeros().toPlainString())))
            }, enabled = enabled, modifier = Modifier.testTag("alerts-threshold-save")) { Text(stringResource(R.string.save)) }
            AppOutlinedButton(onClick = {
                model.setAlertSettings(model.alertSettings.copy(thresholds = model.alertSettings.thresholds - selected))
                threshold = ""; failed = false
            }, enabled = enabled, modifier = Modifier.testTag("alerts-threshold-clear")) { Text(stringResource(R.string.alert_remove_threshold)) }
        }
    }
}

@Composable
internal fun SettingsValueDatesPage(model: DemoViewModel, onNavigate: (SettingsDetail) -> Unit, enabled: Boolean = true) {
    var payment by referenceMemory(model, "value-settings-payment") { model.payments.firstOrNull().orEmpty() }
    var income by referenceMemory(model, "value-settings-income") { false }
    val settings = model.valueDateSettings
    val rule = settings.rules.firstOrNull { it.payment == payment && it.income == income }
    fun save(next: ValueDateRule?) {
        val latest = model.valueDateSettings
        model.setValueDateSettings(latest.copy(rules = latest.rules.filterNot { it.payment == payment && it.income == income } + listOfNotNull(next)))
    }
    SettingsBody("settings-value-dates-body") {
        SettingsGroup(stringResource(R.string.value_rules)) {
            UsageChoice(stringResource(R.string.payment), payment, model.payments.toList(), { it }, "value-payment", enabled) { payment = it }
            AppSegments(listOf(false, true), income, { stringResource(if (it) R.string.income else R.string.expense) },
                "settings-value-direction", enabled = { enabled }) { income = it }
            SettingsSwitchRow(stringResource(R.string.value_enabled), rule != null, "value-rule-enabled",
                enabled = enabled && payment in model.payments) { save(if (it) ValueDateRule(payment, income, 0) else null) }
            if (rule != null) {
                SettingsValueRow(stringResource(R.string.settings_delay), stringResource(R.string.value_delay, rule.days))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppOutlinedButton(onClick = { save(rule.copy(days = rule.days - 1)) }, enabled = enabled && rule.days > -365,
                        modifier = Modifier.testTag("value-delay-minus")) { Text("−") }
                    AppOutlinedButton(onClick = { save(rule.copy(days = rule.days + 1)) }, enabled = enabled && rule.days < 365,
                        modifier = Modifier.testTag("value-delay-plus")) { Text("+") }
                }
                SettingsSwitchRow(stringResource(R.string.value_working), rule.workingDays, "settings-value-working", enabled = enabled) { save(rule.copy(workingDays = it)) }
            }
            SettingsLinkRow(stringResource(R.string.value_closed_weekdays), settings.closedWeekdays.size.toString(),
                "settings-value-calendar", enabled) { onNavigate(SettingsDetail.VALUE_CALENDAR) }
            SettingsLinkRow(stringResource(R.string.value_closed_dates), settings.closedDates.size.toString(),
                "settings-value-exclusions", enabled) { onNavigate(SettingsDetail.VALUE_EXCLUSIONS) }
        }
    }
}

@Composable
internal fun SettingsValueCalendarPage(model: DemoViewModel, enabled: Boolean = true) {
    val locale = LocalConfiguration.current.locales[0]
    SettingsBody("settings-calendar-body") {
        SettingsGroup {
            DayOfWeek.entries.forEach { day ->
                val settings = model.valueDateSettings
                SettingsSwitchRow(day.getDisplayName(TextStyle.FULL, locale), day.value in settings.closedWeekdays,
                    "settings-closed-day-${day.value}", enabled = enabled && (day.value in settings.closedWeekdays || settings.closedWeekdays.size < 6)) { checked ->
                    val latest = model.valueDateSettings
                    val days = if (checked) latest.closedWeekdays + day.value else latest.closedWeekdays - day.value
                    if (days.size <= 6) model.setValueDateSettings(latest.copy(closedWeekdays = days))
                }
            }
        }
    }
}

@Composable
internal fun SettingsValueExclusionsPage(model: DemoViewModel, enabled: Boolean = true) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    var picker by remember { mutableStateOf<DatePickerDialog?>(null) }
    DisposableEffect(Unit) { onDispose { picker?.dismiss() } }
    SettingsBody("settings-exclusions-body") {
        AppOutlinedButton(onClick = {
            val today = LocalDate.now()
            picker = DatePickerDialog(context, { _, y, m, d ->
                val latest = model.valueDateSettings
                model.setValueDateSettings(latest.copy(closedDates = latest.closedDates + LocalDate.of(y,m+1,d).toString()))
            }, today.year, today.monthValue-1, today.dayOfMonth).apply { show(); window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE) }
        }, enabled = enabled && model.valueDateSettings.closedDates.size < 1000,
            modifier = Modifier.testTag("value-add-closed-date")) { Text(stringResource(R.string.value_add_date)) }
        model.valueDateSettings.closedDates.sorted().forEachIndexed { index, date ->
            SettingsValueRow(OperationDates.display(date, locale)) {
                TextButton(onClick = {
                    model.setValueDateSettings(model.valueDateSettings.copy(closedDates = model.valueDateSettings.closedDates - date))
                }, enabled = enabled, modifier = Modifier.testTag("settings-delete-date-$index")) { Text(stringResource(R.string.delete_action)) }
            }
        }
    }
}

@Composable
internal fun SettingsDisplayPage(model: DemoViewModel, enabled: Boolean = true) {
    SettingsBody("settings-display-body") {
        SettingsGroup(stringResource(R.string.order_title)) {
            TransactionOrder.entries.forEach { order ->
                SettingsRadioRow(stringResource(orderResource(order)), model.transactionOrder == order,
                    "settings-order-$order", enabled) { model.setTransactionOrder(order) }
            }
        }
        SettingsGroup {
            SettingsSwitchRow(stringResource(R.string.icons_show), model.showCategoryIcons, "settings-show-icons",
                enabled = enabled, onCheckedChange = model::setShowCategoryIcons)
        }
    }
}

@Composable
private fun <T> UsageChoice(label: String, value: T, values: List<T>, text: @Composable (T) -> String,
    tag: String, enabled: Boolean, change: (T) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        SettingsLinkRow(label, text(value), tag, enabled) { expanded = true }
        DropdownMenu(expanded, { expanded = false }) {
            values.forEachIndexed { index, choice ->
                DropdownMenuItem(text = { Text(text(choice)) }, onClick = { change(choice); expanded = false },
                    modifier = Modifier.testTag("$tag-choice-$index"))
            }
        }
    }
}
