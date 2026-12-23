package org.matirelire.android

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Session memory only: account selection and dates never enter a Bundle or the vault. */
internal data class ForecastDraft(
    val accounts: Set<Int>,
    val days: String = "90",
    val mode: ForecastMode = ForecastMode.ALL,
    val selectedDate: String? = null,
) {
    fun until(today: LocalDate): LocalDate? = selectedDate?.let(OperationDates::parse)
        ?: days.toIntOrNull()?.let { runCatching { today.plusDays(it.toLong()) }.getOrNull() }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ForecastBalancesDialog(model: DemoViewModel) {
    val draft = model.forecastDraft ?: return
    val today = model.calendarToday
    val until = draft.until(today)
    val validPeriod = until != null && until >= today &&
        ChronoUnit.DAYS.between(today, until) <= 3650 && until.year in 1..9999
    val locale = LocalConfiguration.current.locales[0]
    var info by remember { mutableStateOf(false) }
    var modeOpen by remember { mutableStateOf(false) }
    fun change(update: (ForecastDraft) -> ForecastDraft) {
        model.forecastDraft?.let { model.forecastDraft = update(it) }
    }
    fun close() { model.forecastDraft = null }
    if (info) AlertDialog(onDismissRequest = { info = false },
        title = { Text(stringResource(R.string.forecast_title)) },
        text = { Text(stringResource(R.string.forecast_information), Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = { TextButton(onClick = { info = false }) { Text(stringResource(android.R.string.ok)) } },
        properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn))
    Dialog(onDismissRequest = ::close, properties = DialogProperties(usePlatformDefaultWidth = false,
        securePolicy = SecureFlagPolicy.SecureOn, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).imePadding().padding(8.dp),
            contentAlignment = Alignment.Center) {
            Surface(Modifier.widthIn(max = 720.dp).fillMaxWidth().fillMaxHeight(),
                shape = MaterialTheme.shapes.large) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp).testTag("forecast-scroll"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.forecast_title), style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = { info = true }, modifier = Modifier.testTag("forecast-info")) {
                        Text(stringResource(R.string.balance_info))
                    }
                    Text(stringResource(R.string.forecast_anticipation, stringResource(when (model.anticipation) {
                        Anticipation.DUE -> R.string.anticipation_due
                        Anticipation.MONTH_END -> R.string.anticipation_month_end
                        Anticipation.DAYS_15 -> R.string.anticipation_15
                        Anticipation.DAYS_30 -> R.string.anticipation_30
                    })), style = MaterialTheme.typography.bodySmall)
                    Text(stringResource(R.string.forecast_accounts), style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        model.accountNames.forEachIndexed { index, name ->
                            if (!model.isArchived(index) || index in draft.accounts)
                                FilterChip(selected = index in draft.accounts,
                                    onClick = { change { it.copy(accounts = if (index in it.accounts) it.accounts - index else it.accounts + index) } },
                                    modifier = Modifier.testTag("forecast-account-$index"),
                                    label = { Text(name) })
                        }
                    }
                    Text(stringResource(R.string.forecast_horizon), style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0, 15, 30, 90, 365).forEach { days ->
                            FilterChip(selected = until == today.plusDays(days.toLong()), onClick = {
                                change { it.copy(days = days.toString(), selectedDate = null) }
                            }, modifier = Modifier.testTag("forecast-days-$days"),
                                label = { Text(if (days == 0) stringResource(R.string.forecast_today)
                                    else stringResource(R.string.upcoming_days, days)) })
                        }
                    }
                    OutlinedTextField(draft.days, { value ->
                        if (value.length <= 5 && value.all { it in '0'..'9' })
                            change { it.copy(days = value, selectedDate = null) }
                    }, label = { Text(stringResource(R.string.forecast_days)) }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = !validPeriod, modifier = Modifier.fillMaxWidth().testTag("forecast-days"))
                    SearchDateField(R.string.forecast_until, until?.toString().orEmpty(), "forecast-date") { value ->
                        OperationDates.parse(value)?.let { date ->
                            change { it.copy(days = ChronoUnit.DAYS.between(today, date).toString(), selectedDate = value) }
                        }
                    }
                    Box {
                        EntryCompactSelector(stringResource(R.string.forecast_mode), stringResource(forecastModeLabel(draft.mode)),
                            { modeOpen = true }, Modifier.fillMaxWidth().testTag("forecast-mode"))
                        DropdownMenu(modeOpen, { modeOpen = false }) {
                            ForecastMode.entries.forEach { mode ->
                                DropdownMenuItem(text = { Text(stringResource(forecastModeLabel(mode))) },
                                    onClick = { change { it.copy(mode = mode) }; modeOpen = false },
                                    modifier = Modifier.testTag("forecast-mode-$mode"))
                            }
                        }
                    }
                    if (!validPeriod) Text(stringResource(R.string.forecast_invalid_period),
                        color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("forecast-error"))
                    else if (draft.accounts.isEmpty()) Text(stringResource(R.string.forecast_invalid_selection),
                        color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("forecast-error"))
                    else {
                        // Export on the UI thread, then calculate from an immutable snapshot off the UI thread.
                        val data = model.exportData()
                        key(data, draft, today) {
                            val result by produceState<ForecastBalanceResult?>(null) {
                                value = withContext(Dispatchers.Default) {
                                    val calculationContext = coroutineContext
                                    ForecastBalances.calculate(data, draft.accounts, today, requireNotNull(until), draft.mode,
                                        checkCancelled = { calculationContext.ensureActive() })
                                }
                            }
                            val calculated = result
                            if (calculated == null) Text(stringResource(R.string.forecast_calculating))
                            else if (calculated.issue != null) Text(stringResource(forecastIssueLabel(calculated.issue)),
                                color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("forecast-error"))
                            else {
                                val currency = calculated.currency
                                Text(stringResource(R.string.forecast_currency, currency), style = MaterialTheme.typography.titleSmall)
                                ForecastValue(stringResource(R.string.forecast_confirmed), calculated.confirmedBalance, currency, "forecast-confirmed")
                                ForecastValue(stringResource(R.string.forecast_today), calculated.todayBalance, currency, "forecast-today")
                                ForecastValue(stringResource(R.string.forecast_at_date, OperationDates.display(requireNotNull(until).toString(), locale)),
                                    calculated.futureBalance, currency, "forecast-future")
                                ForecastValue(stringResource(R.string.forecast_minimum,
                                    OperationDates.display(requireNotNull(calculated.minimumDate).toString(), locale)),
                                    calculated.minimumBalance, currency, "forecast-minimum")
                            }
                        }
                    }
                    TextButton(onClick = ::close, modifier = Modifier.fillMaxWidth().testTag("forecast-close")) {
                        Text(stringResource(R.string.upcoming_close))
                    }
                }
            }
        }
    }
}

@Composable
private fun ForecastValue(label: String, value: java.math.BigDecimal?, currency: String, tag: String) {
    Column(Modifier.fillMaxWidth().testTag(tag)) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value?.let { money(it, currency) }.orEmpty(), style = MaterialTheme.typography.titleLarge)
    }
}

private fun forecastModeLabel(mode: ForecastMode): Int = when (mode) {
    ForecastMode.ALL -> R.string.forecast_all
    ForecastMode.CLEARED -> R.string.forecast_cleared
    ForecastMode.MARKED -> R.string.forecast_marked
    ForecastMode.CLEARED_OR_MARKED -> R.string.forecast_cleared_or_marked
}

private fun forecastIssueLabel(issue: ForecastIssue): Int = when (issue) {
    ForecastIssue.INVALID_SELECTION -> R.string.forecast_invalid_selection
    ForecastIssue.INVALID_PERIOD -> R.string.forecast_invalid_period
    ForecastIssue.UNDATED_TRANSACTION -> R.string.forecast_undated
    ForecastIssue.MISSING_RATE -> R.string.currency_missing_rates
    ForecastIssue.PROJECTION_LIMIT -> R.string.forecast_limit
}
