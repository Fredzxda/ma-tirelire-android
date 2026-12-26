package org.matirelire.android

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Compatibility host for component tests. Production uses the dedicated navigation destination. */
@Composable
internal fun StatisticsDialog(model: DemoViewModel) {
    if (model.statisticsDraft == null) return
    Dialog(onDismissRequest = { model.statisticsDraft = null }, properties = DialogProperties(
        usePlatformDefaultWidth = false, decorFitsSystemWindows = false, securePolicy = SecureFlagPolicy.SecureOn)) {
        Surface(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) { StatisticsScreen(model) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StatisticsScreen(model: DemoViewModel) {
    val p = model.statisticsDraft ?: return
    var information by remember { mutableStateOf(false) }
    var filters by remember { mutableStateOf(false) }
    var accounts by remember { mutableStateOf(false) }
    fun change(update: (StatisticsPreferences) -> StatisticsPreferences) {
        model.statisticsDraft?.let { model.statisticsDraft = update(it) }
        model.statisticsSelectedKey = null
    }
    val data = model.exportData()
    val reporting = model.reportingTransactions()
    val request = Triple(data, p, reporting)
    val valid = runCatching { StatisticsPreferencesCodec.validate(p, model.openings.indices) }.isSuccess
    val result by produceState<Pair<Triple<LedgerData, StatisticsPreferences, List<DemoTransaction>>, StatisticsResult>?>(null, request) {
        if (valid) value = request to withContext(Dispatchers.Default) {
            val context = coroutineContext
            Statistics.calculate(data, reporting, p.copy(categoryDepth = 0)) { context.ensureActive() }
        }
    }
    val calculated = result?.takeIf { it.first == request }?.second
    val configuration = LocalConfiguration.current
    val locale = configuration.locales[0]
    val presentationView = if (p.metric == StatisticsMetric.NET && p.view == StatisticsView.PIE) StatisticsView.BARS else p.view
    fun shift(direction: Long) {
        val from = OperationDates.parse(p.from) ?: return
        val until = OperationDates.parse(p.until) ?: return
        val monthly = from.dayOfMonth == 1 && until == from.withDayOfMonth(from.lengthOfMonth())
        val start = if (monthly) from.plusMonths(direction) else from.plusDays((ChronoUnit.DAYS.between(from, until) + 1) * direction)
        val end = if (monthly) start.withDayOfMonth(start.lengthOfMonth()) else start.plusDays(ChronoUnit.DAYS.between(from, until))
        if (start.year in 1..9999 && end.year in 1..9999) change { it.copy(from = start.toString(), until = end.toString()) }
    }
    if (information) AlertDialog(onDismissRequest = { information = false },
        title = { Text(stringResource(R.string.statistics_title)) },
        text = { Text(stringResource(R.string.statistics_information), Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = { TextButton(onClick = { information = false }) { Text(stringResource(android.R.string.ok)) } },
        properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn))
    if (filters || accounts) StatisticsFilters(model, accountsOnly = accounts) { filters = false; accounts = false }
    Column(Modifier.fillMaxSize()) {
        AppScreenHeader(stringResource(R.string.visual_statistics_nav), onInfo = { information = true })
        LazyColumn(Modifier.fillMaxSize().testTag("statistics-scroll"), contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Surface(shape = RoundedCornerShape(6.dp), border = BorderStroke(1.dp, Color(0xFFA8B0AC))) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { shift(-1) }, Modifier.size(48.dp).testTag("statistics-previous")) { Text("‹", fontSize = 24.sp) }
                    TextButton(onClick = { filters = true }, modifier = Modifier.weight(1f).testTag("statistics-period")) {
                        val from = OperationDates.parse(p.from)
                        val until = OperationDates.parse(p.until)
                        Text(if (from != null && until == from.withDayOfMonth(from.lengthOfMonth()) && from.dayOfMonth == 1)
                            from.format(java.time.format.DateTimeFormatter.ofPattern("LLLL yyyy", locale))
                        else OperationDates.display(p.from, locale) + " – " + OperationDates.display(p.until, locale))
                    }
                    TextButton(onClick = { shift(1) }, Modifier.size(48.dp).testTag("statistics-next")) { Text("›", fontSize = 24.sp) }
                }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatisticsRectangle(stringResource(R.string.statistics_accounts_count, p.accounts.size) + "  ⌄",
                        Modifier.weight(1f).testTag("statistics-accounts")) { accounts = true }
                    StatisticsRectangle(stringResource(R.string.statistics_filters),
                        Modifier.weight(1f).testTag("statistics-filters"), leadingIcon = R.drawable.ic_ui_sliders) { filters = true }
                }
            }
            if (!valid || calculated?.issue != null) item {
                Text(stringResource(when {
                    calculated?.issue == StatisticsIssue.MISSING_RATE -> R.string.currency_missing_rates
                    calculated?.issue == StatisticsIssue.UNDATED_TRANSACTION -> R.string.forecast_undated
                    p.accounts.isEmpty() || calculated?.issue == StatisticsIssue.INVALID_SELECTION -> R.string.forecast_invalid_selection
                    else -> R.string.statistics_invalid_period
                }),
                    color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("statistics-error"))
            } else if (calculated == null) item { Text(stringResource(R.string.forecast_calculating)) }
            else {
                item {
                    Row(Modifier.fillMaxWidth().testTag("statistics-totals"), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(R.string.statistics_income_label to calculated.income, R.string.statistics_expenses_label to calculated.expense,
                            R.string.statistics_net_label to (calculated.income - calculated.expense)).forEachIndexed { index, (label, amount) ->
                            Surface(Modifier.weight(1f), color = if (index == 1) Color(0xFFF5E4DB) else Color(0xFFDCECE1),
                                shape = RoundedCornerShape(6.dp)) {
                                Column(Modifier.padding(8.dp)) {
                                    val ink = if (index == 1) Color(0xFF944C3C) else Color(0xFF206859)
                                    Text(stringResource(label), fontSize = 14.sp, color = ink)
                                    Text((if (index == 2 && amount.signum() > 0) "+" else "") + money(amount, calculated.currency),
                                        fontSize = 18.sp, color = ink, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.weight(1f)) {
                            StatisticsSelector("", p.group, StatisticsGroup.entries, { stringResource(statisticsGroupLabel(it)) },
                                "statistics-group") { value -> change { it.copy(group = value) } }
                        }
                        Box(Modifier.weight(1f)) {
                            StatisticsSortControl(p, { value -> change { it.copy(sort = value) } },
                                { change { it.copy(ascending = !it.ascending) } })
                        }
                    }
                    StatisticsSegments(StatisticsView.entries, presentationView, { stringResource(when(it) {
                        StatisticsView.PIE -> R.string.statistics_pie
                        StatisticsView.BARS -> R.string.statistics_bars
                        StatisticsView.TABLE -> R.string.statistics_table
                    }) }, "statistics-view", { !(it == StatisticsView.PIE && p.metric == StatisticsMetric.NET) }) { v -> change { it.copy(view = v) } }
                    StatisticsSegments(StatisticsMetric.entries, p.metric, { stringResource(statisticsMetricLabel(it)) },
                        "statistics-metric") { metric -> change { it.copy(metric = metric,
                            view = if (metric == StatisticsMetric.NET && it.view == StatisticsView.PIE) StatisticsView.BARS else it.view) } }
                }
                val rows = StatisticsPresentation.tree(data, calculated, p, model.statisticsExpanded)
                val roots = StatisticsPresentation.roots(data, calculated, p)
                val maximum = rows.maxOfOrNull { it.metricValue(p.metric).abs() } ?: java.math.BigDecimal.ZERO
                if (presentationView == StatisticsView.PIE) item {
                    StatisticsDonut(roots, p.metric, calculated.currency, model.statisticsSelectedKey, showZeros = p.includeZeros) { model.statisticsSelectedKey = it }
                }
                if (rows.isEmpty()) item { Text(stringResource(R.string.statistics_empty)) }
                itemsIndexed(rows) { index, row ->
                    StatisticsResultRow(row, index, model, p, presentationView, maximum, calculated.currency,
                        if (p.metric == StatisticsMetric.EXPENSE) calculated.expense else calculated.income)
                }
            }
        }
    }
}

@Composable
private fun StatisticsResultRow(row: StatisticsDisplayRow, index: Int, model: DemoViewModel,
    p: StatisticsPreferences, view: StatisticsView, maximum: java.math.BigDecimal, currency: String, total: java.math.BigDecimal) {
    val expanded = row.key in model.statisticsExpanded
    Column(Modifier.fillMaxWidth().background(if (row.key == model.statisticsSelectedKey) Color(0xFFDCECE1) else Color.Transparent)
        .testTag("statistics-result-$index").padding(start = (row.depth * 12).dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            if (row.expandable) TextButton(onClick = {
                model.statisticsExpanded = if (expanded) model.statisticsExpanded - row.key else model.statisticsExpanded + row.key
            }, modifier = Modifier.testTag("statistics-expand-$index")) { Text(if (expanded) "⌄" else "›") }
            Text(if (row.isDirect) stringResource(R.string.statistics_direct)
                else row.label.ifEmpty { stringResource(R.string.statistics_no_party) },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).clickable { model.statisticsSelectedKey = row.key }.padding(8.dp))
            Text(money(row.metricValue(p.metric), currency), modifier = Modifier.padding(8.dp), fontSize = 14.sp)
            if (p.metric != StatisticsMetric.NET) Text(statisticsPercent(row.metricValue(p.metric), total),
                modifier = Modifier.padding(end = 4.dp).testTag("statistics-percent-$index"), fontSize = 14.sp)
        }
        if (view == StatisticsView.BARS) StatisticsDivergingBar(row.metricValue(p.metric), maximum)
        if (view == StatisticsView.TABLE) {
            Text(stringResource(R.string.statistics_income, money(row.income, currency)), Modifier.padding(8.dp))
            Text(stringResource(R.string.statistics_expense, money(row.expense, currency)), Modifier.padding(8.dp))
            Text(stringResource(R.string.statistics_net, money(row.income - row.expense, currency)), Modifier.padding(8.dp))
        }
        HorizontalDivider()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StatisticsFilters(model: DemoViewModel, accountsOnly: Boolean, close: () -> Unit) {
    val p = model.statisticsDraft ?: return
    fun change(update: (StatisticsPreferences) -> StatisticsPreferences) { model.statisticsDraft?.let { model.statisticsDraft = update(it) } }
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false,
        decorFitsSystemWindows = false, securePolicy = SecureFlagPolicy.SecureOn)) {
        Surface(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).imePadding(), shape = MaterialTheme.shapes.large) {
            LazyColumn(Modifier.fillMaxSize().testTag("statistics-filter-scroll"), contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item { Text(stringResource(if(accountsOnly) R.string.accounts else R.string.statistics_filters), style = MaterialTheme.typography.titleLarge) }
                if (!accountsOnly) {
                    item {
                        FlowRow {
                            TextButton(onClick = { val t = model.calendarToday; change { it.copy(from = t.withDayOfMonth(1).toString(), until = t.withDayOfMonth(t.lengthOfMonth()).toString()) } },
                                modifier = Modifier.testTag("statistics-month")) { Text(stringResource(R.string.statistics_this_month)) }
                            TextButton(onClick = { val t = model.calendarToday; change { it.copy(from = t.withDayOfYear(1).toString(), until = t.withMonth(12).withDayOfMonth(31).toString()) } },
                                modifier = Modifier.testTag("statistics-year")) { Text(stringResource(R.string.statistics_this_year)) }
                        }
                        SearchDateField(R.string.advanced_from, p.from, "statistics-from") { value -> change { it.copy(from = value) } }
                        SearchDateField(R.string.advanced_until, p.until, "statistics-until") { value -> change { it.copy(until = value) } }
                        StatisticsSelector(stringResource(R.string.statistics_group), p.group, StatisticsGroup.entries,
                            { stringResource(statisticsGroupLabel(it)) }, "statistics-filter-group") { v -> change { it.copy(group = v) } }
                        StatisticsSelector(stringResource(R.string.statistics_interval), p.interval, StatisticsInterval.entries,
                            { stringResource(statisticsIntervalLabel(it)) }, "statistics-interval") { v -> change { it.copy(interval = v) } }
                    }
                    item {
                        StatisticsSelector(stringResource(R.string.category), p.category,
                            listOf("") + model.categories.toList(), { it.ifEmpty { stringResource(R.string.advanced_any) } },
                            "statistics-category") { v -> change { it.copy(category = v) } }
                        StatisticsToggle(stringResource(R.string.statistics_descendants), p.descendants, "statistics-descendants") { v -> change { it.copy(descendants = v) } }
                        StatisticsSelector(stringResource(R.string.payment), p.payment,
                            listOf("") + model.payments.toList(), { it.ifEmpty { stringResource(R.string.advanced_any) } },
                            "statistics-payment") { v -> change { it.copy(payment = v) } }
                        StatisticsSelector(stringResource(R.string.entry_merchant), p.party,
                            listOf("") + model.transactions.map { it.merchant }.filter { it.isNotBlank() }.distinct().sorted(),
                            { it.ifEmpty { stringResource(R.string.advanced_any) } }, "statistics-party") { v -> change { it.copy(party = v) } }
                        StatisticsToggle(stringResource(R.string.statistics_value_dates), p.valueDates, "statistics-value-dates") { v -> change { it.copy(valueDates = v) } }
                        StatisticsToggle(stringResource(R.string.statistics_zeros), p.includeZeros, "statistics-zeros") { v -> change { it.copy(includeZeros = v) } }
                        StatisticsToggle(stringResource(R.string.statistics_marked), p.markedOnly, "statistics-marked") { v -> change { it.copy(markedOnly = v) } }
                    }
                }
                itemsIndexed(model.accountNames) { index, name ->
                    StatisticsToggle(name, index in p.accounts, "statistics-account-$index") {
                        change { it.copy(accounts = if(index in it.accounts) it.accounts - index else it.accounts + index) }
                    }
                }
                item {
                    val valid = runCatching { StatisticsPreferencesCodec.validate(p, model.openings.indices) }.isSuccess
                    if (!valid) Text(stringResource(R.string.statistics_invalid_period), color = MaterialTheme.colorScheme.error)
                    Button(onClick = close, enabled = valid, modifier = Modifier.fillMaxWidth().testTag("statistics-apply")) {
                        Text(stringResource(R.string.statistics_apply))
                    }
                    TextButton(onClick = { model.saveStatisticsPreferences() }, enabled = valid,
                        modifier = Modifier.fillMaxWidth().testTag("statistics-save")) {
                        Text(stringResource(if (p == model.statisticsPreferences) R.string.statistics_saved else R.string.statistics_save))
                    }
                    TextButton(onClick = close, modifier = Modifier.fillMaxWidth().testTag("statistics-close")) { Text(stringResource(R.string.upcoming_close)) }
                }
            }
        }
    }
}

@Composable
private fun StatisticsToggle(label: String, value: Boolean, tag: String, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(tag).toggleable(value = value,
        role = Role.Checkbox, onValueChange = onChange), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(value, null); Text(label, Modifier.weight(1f))
    }
}
@Composable
private fun <T> StatisticsSelector(label: String, selected: T, values: List<T>, text: @Composable (T) -> String, tag: String, onChange: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        StatisticsRectangle((if (label.isBlank()) "" else "$label : ") + text(selected) + "  ⌄", Modifier.fillMaxWidth().testTag(tag)) { open = true }
        DropdownMenu(open, { open = false }) { values.forEach { value ->
            DropdownMenuItem(text = { Text(text(value)) }, onClick = { onChange(value); open = false }, modifier = Modifier.testTag("$tag-$value"))
        } }
    }
}
@Composable
private fun StatisticsSortControl(p: StatisticsPreferences, onSort: (StatisticsSort) -> Unit, onDirection: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Surface(shape = RoundedCornerShape(6.dp), border = BorderStroke(1.dp, Color(0xFFA8B0AC))) {
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(statisticsSortLabel(p.sort)), Modifier.weight(1f).heightIn(min = 48.dp)
                    .testTag("statistics-sort").clickable { open = true }.padding(horizontal = 10.dp, vertical = 13.dp), fontSize = 14.sp)
                TextButton(onClick = onDirection, modifier = Modifier.width(48.dp).heightIn(min = 48.dp)
                    .testTag("statistics-sort-direction")) { Text(if (p.ascending) "↑" else "↓", fontSize = 14.sp) }
            }
        }
        DropdownMenu(open, { open = false }) {
            StatisticsSort.entries.forEach { value ->
                DropdownMenuItem(text = { Text(stringResource(statisticsSortLabel(value))) },
                    onClick = { onSort(value); open = false }, modifier = Modifier.testTag("statistics-sort-$value"))
            }
        }
    }
}

@Composable
private fun StatisticsRectangle(label: String, modifier: Modifier = Modifier, leadingIcon: Int? = null, onClick: () -> Unit) {
    Box(modifier.heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
        Surface(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp),
            shape = RoundedCornerShape(6.dp), border = BorderStroke(1.dp, Color(0xFFA8B0AC)),
            color = MaterialTheme.colorScheme.surface) {
            Row(Modifier.padding(horizontal = 10.dp, vertical = 9.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                leadingIcon?.let { Icon(painterResource(it), contentDescription = null, modifier = Modifier.size(18.dp)) }
                Text(label, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun <T> StatisticsSegments(values: List<T>, selectedValue: T, label: @Composable (T) -> String,
    tag: String, enabled: (T) -> Boolean = { true }, onChange: (T) -> Unit) {
    Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
        Surface(shape = RoundedCornerShape(6.dp), border = BorderStroke(1.dp, Color(0xFFA8B0AC))) {
            Row(Modifier.fillMaxWidth()) {
                values.forEachIndexed { index, value ->
                    val active = value == selectedValue
                    val allowed = enabled(value)
                    Box(Modifier.weight(1f).heightIn(min = 48.dp).testTag("$tag-$value")
                        .semantics { selected = active }
                        .toggleable(value = active, enabled = allowed, role = Role.RadioButton, onValueChange = { onChange(value) }),
                        contentAlignment = Alignment.Center) {
                        Box(Modifier.fillMaxWidth().heightIn(min = 40.dp)
                            .background(if (active) Color(0xFF176B58) else MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 4.dp, vertical = 9.dp), contentAlignment = Alignment.Center) {
                            Text(label(value), fontSize = 14.sp, color = if (!allowed) Color.Gray else if (active) Color.White else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                    if (index < values.lastIndex) VerticalDivider(Modifier.height(40.dp), color = Color(0xFFA8B0AC))
                }
            }
        }
    }
}

private fun statisticsMetricLabel(v: StatisticsMetric) = when(v) {
    StatisticsMetric.EXPENSE -> R.string.statistics_expenses_label
    StatisticsMetric.INCOME -> R.string.statistics_income_label
    StatisticsMetric.NET -> R.string.statistics_net_label
}
private fun statisticsSortLabel(v: StatisticsSort) = when(v) {
    StatisticsSort.NAME -> R.string.statistics_sort_name
    StatisticsSort.EXPENSE -> R.string.statistics_expenses_label
    StatisticsSort.INCOME -> R.string.statistics_income_label
    StatisticsSort.NET -> R.string.statistics_net_label
}
private fun statisticsGroupLabel(v: StatisticsGroup) = when(v) {
    StatisticsGroup.PERIOD -> R.string.statistics_period
    StatisticsGroup.CATEGORY -> R.string.statistics_depth
    StatisticsGroup.PAYMENT -> R.string.payment
    StatisticsGroup.PARTY -> R.string.entry_merchant
    StatisticsGroup.ACCOUNT -> R.string.accounts
}
private fun statisticsIntervalLabel(v: StatisticsInterval) = when(v) {
    StatisticsInterval.DAY -> R.string.statistics_day
    StatisticsInterval.WEEK -> R.string.statistics_week
    StatisticsInterval.BIWEEK -> R.string.statistics_biweek
    StatisticsInterval.MONTH -> R.string.statistics_month
    StatisticsInterval.QUARTER -> R.string.statistics_quarter
    StatisticsInterval.YEAR -> R.string.statistics_year
}
