package org.matirelire.android

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import java.math.BigDecimal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Financial drafts stay in the ViewModel; only explicitly memorized preferences enter the vault. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StatisticsDialog(model: DemoViewModel) {
    val draft = model.statisticsDraft ?: return
    var information by remember { mutableStateOf(false) }
    val locale = LocalConfiguration.current.locales[0]
    fun change(update: (StatisticsPreferences) -> StatisticsPreferences) {
        model.statisticsDraft?.let { model.statisticsDraft = update(it) }
    }
    val valid = runCatching { StatisticsPreferencesCodec.validate(draft, model.openings.indices) }.isSuccess
    val data = model.exportData()
    val reporting = model.reportingTransactions()
    val request = Triple(data, draft, reporting)
    val result by produceState<Pair<Triple<LedgerData, StatisticsPreferences, List<DemoTransaction>>, StatisticsResult>?>(null, request) {
        if (valid) value = request to withContext(Dispatchers.Default) {
            val context = coroutineContext
            Statistics.calculate(data, reporting, draft) { context.ensureActive() }
        }
    }
    // A changed request must never display the preceding request's totals.
    val calculated = result?.takeIf { it.first == request }?.second
    val maximum = calculated?.rows?.maxOfOrNull { maxOf(it.income, it.expense) } ?: BigDecimal.ZERO
    if (information) AlertDialog(onDismissRequest = { information = false },
        title = { Text(stringResource(R.string.statistics_title)) },
        text = { Text(stringResource(R.string.statistics_information), Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = { TextButton(onClick = { information = false }) { Text(stringResource(android.R.string.ok)) } },
        properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn))
    Dialog(onDismissRequest = { model.statisticsDraft = null }, properties = DialogProperties(
        usePlatformDefaultWidth = false, decorFitsSystemWindows = false, securePolicy = SecureFlagPolicy.SecureOn)) {
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).imePadding().padding(8.dp),
            contentAlignment = Alignment.Center) {
            Surface(Modifier.widthIn(max = 900.dp).fillMaxWidth().fillMaxHeight(), shape = MaterialTheme.shapes.large) {
                LazyColumn(Modifier.fillMaxSize().testTag("statistics-scroll"),
                    contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Text(stringResource(R.string.statistics_title), style = MaterialTheme.typography.titleLarge)
                        TextButton(onClick = { information = true }, modifier = Modifier.testTag("statistics-info")) {
                            Text(stringResource(R.string.balance_info))
                        }
                    }
                    item { Text(stringResource(R.string.forecast_accounts), style = MaterialTheme.typography.titleSmall) }
                    itemsIndexed(model.accountNames) { index, name ->
                        FilterChip(selected = index in draft.accounts, onClick = {
                            change { it.copy(accounts = if (index in it.accounts) it.accounts - index else it.accounts + index) }
                        }, label = { Text(name) }, modifier = Modifier.fillMaxWidth().testTag("statistics-account-$index"))
                    }
                    item {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = {
                                val today = model.calendarToday
                                change { it.copy(from = today.withDayOfMonth(1).toString(),
                                    until = today.withDayOfMonth(today.lengthOfMonth()).toString()) }
                            }, modifier = Modifier.testTag("statistics-month")) { Text(stringResource(R.string.statistics_this_month)) }
                            TextButton(onClick = {
                                val today = model.calendarToday
                                change { it.copy(from = today.withDayOfYear(1).toString(),
                                    until = today.withMonth(12).withDayOfMonth(31).toString()) }
                            }, modifier = Modifier.testTag("statistics-year")) { Text(stringResource(R.string.statistics_this_year)) }
                        }
                        SearchDateField(R.string.advanced_from, draft.from, "statistics-from") { value ->
                            change { it.copy(from = value) }
                        }
                        Spacer(Modifier.height(8.dp))
                        SearchDateField(R.string.advanced_until, draft.until, "statistics-until") { value ->
                            change { it.copy(until = value) }
                        }
                    }
                    item {
                        StatisticsSelector(stringResource(R.string.statistics_group), draft.group, StatisticsGroup.entries,
                            { stringResource(statisticsGroupLabel(it)) }, "statistics-group") { value ->
                            change { it.copy(group = value) }
                        }
                    }
                    if (draft.group == StatisticsGroup.PERIOD) item {
                        StatisticsSelector(stringResource(R.string.statistics_interval), draft.interval, StatisticsInterval.entries,
                            { stringResource(statisticsIntervalLabel(it)) }, "statistics-interval") { value ->
                            change { it.copy(interval = value) }
                        }
                    }
                    if (draft.group == StatisticsGroup.CATEGORY) item {
                        StatisticsSelector(stringResource(R.string.statistics_depth), draft.categoryDepth, listOf(0, 1, 2),
                            { stringResource(when (it) {
                                1 -> R.string.statistics_depth_main
                                2 -> R.string.statistics_depth_two
                                else -> R.string.statistics_depth_all
                            }) }, "statistics-depth") { value -> change { it.copy(categoryDepth = value) } }
                    }
                    item {
                        StatisticsToggle(stringResource(R.string.statistics_value_dates), draft.valueDates, "statistics-value-dates") { value ->
                            change { it.copy(valueDates = value) }
                        }
                        StatisticsToggle(stringResource(R.string.statistics_zeros), draft.includeZeros, "statistics-zeros") { value ->
                            change { it.copy(includeZeros = value) }
                        }
                        Button(onClick = { model.saveStatisticsPreferences() }, enabled = valid,
                            modifier = Modifier.fillMaxWidth().testTag("statistics-save")) {
                            Text(stringResource(if (draft == model.statisticsPreferences) R.string.statistics_saved else R.string.statistics_save))
                        }
                        TextButton(onClick = { model.statisticsDraft = null },
                            modifier = Modifier.fillMaxWidth().testTag("statistics-close")) { Text(stringResource(R.string.upcoming_close)) }
                    }
                    if (!valid) item {
                        Text(stringResource(if (draft.accounts.isEmpty()) R.string.forecast_invalid_selection else R.string.statistics_invalid_period),
                            color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("statistics-error"))
                    } else if (calculated == null) item { Text(stringResource(R.string.forecast_calculating)) }
                    else if (calculated.issue != null) item {
                        Text(stringResource(when (calculated.issue) {
                            StatisticsIssue.INVALID_SELECTION -> R.string.forecast_invalid_selection
                            StatisticsIssue.INVALID_PERIOD, StatisticsIssue.TOO_MANY_INTERVALS -> R.string.statistics_invalid_period
                            StatisticsIssue.MISSING_RATE -> R.string.currency_missing_rates
                            else -> R.string.forecast_undated
                        }), color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("statistics-error"))
                    } else {
                        item {
                            Column(Modifier.fillMaxWidth().testTag("statistics-totals"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(R.string.forecast_currency, calculated.currency), style = MaterialTheme.typography.titleSmall)
                                Text(stringResource(R.string.statistics_income, money(calculated.income, calculated.currency)))
                                Text(stringResource(R.string.statistics_expense, money(calculated.expense, calculated.currency)))
                                Text(stringResource(R.string.statistics_net, money(calculated.income - calculated.expense, calculated.currency)),
                                    style = MaterialTheme.typography.titleMedium)
                            }
                        }
                        if (calculated.rows.isEmpty()) item { Text(stringResource(R.string.statistics_empty)) }
                        itemsIndexed(calculated.rows) { index, row ->
                            val label = when (draft.group) {
                                StatisticsGroup.ACCOUNT -> row.key.toIntOrNull()?.let { model.accountNames.getOrNull(it) }.orEmpty()
                                StatisticsGroup.PERIOD -> OperationDates.display(row.key, locale)
                                StatisticsGroup.PARTY -> row.key.ifEmpty { stringResource(R.string.statistics_no_party) }
                                else -> row.label
                            }
                            Column(Modifier.fillMaxWidth().testTag("statistics-result-$index"),
                                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(label, style = MaterialTheme.typography.titleSmall)
                                StatisticsBar(stringResource(R.string.statistics_income, money(row.income, calculated.currency)),
                                    row.income, maximum, true)
                                StatisticsBar(stringResource(R.string.statistics_expense, money(row.expense, calculated.currency)),
                                    row.expense, maximum, false)
                                HorizontalDivider(Modifier.padding(top = 8.dp))
                            }
                        }
                        item {
                            TextButton(onClick = { model.statisticsDraft = null }, modifier = Modifier.fillMaxWidth()
                                .testTag("statistics-results-close")) { Text(stringResource(R.string.upcoming_close)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatisticsBar(label: String, value: BigDecimal, maximum: BigDecimal, income: Boolean) {
    Text(label, style = MaterialTheme.typography.bodyMedium)
    val ratio = if (maximum.signum() <= 0) 0f else value.divide(maximum, java.math.MathContext.DECIMAL32).toFloat().coerceIn(0f, 1f)
    Box(Modifier.fillMaxWidth().height(8.dp).background(MaterialTheme.colorScheme.surfaceVariant)) {
        if (ratio > 0) Box(Modifier.fillMaxWidth(ratio).fillMaxHeight().background(
            if (income) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary))
    }
}

@Composable
private fun StatisticsToggle(label: String, value: Boolean, tag: String, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(tag).toggleable(value = value,
        role = Role.Checkbox, onValueChange = onChange), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(value, null)
        Text(label, Modifier.weight(1f))
    }
}

@Composable
private fun <T> StatisticsSelector(label: String, selected: T, values: List<T>,
    text: @Composable (T) -> String, tag: String, onChange: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        EntryCompactSelector(label, text(selected), { open = true }, Modifier.fillMaxWidth().testTag(tag))
        DropdownMenu(open, { open = false }) {
            values.forEach { value ->
                DropdownMenuItem(text = { Text(text(value)) }, onClick = { onChange(value); open = false },
                    modifier = Modifier.testTag("$tag-$value"))
            }
        }
    }
}

private fun statisticsGroupLabel(value: StatisticsGroup): Int = when (value) {
    StatisticsGroup.PERIOD -> R.string.statistics_period
    StatisticsGroup.CATEGORY -> R.string.category
    StatisticsGroup.PAYMENT -> R.string.payment
    StatisticsGroup.PARTY -> R.string.entry_merchant
    StatisticsGroup.ACCOUNT -> R.string.accounts
}

private fun statisticsIntervalLabel(value: StatisticsInterval): Int = when (value) {
    StatisticsInterval.DAY -> R.string.statistics_day
    StatisticsInterval.WEEK -> R.string.statistics_week
    StatisticsInterval.MONTH -> R.string.statistics_month
    StatisticsInterval.QUARTER -> R.string.statistics_quarter
    StatisticsInterval.YEAR -> R.string.statistics_year
}
