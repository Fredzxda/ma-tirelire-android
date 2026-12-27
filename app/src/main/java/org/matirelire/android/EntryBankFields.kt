package org.matirelire.android

import android.app.DatePickerDialog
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

/** Optional, memory-only editor state; financial values belong to the encrypted draft. */
@Composable
internal fun EntryBankFields(model: DemoViewModel, draft: EntryDraft) {
    val edited = model.transactions.firstOrNull { it.id == draft.editingId }
    if (edited?.cleared == true && !model.isArchived(edited.account)) {
        TextButton(onClick = { if (model.transactions.any { it.id == edited.id && it.cleared }) model.toggleCleared(edited.id) }, modifier = Modifier.testTag("entry-unclear")) {
            Text(stringResource(R.string.reminder_unclear))
        }
    }
    var open by referenceMemory(model,"bank-fields-${draft.editingId ?: "new"}-open-${isChequePayment(draft.payment)}") { draft.bank.chequebookId != null || draft.bank.valueDate.isNotEmpty() || (isChequePayment(draft.payment) && draft.bank.chequeNumber.isNotEmpty()) }
    val context=LocalContext.current
    val locale=LocalConfiguration.current.locales[0]
    val valueLabel=stringResource(R.string.bank_value_date)
    val clear=stringResource(R.string.bank_clear)
    var datePicker by remember { mutableStateOf<DatePickerDialog?>(null) }
    DisposableEffect(Unit) { onDispose { datePicker?.dismiss() } }
    AppOutlinedButton(onClick={open=!open},modifier=Modifier.testTag("bank-fields-toggle")) { Text(stringResource(R.string.bank_fields)+if(open) " ▴" else " ▾") }
    if(open) Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp)) {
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
        ValueDates.propose(draft, model.valueDateSettings)?.let { proposed ->
            TextButton(onClick={model.acceptValueDateProposal()},modifier=Modifier.testTag("value-date-proposal")) {
                Text(stringResource(R.string.value_apply,OperationDates.display(proposed,locale)))
            }
        }
        if (isChequePayment(draft.payment)) EntryChequebook(model,draft)
        if (isChequePayment(draft.payment)) PinnedLabelField(draft.bank.chequeNumber,{model.updateDraft(draft.copy(bank=draft.bank.copy(chequeNumber=it)))},stringResource(R.string.bank_cheque_number),
            Modifier.fillMaxWidth().testTag("bank-cheque-number"),maxLength=40)

    }
    if(model.chequeProblem) Text(stringResource(R.string.books_number_invalid),color=MaterialTheme.colorScheme.error)
}
