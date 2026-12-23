package org.matirelire.android

import java.math.BigDecimal
import java.time.LocalDate
import java.time.temporal.ChronoUnit

internal enum class ForecastMode { ALL, CLEARED, MARKED, CLEARED_OR_MARKED }
internal enum class ForecastIssue { INVALID_SELECTION, INVALID_PERIOD, UNDATED_TRANSACTION, MISSING_RATE, PROJECTION_LIMIT }
internal data class ForecastBalanceResult(
    val todayBalance: BigDecimal? = null,
    val futureBalance: BigDecimal? = null,
    val minimumBalance: BigDecimal? = null,
    val minimumDate: LocalDate? = null,
    val currency: String,
    val issue: ForecastIssue? = null,
    val confirmedBalance: BigDecimal? = null,
)

/** Read-only daily closing balances. Never advances a series cursor or materializes a forecast. */
internal object ForecastBalances {
    const val MAX_DAYS = 3650L
    private const val MAX_OCCURRENCES = 100_000

    fun calculate(data: LedgerData, accounts: Set<Int>, today: LocalDate, until: LocalDate,
        mode: ForecastMode = ForecastMode.ALL, checkCancelled: () -> Unit = {}): ForecastBalanceResult {
        val currency = if (accounts.size == 1) data.accountCurrencies.getOrNull(accounts.first()) ?: "EUR" else "EUR"
        fun unavailable(issue: ForecastIssue) = ForecastBalanceResult(currency = currency, issue = issue)
        if (accounts.isEmpty() || accounts.any { it !in data.openings.indices })
            return unavailable(ForecastIssue.INVALID_SELECTION)
        if (today.year !in 1..9999 || until.year !in 1..9999 ||
            ChronoUnit.DAYS.between(today, until) !in 0..MAX_DAYS)
            return unavailable(ForecastIssue.INVALID_PERIOD)
        val rates = mutableMapOf<Int, BigDecimal>()
        for (account in accounts) {
            val native = data.accountCurrencies.getOrNull(account) ?: "EUR"
            val rate = if (native == currency) BigDecimal.ONE
                else data.localRates[native]?.toBigDecimalOrNull()?.takeIf { it.signum() > 0 }
                    ?: return unavailable(ForecastIssue.MISSING_RATE)
            rates[account] = rate
        }
        fun accepted(row: DemoTransaction) = when (mode) {
            ForecastMode.ALL -> true
            ForecastMode.CLEARED -> row.cleared
            ForecastMode.MARKED -> row.marked
            ForecastMode.CLEARED_OR_MARKED -> row.cleared || row.marked
        }
        val balances = accounts.associateWith { data.openings[it] }.toMutableMap()
        val confirmed = balances.toMutableMap()
        val changes = sortedMapOf<LocalDate, MutableMap<Int, BigDecimal>>()
        fun add(account: Int, date: LocalDate, amount: BigDecimal) {
            if (account !in accounts || date > until) return
            if (date <= today) balances[account] = balances.getValue(account) + amount
            else {
                val daily = changes.getOrPut(date) { mutableMapOf() }
                daily[account] = (daily[account] ?: BigDecimal.ZERO) + amount
            }
        }
        val rows = data.transactions + data.deferredForecasts
        for (row in rows) {
            checkCancelled()
            if (row.account !in accounts || !accepted(row)) continue
            val date = OperationDates.forOrdering(row.date)
                ?: return unavailable(ForecastIssue.UNDATED_TRANSACTION)
            add(row.account, date, row.amount)
            if (date <= today && (row.seriesId == null || row.amountConfirmed))
                confirmed[row.account] = confirmed.getValue(row.account) + row.amount
        }
        if (mode == ForecastMode.ALL) {
            // Account is part of the key: a transfer's two sides have distinct native amounts.
            val recorded = rows.mapNotNull { row ->
                row.seriesId?.let { Triple(it, row.occurrence, row.account) }
            }.toHashSet()
            var examined = 0
            for (rule in data.rules) {
                if (!rule.active || rule.account in data.archivedAccounts || rule.target in data.archivedAccounts ||
                    (rule.account !in accounts && rule.target !in accounts)) continue
                var index = rule.next
                while (index < 1_000_000) {
                    checkCancelled()
                    val date = rule.copy(next = index).nextDate() ?: break
                    if (date > until) break
                    if (++examined > MAX_OCCURRENCES) return unavailable(ForecastIssue.PROJECTION_LIMIT)
                    if (Triple(rule.id, index, rule.account) !in recorded) add(rule.account, date, rule.amount)
                    rule.target?.let { target ->
                        if (Triple(rule.id, index, target) !in recorded)
                            add(target, date, rule.targetAmount ?: rule.amount.negate())
                    }
                    index++
                }
                if (index >= 1_000_000 && rule.copy(next = index).nextDate()?.let { it <= until } == true)
                    return unavailable(ForecastIssue.PROJECTION_LIMIT)
            }
        }
        // Convert native balances after summation, matching the existing account consolidation.
        fun total(values: Map<Int, BigDecimal> = balances) = accounts.sorted().fold(BigDecimal.ZERO) { sum, account ->
            sum + Fx.convert(values.getValue(account), rates.getValue(account), currency)
        }.setScale(Fx.digits(currency))
        val current = total()
        var minimum = current
        var minimumDate = today
        for ((date, daily) in changes) {
            checkCancelled()
            for ((account, amount) in daily) balances[account] = balances.getValue(account) + amount
            val value = total()
            if (value < minimum) { minimum = value; minimumDate = date }
        }
        return ForecastBalanceResult(current, total(), minimum, minimumDate, currency, confirmedBalance = total(confirmed))
    }
}
