package org.matirelire.android

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.DialogInterface
import android.view.WindowManager
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Optional, memory-only editor state; financial values belong to the encrypted draft. */
@Composable
internal fun EntryBankFields(model: DemoViewModel, draft: EntryDraft) {
    var open by referenceMemory(model,"bank-fields-${draft.editingId ?: "new"}-open") { draft.bank != BankDetails() }
    val context=LocalContext.current
    val locale=LocalConfiguration.current.locales[0]
    val timeLabel=stringResource(R.string.bank_time)
    val valueLabel=stringResource(R.string.bank_value_date)
    val clear=stringResource(R.string.bank_clear)
    var timePicker by remember { mutableStateOf<TimePickerDialog?>(null) }
    var datePicker by remember { mutableStateOf<DatePickerDialog?>(null) }
    DisposableEffect(Unit) { onDispose { timePicker?.dismiss();datePicker?.dismiss() } }
    OutlinedButton(onClick={open=!open},modifier=Modifier.testTag("bank-fields-toggle")) { Text(stringResource(R.string.bank_fields)+if(open) " ▴" else " ▾") }
    if(open) Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        EntryCompactSelector(timeLabel,draft.bank.time.takeIf { it.isNotEmpty() }?.let {
            runCatching { LocalTime.parse(it).format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)) }.getOrDefault(it)
        }.orEmpty(),{
            val selected=draft.bank.time.takeIf { it.isNotBlank() }?.let { runCatching { LocalTime.parse(it) }.getOrNull() } ?: LocalTime.now()
            timePicker?.dismiss()
            timePicker=TimePickerDialog(context,{_,hour,minute->
                model.updateDraft(draft.copy(bank=draft.bank.copy(time=LocalTime.of(hour,minute).format(DateTimeFormatter.ofPattern("HH:mm")))))
            },selected.hour,selected.minute,android.text.format.DateFormat.is24HourFormat(context)).apply {
                setTitle(timeLabel)
                setButton(DialogInterface.BUTTON_NEUTRAL,clear) { _,_-> model.updateDraft(draft.copy(bank=draft.bank.copy(time=""))) }
                show();window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        },Modifier.fillMaxWidth().testTag("bank-time"))
        EntryCompactSelector(valueLabel,draft.bank.valueDate.takeIf { it.isNotEmpty() }?.let { OperationDates.display(it,locale) }.orEmpty(),{
            val selected=OperationDates.parse(draft.bank.valueDate) ?: OperationDates.parse(draft.date) ?: LocalDate.now()
            datePicker?.dismiss()
            datePicker=DatePickerDialog(context,{_,year,month,day->
                model.updateDraft(draft.copy(bank=draft.bank.copy(valueDate=LocalDate.of(year,month+1,day).toString())))
            },selected.year,selected.monthValue-1,selected.dayOfMonth).apply {
                setTitle(valueLabel)
                setButton(DialogInterface.BUTTON_NEUTRAL,clear) { _,_-> model.updateDraft(draft.copy(bank=draft.bank.copy(valueDate=""))) }
                show();window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        },Modifier.fillMaxWidth().testTag("bank-value-date"))
        PinnedLabelField(draft.bank.chequeNumber,{model.updateDraft(draft.copy(bank=draft.bank.copy(chequeNumber=it)))},stringResource(R.string.bank_cheque_number),
            Modifier.fillMaxWidth().testTag("bank-cheque-number"),maxLength=40)
        PinnedLabelField(draft.bank.statementNumber,{model.updateDraft(draft.copy(bank=draft.bank.copy(statementNumber=it)))},stringResource(R.string.bank_statement_number),
            Modifier.fillMaxWidth().testTag("bank-statement-number"),maxLength=40)
    }
}
