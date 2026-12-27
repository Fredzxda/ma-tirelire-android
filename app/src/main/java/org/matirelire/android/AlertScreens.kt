package org.matirelire.android

import android.Manifest
import android.app.TimePickerDialog
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import org.matirelire.android.domain.Money
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable internal fun NotificationReminders(model: DemoViewModel, links: List<ReminderLink>?, close: () -> Unit, openEntry: () -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val height = (LocalConfiguration.current.screenHeightDp - 48).coerceIn(100, 650).dp
    val data = model.exportData()
    val visible = visibleReminderLinks(links.orEmpty(), data)
    var failed by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = close, properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn, usePlatformDefaultWidth = false)) {
        Surface(Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(12.dp), shape = MaterialTheme.shapes.large) {
            LazyColumn(Modifier.heightIn(max = height).testTag("notification-reminders"), contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item { Text(stringResource(R.string.reminder_notification_title), style = MaterialTheme.typography.titleLarge) }
                if (links == null) item { Text(stringResource(R.string.reminder_unavailable)) }
                else if (visible.isEmpty()) item { Text(stringResource(R.string.reminder_nothing_to_do)) }
                if (model.draft != null || model.accountDraft != null || model.reconciliation != null) item {
                    Text(stringResource(R.string.reminder_draft_busy))
                    TextButton(onClick = openEntry) { Text(stringResource(R.string.reminder_resume_entry)) }
                }
                if (failed && visible.isNotEmpty()) item { Text(stringResource(R.string.reminder_cannot_open), color = MaterialTheme.colorScheme.error) }
                itemsIndexed(visible) { index, link ->
                    val row = link.row(data)
                    val rule = data.rules.firstOrNull { it.id == link.series && it.active }
                    val projected = !link.unavailable && row == null && link.id == null && rule != null && link.occurrence != null &&
                        link.occurrence >= rule.next && rule.copy(next = link.occurrence).nextDate() != null
                    val account = link.account?.takeIf { !link.unavailable && data.accountNames.getOrNull(it) == link.accountName && it !in data.archivedAccounts }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(row?.let { OperationDates.display(it.date, locale) + " · " + it.description }
                            ?: if (projected) OperationDates.display(rule!!.dateAt(link.occurrence!!).toString(), locale) + " · " + rule.description
                            else link.accountName ?: stringResource(R.string.reminder_item, index + 1))
                        when {
                            account != null -> {
                                Text(stringResource(if (account in AlertPlanner.summary(data, LocalDate.now()).lowAccounts) R.string.alert_account_low else R.string.reminder_account_resolved, data.accountNames[account]))
                                TextButton(onClick = { model.account.intValue = account; model.destination.intValue = 1; close() }) { Text(stringResource(R.string.transactions)) }
                            }
                            row == null && !projected -> Text(stringResource(R.string.reminder_deleted))
                            row != null && link.treated(row) -> Text(stringResource(R.string.reminder_treated))
                            else -> {
                                TextButton(onClick = {
                                    if (model.openReminder(link, locale)) openEntry()
                                    else if (!link.isClearingReminder || link.row(model.exportData())?.cleared != true) failed = true
                                }, enabled = model.draft == null && model.accountDraft == null && model.reconciliation == null,
                                    modifier = Modifier.testTag("reminder-open-$index")) { Text(stringResource(R.string.reminder_open_operation)) }
                                if (row != null && !row.cleared && !model.isArchived(row.account)) TextButton(onClick = { model.clearReminder(link) },
                                    modifier = Modifier.testTag("reminder-clear-$index")) { Text(stringResource(R.string.reminder_clear)) }
                            }
                        }
                        HorizontalDivider()
                    }
                }
                item { TextButton(onClick = close, modifier = Modifier.testTag("notification-reminders-close")) { Text(stringResource(R.string.alert_close)) } }
            }
        }
    }
}

@Composable internal fun AlertsButton(model: DemoViewModel, vault: VaultController) {
    var open by referenceMemory(model,"alerts-open") { false }
    val context=LocalContext.current
    var permissionRevision by remember { mutableIntStateOf(0) }
    val launcher=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { permissionRevision++;vault.refreshAlerts() }
    fun systemSettings() { context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,context.packageName)) }
    fun permission() {
        ReminderDelivery.channel(context)
        if(Build.VERSION.SDK_INT >= 33) launcher.launch(Manifest.permission.POST_NOTIFICATIONS) else systemSettings()
    }
    AppOutlinedButton(onClick={open=true},modifier=Modifier.testTag("alerts-open")) { Text(stringResource(R.string.alert_title)) }
    if(open) {
        // Observe permission changes after the Android dialog or a trip to system settings.
        val owner=androidx.lifecycle.compose.LocalLifecycleOwner.current
        DisposableEffect(owner) {
            val observer=androidx.lifecycle.LifecycleEventObserver { _,event -> if(event==androidx.lifecycle.Lifecycle.Event.ON_RESUME) { permissionRevision++;vault.refreshAlerts() } }
            owner.lifecycle.addObserver(observer);onDispose { owner.lifecycle.removeObserver(observer) }
        }
        val available=remember(permissionRevision) { ReminderDelivery.available(context) }
        AlertsDialog(model,available,::permission,::systemSettings,vault::postTestReminder,vault.alertScheduleProblem) {open=false}
    }
}

@Composable internal fun AlertsDialog(model: DemoViewModel, available: Boolean, requestPermission: () -> Unit,
    systemSettings: () -> Unit, testNotification: () -> Unit, scheduleFailed: Boolean = false, close: () -> Unit) {
    val context=LocalContext.current
    val config=LocalConfiguration.current
    val locale=config.locales[0]
    val height=(config.screenHeightDp-64).coerceIn(100,650).dp
    var info by remember { mutableStateOf(false) }
    var accountsMenu by remember { mutableStateOf(false) }
    var daysMenu by remember { mutableStateOf(false) }
    var selected by referenceMemory(model,"alerts-account") { model.activeAccountIndices().firstOrNull() ?: 0 }
    var threshold by referenceMemory(model,"alerts-threshold-$selected") { model.alertSettings.thresholds[selected].orEmpty().replace('.',java.text.DecimalFormatSymbols.getInstance(locale).decimalSeparator) }
    var thresholdError by referenceMemory(model,"alerts-error-$selected") { false }
    var timePicker by remember { mutableStateOf<TimePickerDialog?>(null) }
    DisposableEffect(Unit) { onDispose {timePicker?.dismiss()} }
    val settings=model.alertSettings
    val data=model.exportData()
    val today=LocalDate.now()
    val summary=remember(data,today) {AlertPlanner.summary(data,today)}
    if(info) AlertDialog(onDismissRequest={info=false},title={Text(stringResource(R.string.alert_title))},
        text={Text(stringResource(R.string.alert_info),modifier=Modifier.heightIn(max=height).verticalScroll(rememberScrollState()))},
        confirmButton={TextButton(onClick={info=false}){Text(stringResource(R.string.alert_close))}},
        properties=DialogProperties(securePolicy=SecureFlagPolicy.SecureOn))
    Dialog(onDismissRequest=close,properties=DialogProperties(securePolicy=SecureFlagPolicy.SecureOn,usePlatformDefaultWidth=false)) {
        Surface(Modifier.widthIn(max=720.dp).fillMaxWidth().padding(12.dp),shape=MaterialTheme.shapes.large) {
            Column(Modifier.heightIn(max=height).verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.alert_title),style=MaterialTheme.typography.titleMedium)
                TextButton(onClick={info=true}) {Text(stringResource(R.string.alert_information))}
                Row {
                    Switch(settings.enabled,onCheckedChange={ value ->
                        model.setAlertSettings(settings.copy(enabled=value))
                        if(value && !available) requestPermission()
                    },modifier=Modifier.testTag("alerts-enabled"))
                    Text(stringResource(R.string.alert_enabled),modifier=Modifier.padding(12.dp))
                }
                if(settings.enabled) {
                    Text(stringResource(if(available && !scheduleFailed) R.string.alert_delivery_enabled else R.string.alert_delivery_disabled))
                    if(!available) TextButton(onClick=requestPermission) {Text(stringResource(R.string.alert_permission))}
                    TextButton(onClick=systemSettings) {Text(stringResource(R.string.alert_android_settings))}
                }
                Row {Switch(settings.recurring,onCheckedChange={model.setAlertSettings(settings.copy(recurring=it))},modifier=Modifier.testTag("alerts-recurring"));Text(stringResource(R.string.alert_recurring),Modifier.padding(12.dp))}
                Row {Switch(settings.operations,onCheckedChange={model.setAlertSettings(settings.copy(operations=it))},modifier=Modifier.testTag("alerts-operations"));Text(stringResource(R.string.alert_operations),Modifier.padding(12.dp))}
                Box {
                    AppOutlinedButton(onClick={daysMenu=true},modifier=Modifier.testTag("alerts-days")) {Text(stringResource(R.string.alert_lead,settings.leadDays))}
                    DropdownMenu(expanded=daysMenu,onDismissRequest={daysMenu=false}) {
                        listOf(0,1,3,7,14,30).forEach { days -> DropdownMenuItem(text={Text(stringResource(R.string.alert_lead,days))},onClick={model.setAlertSettings(settings.copy(leadDays=days));daysMenu=false},modifier=Modifier.testTag("alerts-days-$days")) }
                    }
                }
                AppOutlinedButton(onClick={
                    timePicker=TimePickerDialog(context,{_,hour,minute -> model.setAlertSettings(model.alertSettings.copy(hour=hour,minute=minute))},settings.hour,settings.minute,android.text.format.DateFormat.is24HourFormat(context)).apply {
                        setOnDismissListener {timePicker=null};show();window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                },modifier=Modifier.testTag("alerts-time")) {Text(stringResource(R.string.alert_time,LocalTime.of(settings.hour,settings.minute).format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale))))}
                HorizontalDivider()
                Text(stringResource(R.string.alert_threshold),style=MaterialTheme.typography.titleSmall)
                Box {
                    AppOutlinedButton(onClick={accountsMenu=true},modifier=Modifier.testTag("alerts-account")) {Text(model.accountNames.getOrNull(selected).orEmpty())}
                    DropdownMenu(accountsMenu,onDismissRequest={accountsMenu=false}) {
                        model.activeAccountIndices().forEach { index -> DropdownMenuItem(text={Text(model.accountNames[index])},onClick={selected=index;accountsMenu=false}) }
                    }
                }
                if(selected in model.openings.indices && !model.isArchived(selected)) {
                    OutlinedTextField(threshold,onValueChange={threshold=it;thresholdError=false},label={Text(stringResource(R.string.alert_threshold_value,model.currencyCode(selected)))},
                        isError=thresholdError,modifier=Modifier.fillMaxWidth().testTag("alerts-threshold"))
                    if(thresholdError) Text(stringResource(R.string.alert_invalid_threshold),color=MaterialTheme.colorScheme.error)
                    Row {
                        TextButton(onClick={
                            val parsed=Money.parseOpening(threshold,locale,model.currencyDigits(selected))
                            thresholdError=parsed==null || !model.setAlertSettings(settings.copy(thresholds=settings.thresholds + (selected to parsed.stripTrailingZeros().toPlainString())))
                        },modifier=Modifier.testTag("alerts-threshold-save")) {Text(stringResource(R.string.save))}
                        TextButton(onClick={model.setAlertSettings(settings.copy(thresholds=settings.thresholds-selected));threshold="";thresholdError=false},modifier=Modifier.testTag("alerts-threshold-clear")) {Text(stringResource(R.string.alert_remove_threshold))}
                    }
                }
                Text(stringResource(R.string.alert_to_review,summary.total),style=MaterialTheme.typography.titleSmall)
                summary.lowAccounts.forEach { index -> Text(stringResource(R.string.alert_account_low,model.accountNames.getOrNull(index).orEmpty())) }
                summary.operations.take(50).forEach { row ->
                    TextButton(onClick={close();model.editEntry(row.id,locale)}) {Text(OperationDates.display(row.date,locale)+" · "+row.description)}
                }
                summary.upcoming.take(50).forEach { row -> Text(OperationDates.display(row.date.toString(),locale)+" · "+row.description) }
                if(summary.operations.size>50 || summary.upcoming.size>50) Text(stringResource(R.string.alert_list_limited))
                TextButton(onClick=testNotification,enabled=settings.enabled && available,modifier=Modifier.testTag("alerts-test")) {Text(stringResource(R.string.alert_test))}
                TextButton(onClick=close,modifier=Modifier.testTag("alerts-close")) {Text(stringResource(R.string.alert_close))}
            }
        }
    }
}
