package org.matirelire.android

import android.app.DatePickerDialog
import android.view.WindowManager
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import java.time.LocalDate
import java.time.DayOfWeek
import java.time.format.TextStyle
import androidx.compose.ui.platform.LocalConfiguration

@Composable
internal fun ValueDateSettingsButton(model: DemoViewModel) {
    var open by referenceMemory(model,"value-settings-open") { false }
    AppOutlinedButton(onClick={open=true},modifier=Modifier.testTag("value-settings-open")) { Text(stringResource(R.string.value_rules)) }
    if(open) ValueDateSettingsDialog(model) { open=false }
}

@Composable
internal fun ValueDateSettingsDialog(model: DemoViewModel, close: () -> Unit) {
    var payment by referenceMemory(model,"value-settings-payment") { model.payments.firstOrNull().orEmpty() }
    var income by referenceMemory(model,"value-settings-income") { false }
    var info by remember { mutableStateOf(false) }
    val settings=model.valueDateSettings
    val rule=settings.rules.firstOrNull { it.payment==payment && it.income==income }
    fun save(next: ValueDateRule?) {
        model.setValueDateSettings(settings.copy(rules=settings.rules.filterNot { it.payment==payment && it.income==income } + listOfNotNull(next)))
    }
    val context=LocalContext.current
    val configuration=LocalConfiguration.current
    val locale=configuration.locales[0]
    val contentHeight=(configuration.screenHeightDp-180).coerceIn(96,480).dp
    var picker by remember { mutableStateOf<DatePickerDialog?>(null) }
    DisposableEffect(Unit) { onDispose { picker?.dismiss() } }
    if(info) AlertDialog(onDismissRequest={info=false},title={Text(stringResource(R.string.value_rules))},
        text={Text(stringResource(R.string.value_info),modifier=Modifier.heightIn(max=contentHeight).verticalScroll(rememberScrollState()))},confirmButton={TextButton(onClick={info=false}) { Text(stringResource(R.string.upcoming_close)) }},
        properties=DialogProperties(securePolicy=SecureFlagPolicy.SecureOn))
    AlertDialog(onDismissRequest=close,title={Text(stringResource(R.string.value_rules))},
        text={ Column(Modifier.fillMaxWidth().heightIn(max=contentHeight).verticalScroll(rememberScrollState()).testTag("value-settings-scroll"),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            TextButton(onClick={info=true}) { Text(stringResource(R.string.value_information)) }
            var expanded by remember { mutableStateOf(false) }
            Box {
                AppOutlinedButton(onClick={expanded=true},modifier=Modifier.testTag("value-payment")) { Text(payment) }
                DropdownMenu(expanded=expanded,onDismissRequest={expanded=false}) {
                    model.payments.forEach { name -> DropdownMenuItem(text={Text(name)},onClick={payment=name;expanded=false}) }
                }
            }
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                FilterChip(selected=!income,onClick={income=false},label={Text(stringResource(R.string.expense))})
                FilterChip(selected=income,onClick={income=true},label={Text(stringResource(R.string.income))})
            }
            Row {
                Switch(checked=rule!=null,onCheckedChange={save(if(it) ValueDateRule(payment,income,0) else null)},enabled=payment in model.payments,modifier=Modifier.testTag("value-rule-enabled"))
                Text(stringResource(R.string.value_enabled),modifier=Modifier.padding(12.dp))
            }
            if(rule!=null) {
                Text(stringResource(R.string.value_delay,rule.days))
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    AppOutlinedButton(onClick={save(rule.copy(days=rule.days-1))},enabled=rule.days > -365,modifier=Modifier.testTag("value-delay-minus")) { Text("−") }
                    AppOutlinedButton(onClick={save(rule.copy(days=rule.days+1))},enabled=rule.days < 365,modifier=Modifier.testTag("value-delay-plus")) { Text("+") }
                }
                Row {
                    Checkbox(checked=rule.workingDays,onCheckedChange={save(rule.copy(workingDays=it))})
                    Text(stringResource(R.string.value_working),modifier=Modifier.padding(top=12.dp))
                }
            }
            Text(stringResource(R.string.value_closed_weekdays),style=MaterialTheme.typography.titleSmall)
            DayOfWeek.entries.forEach { day ->
                Row {
                    Checkbox(checked=day.value in settings.closedWeekdays,onCheckedChange={checked ->
                        val next=if(checked) settings.closedWeekdays+day.value else settings.closedWeekdays-day.value
                        if(next.size<=6) model.setValueDateSettings(settings.copy(closedWeekdays=next))
                    },enabled=day.value in settings.closedWeekdays || settings.closedWeekdays.size<6)
                    Text(day.getDisplayName(TextStyle.FULL,locale),modifier=Modifier.padding(top=12.dp))
                }
            }
            Text(stringResource(R.string.value_closed_dates),style=MaterialTheme.typography.titleSmall)
            settings.closedDates.sorted().forEach { date ->
                Row {
                    Text(OperationDates.display(date,locale),modifier=Modifier.weight(1f).padding(top=12.dp))
                    TextButton(onClick={model.setValueDateSettings(settings.copy(closedDates=settings.closedDates-date))}) { Text(stringResource(R.string.delete_action)) }
                }
            }
            val pickerTitle=stringResource(R.string.value_closed_dates)
            AppOutlinedButton(onClick={
                val today=LocalDate.now()
                picker?.dismiss()
                picker=DatePickerDialog(context,{_,y,m,d ->
                    val latest=model.valueDateSettings
                    model.setValueDateSettings(latest.copy(closedDates=latest.closedDates+LocalDate.of(y,m+1,d).toString()))
                },today.year,today.monthValue-1,today.dayOfMonth).apply { setTitle(pickerTitle);show();window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE) }
            },enabled=settings.closedDates.size<1000,modifier=Modifier.testTag("value-add-closed-date")) { Text(stringResource(R.string.value_add_date)) }
        } },confirmButton={TextButton(onClick=close,modifier=Modifier.testTag("value-settings-close")) { Text(stringResource(R.string.upcoming_close)) }},
        properties=DialogProperties(securePolicy=SecureFlagPolicy.SecureOn))
}
