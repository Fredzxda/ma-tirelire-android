package org.matirelire.android

import android.app.DatePickerDialog
import android.view.WindowManager
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Consolidated active accounts only, reusing the existing read-only forecast engine. */
internal object AccountProjection {
    fun calculate(data: LedgerData, today: LocalDate, selectedDate: String?,
        checkCancelled: () -> Unit = {}): ForecastBalanceResult {
        val until = if (selectedDate == null) today.withDayOfMonth(today.lengthOfMonth())
            else OperationDates.parse(selectedDate)
                ?: return ForecastBalanceResult(currency = "EUR", issue = ForecastIssue.INVALID_PERIOD)
        val active = data.openings.indices.filter { it !in data.archivedAccounts }.toSet()
        val calculated = ForecastBalances.calculate(data, active, today, until, checkCancelled = checkCancelled)
        if (calculated.issue != null) return ForecastBalanceResult(currency = "EUR", issue = calculated.issue)
        if (calculated.currency == "EUR") return calculated
        val rate = data.localRates[calculated.currency]?.toBigDecimalOrNull()?.takeIf { it.signum() > 0 }
            ?: return ForecastBalanceResult(currency = "EUR", issue = ForecastIssue.MISSING_RATE)
        return calculated.copy(currency = "EUR",
            todayBalance = calculated.todayBalance?.let { Fx.convert(it, rate, "EUR") },
            futureBalance = calculated.futureBalance?.let { Fx.convert(it, rate, "EUR") },
            minimumBalance = calculated.minimumBalance?.let { Fx.convert(it, rate, "EUR") },
            confirmedBalance = calculated.confirmedBalance?.let { Fx.convert(it, rate, "EUR") })
    }
}

@Composable
internal fun AccountProjectionValue(model: DemoViewModel) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val today = model.calendarToday
    val selected = model.accountProjectionDate
    val until = selected ?: today.withDayOfMonth(today.lengthOfMonth()).toString()
    val title = stringResource(R.string.account_projection_title)
    var picker by remember { mutableStateOf<DatePickerDialog?>(null) }
    DisposableEffect(Unit) { onDispose { picker?.dismiss() } }
    val data = model.exportData()
    val request = Triple(data, today, selected)
    val result by produceState<Pair<Triple<LedgerData, LocalDate, String?>, ForecastBalanceResult>?>(null, request) {
        value = request to withContext(Dispatchers.Default) {
            val currentContext = coroutineContext
            AccountProjection.calculate(data, today, selected) { currentContext.ensureActive() }
        }
    }
    Column(Modifier.fillMaxWidth().testTag("account-projection"), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        TextButton(onClick = {
            val date = OperationDates.parse(until) ?: today
            picker?.dismiss()
            picker = DatePickerDialog(context, { _, y, m, d ->
                model.setAccountProjectionDate(LocalDate.of(y, m + 1, d).toString())
            }, date.year, date.monthValue - 1, date.dayOfMonth).apply {
                setTitle(title)
                window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                show()
                window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }, colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
            contentPadding = PaddingValues(vertical = 0.dp), modifier = Modifier.testTag("account-projection-date")) {
            Text(stringResource(R.string.account_projection_at, OperationDates.display(until, locale)))
        }
        val value = result?.takeIf { it.first == request }?.second
        if (value == null) Text(stringResource(R.string.forecast_calculating), color = Color.White.copy(alpha = .8f))
        else if (value.issue != null) Text(stringResource(when (value.issue) {
            ForecastIssue.INVALID_SELECTION -> R.string.forecast_invalid_selection
            ForecastIssue.INVALID_PERIOD -> R.string.forecast_invalid_period
            ForecastIssue.UNDATED_TRANSACTION -> R.string.forecast_undated
            ForecastIssue.MISSING_RATE -> R.string.currency_missing_rates
            ForecastIssue.PROJECTION_LIMIT -> R.string.forecast_limit
        }), color = Color.White)
        else Text(value.futureBalance?.let { money(it, "EUR") }.orEmpty(),
            style = MaterialTheme.typography.titleLarge, color = Color.White)
        if (selected != null) TextButton(onClick = { model.setAccountProjectionDate(null) },
            colors = ButtonDefaults.textButtonColors(contentColor = Color.White.copy(alpha = .8f)),
            contentPadding = PaddingValues(vertical = 0.dp),
            modifier = Modifier.testTag("account-projection-default")) {
            Text(stringResource(R.string.account_projection_default))
        }
    }
}
