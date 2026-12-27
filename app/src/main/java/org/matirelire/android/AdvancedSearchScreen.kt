package org.matirelire.android

import android.app.DatePickerDialog
import android.view.WindowManager
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import java.time.LocalDate
import java.util.Locale
import org.matirelire.android.domain.Money

internal data class AdvancedSearchDraft(
    val criteria: AdvancedSearch = AdvancedSearch(),
    val amount: String = "",
    val upper: String = "",
    val customDates: Boolean = false,
    val from: String = "",
    val until: String = "",
    val attempted: Boolean = false,
    val amountMode: AmountMatch = criteria.amountMatch,
)

/** Apply a field edit to the latest draft, including edits arriving from the IME. */
internal fun DemoViewModel.updateAdvancedSearchDraft(update: (AdvancedSearchDraft) -> AdvancedSearchDraft) {
    val current = advancedSearchDraft ?: return
    advancedSearchDraft = update(current).copy(attempted = false)
}

internal fun DemoViewModel.beginAdvancedSearch(locale: Locale) {
    val separator = java.text.DecimalFormatSymbols.getInstance(locale).decimalSeparator
    val month = accountPeriod.effectiveMonth(calendarToday)
    advancedSearchDraft = AdvancedSearchDraft(advancedSearch,
        advancedSearch.amount?.toPlainString()?.replace('.', separator).orEmpty(),
        advancedSearch.upperAmount?.toPlainString()?.replace('.', separator).orEmpty(),
        accountPeriod.scope == PeriodScope.RANGE,
        (accountPeriod.from ?: month.atDay(1)).toString(),
        (accountPeriod.until ?: month.atEndOfMonth()).toString())
}

internal fun DemoViewModel.applyAdvancedSearch(locale: Locale): Boolean {
    val draft = advancedSearchDraft ?: return false
    val parsed = runCatching {
        val mode = draft.amountMode
        val amount = if (mode == AmountMatch.ANY) null else
            requireNotNull(Money.parseOpening(draft.amount, locale, currencyDigits(account.intValue)))
        val upper = if (mode != AmountMatch.RANGE) null else
            requireNotNull(Money.parseOpening(draft.upper, locale, currencyDigits(account.intValue)))
        val criteria = draft.criteria.copy(amountMatch = mode, amount = amount, upperAmount = upper,
            cheque = draft.criteria.cheque.trim(), statement = draft.criteria.statement.trim())
        val period = if (draft.customDates) accountPeriod.copy(scope = PeriodScope.RANGE, followsCurrent = false,
            from = LocalDate.parse(draft.from), until = LocalDate.parse(draft.until))
        else if (accountPeriod.scope == PeriodScope.RANGE) AccountPeriod(scope = PeriodScope.ALL) else accountPeriod
        criteria to period
    }.getOrNull()
    if (parsed == null) { advancedSearchDraft = draft.copy(attempted = true); return false }
    advancedSearch = parsed.first; accountPeriod = parsed.second
    advancedSearchDraft = null
    referenceUiStates.keys.removeAll { it.startsWith("advanced-") }
    return true
}

/** One secure, scrollable editor; results always stay in the Operations list. */
@Composable
internal fun AdvancedSearchDialog(model: DemoViewModel) {
    val draft = model.advancedSearchDraft ?: return
    val locale = LocalConfiguration.current.locales[0]
    var info by remember { mutableStateOf(false) }
    fun change(update: (AdvancedSearchDraft) -> AdvancedSearchDraft) = model.updateAdvancedSearchDraft(update)
    fun close() {
        model.advancedSearchDraft = null
        model.referenceUiStates.keys.removeAll { it.startsWith("advanced-") }
    }
    if (info) AlertDialog(onDismissRequest = { info = false },
        title = { Text(stringResource(R.string.advanced_title)) },
        text = { Text(stringResource(R.string.advanced_information), Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = { TextButton(onClick = { info = false }) { Text(stringResource(android.R.string.ok)) } },
        properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn))
    Dialog(onDismissRequest = ::close, properties = DialogProperties(usePlatformDefaultWidth = false,
        securePolicy = SecureFlagPolicy.SecureOn, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(8.dp),
            contentAlignment = Alignment.Center) {
        Surface(Modifier.widthIn(max = 720.dp).fillMaxWidth().fillMaxHeight(),
            shape = MaterialTheme.shapes.large) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp).testTag("advanced-editor"),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.advanced_title), style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = { info = true }) { Text(stringResource(R.string.balance_info)) }
                Row {
                    Checkbox(draft.customDates, { value -> change { it.copy(customDates = value) } },
                        Modifier.testTag("advanced-custom-dates"))
                    Text(stringResource(R.string.advanced_custom_dates), Modifier.padding(top = 12.dp))
                }
                if (draft.customDates) {
                    SearchDateField(R.string.advanced_from, draft.from, "advanced-from") { value -> change { it.copy(from = value) } }
                    SearchDateField(R.string.advanced_until, draft.until, "advanced-until") { value -> change { it.copy(until = value) } }
                }
                SearchEnumField(R.string.advanced_logic, draft.criteria.logic, SearchLogic.entries,
                    { logicLabel(it) }, "advanced-logic") { value -> change { it.copy(criteria = it.criteria.copy(logic = value)) } }
                SearchEnumField(R.string.advanced_amount, draft.amountMode, AmountMatch.entries,
                    { amountLabel(it) }, "advanced-amount-mode") { value ->
                    // Incomplete numeric input stays in the draft; the applied criteria remain valid.
                    change { it.copy(criteria = it.criteria.copy(amountMatch = AmountMatch.ANY,
                        amount = null, upperAmount = null), amountMode = value) }
                }
                if (draft.amountMode != AmountMatch.ANY) {
                    PinnedLabelField(draft.amount, { value -> change { it.copy(amount = value) } },
                        stringResource(R.string.advanced_signed_amount, model.currencyCode(model.account.intValue)),
                        Modifier.fillMaxWidth().testTag("advanced-amount"), maxLength = 18)
                    if (draft.amountMode == AmountMatch.RANGE) PinnedLabelField(draft.upper,
                        { value -> change { it.copy(upper = value) } }, stringResource(R.string.advanced_amount_upper),
                        Modifier.fillMaxWidth().testTag("advanced-upper"), maxLength = 18)
                }
                CategorySelectorField(model, draft.criteria.category, model.categories, "advanced-category",
                    { value -> change { it.copy(criteria = it.criteria.copy(category = value)) } },
                    stringResource(R.string.category), allowNone = true)
                Row {
                    Checkbox(draft.criteria.descendants,
                        { value -> change { it.copy(criteria = it.criteria.copy(descendants = value)) } },
                        Modifier.testTag("advanced-descendants"))
                    Text(stringResource(R.string.advanced_descendants), Modifier.padding(top = 12.dp))
                }
                SearchPaymentField(model, draft.criteria.payment) { value -> change { it.copy(criteria = it.criteria.copy(payment = value)) } }
                PinnedLabelField(draft.criteria.cheque, { value -> change { it.copy(criteria = it.criteria.copy(cheque = value)) } },
                    stringResource(R.string.bank_cheque_number), Modifier.fillMaxWidth().testTag("advanced-cheque"), maxLength = 40)
                PinnedLabelField(draft.criteria.statement, { value -> change { it.copy(criteria = it.criteria.copy(statement = value)) } },
                    stringResource(R.string.advanced_statement), Modifier.fillMaxWidth().testTag("advanced-statement"), maxLength = 40)
                SearchEnumField(R.string.advanced_recurrence, draft.criteria.recurrence, RecurrenceMatch.entries,
                    { recurrenceLabel(it) }, "advanced-recurrence") { value ->
                    change { it.copy(criteria = it.criteria.copy(recurrence = value)) }
                }
                if (draft.attempted) Text(stringResource(R.string.advanced_invalid), color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("advanced-error"))
                TextButton(onClick = {
                    change { AdvancedSearchDraft(from = it.from, until = it.until) }
                }, modifier = Modifier.testTag("advanced-reset")) { Text(stringResource(R.string.advanced_reset)) }
                TextButton(onClick = ::close, modifier = Modifier.testTag("advanced-cancel")) { Text(stringResource(R.string.cancel)) }
                AppButton(onClick = { model.applyAdvancedSearch(locale) }, modifier = Modifier.fillMaxWidth().testTag("advanced-apply")) {
                    Text(stringResource(R.string.advanced_apply))
                }
            }
        }
        }
    }
}

@Composable
internal fun SearchDateField(label: Int, date: String, tag: String, onSelect: (String) -> Unit) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val title = stringResource(label)
    var picker by remember { mutableStateOf<DatePickerDialog?>(null) }
    DisposableEffect(Unit) { onDispose { picker?.dismiss() } }
    EntryCompactSelector(title, OperationDates.display(date, locale), {
        val selected = OperationDates.parse(date) ?: LocalDate.now()
        picker?.dismiss()
        picker = DatePickerDialog(context, { _, y, m, d -> onSelect(LocalDate.of(y, m + 1, d).toString()) },
            selected.year, selected.monthValue - 1, selected.dayOfMonth).apply {
            setTitle(title); show(); window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }, Modifier.fillMaxWidth().testTag(tag))
}

@Composable
private fun <T> SearchEnumField(label: Int, value: T, options: List<T>, resource: (T) -> Int,
    tag: String, select: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        EntryCompactSelector(stringResource(label), stringResource(resource(value)), { open = true },
            Modifier.fillMaxWidth().testTag(tag))
        DropdownMenu(open, { open = false }) {
            options.forEach { option ->
                DropdownMenuItem(text = { Text(stringResource(resource(option))) },
                    onClick = { select(option); open = false }, modifier = Modifier.testTag("$tag-$option"))
            }
        }
    }
}

@Composable
private fun SearchPaymentField(model: DemoViewModel, selected: String, onSelect: (String) -> Unit) {
    var open by referenceMemory(model, "advanced-payment-open") { false }
    var query by referenceMemory(model, "advanced-payment-query") { "" }
    EntryCompactSelector(stringResource(R.string.payment), selected.ifEmpty { stringResource(R.string.advanced_any) },
        { open = true }, Modifier.fillMaxWidth().testTag("advanced-payment"))
    if (open) Dialog(onDismissRequest = { open = false }, properties = DialogProperties(
        usePlatformDefaultWidth = false, securePolicy = SecureFlagPolicy.SecureOn, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(8.dp),
            contentAlignment = Alignment.Center) {
        Surface(Modifier.widthIn(max = 1000.dp).fillMaxWidth().fillMaxHeight(),
            shape = MaterialTheme.shapes.large) {
            val landscape = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
            val actions: @Composable () -> Unit = {
                TextButton(onClick = { onSelect(""); open = false }) { Text(stringResource(R.string.advanced_any)) }
                TextButton(onClick = { open = false }) { Text(stringResource(R.string.cancel)) }
            }
            val search: @Composable () -> Unit = {
                OutlinedTextField(query, { query = it.take(60) }, label = { Text(stringResource(R.string.payment)) },
                    singleLine = true, modifier = Modifier.fillMaxWidth().testTag("advanced-payment-query"))
            }
            val results: @Composable (Modifier) -> Unit = { modifier ->
                LazyColumn(modifier.testTag("advanced-payments")) {
                    itemsIndexed(model.payments.filter { it.contains(query, ignoreCase = true) }) { index, name ->
                        TextButton(onClick = { onSelect(name); open = false }, modifier = Modifier.fillMaxWidth()
                            .testTag("advanced-payment-option-$index")) { Text(name) }
                    }
                }
            }
            if (landscape) Row(Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.width(240.dp).fillMaxHeight().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) { search(); actions() }
                results(Modifier.weight(1f).fillMaxHeight())
            } else Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                search()
                results(Modifier.weight(1f))
                Row { actions() }
            }
        }
        }
    }
}

private fun logicLabel(value: SearchLogic) = when (value) {
    SearchLogic.ALL -> R.string.advanced_all
    SearchLogic.ANY -> R.string.advanced_any_match
    SearchLogic.NONE -> R.string.advanced_none
}
private fun amountLabel(value: AmountMatch) = when (value) {
    AmountMatch.ANY -> R.string.advanced_any
    AmountMatch.EQUAL -> R.string.advanced_equal
    AmountMatch.MINIMUM -> R.string.advanced_minimum
    AmountMatch.MAXIMUM -> R.string.advanced_maximum
    AmountMatch.RANGE -> R.string.advanced_between
}
private fun recurrenceLabel(value: RecurrenceMatch) = when (value) {
    RecurrenceMatch.ANY -> R.string.advanced_any
    RecurrenceMatch.ORDINARY -> R.string.advanced_ordinary
    RecurrenceMatch.RECURRING -> R.string.advanced_recurring
    RecurrenceMatch.FORECAST -> R.string.advanced_forecast
    RecurrenceMatch.READY -> R.string.advanced_ready
    RecurrenceMatch.CONFIRMED -> R.string.advanced_confirmed
}
