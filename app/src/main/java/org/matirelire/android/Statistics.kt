package org.matirelire.android

import java.math.BigDecimal
import java.time.LocalDate
import java.time.DayOfWeek
import java.time.temporal.TemporalAdjusters

internal enum class StatisticsGroup { PERIOD, CATEGORY, PAYMENT, PARTY, ACCOUNT }
internal enum class StatisticsInterval { DAY, WEEK, MONTH, QUARTER, YEAR }
internal data class StatisticsPreferences(
    val accounts: Set<Int> = emptySet(),
    val from: String = "",
    val until: String = "",
    val group: StatisticsGroup = StatisticsGroup.CATEGORY,
    val interval: StatisticsInterval = StatisticsInterval.MONTH,
    val valueDates: Boolean = false,
    val categoryDepth: Int = 0,
    val includeZeros: Boolean = false,
)
internal enum class StatisticsIssue { INVALID_SELECTION, INVALID_PERIOD, UNDATED_TRANSACTION, MISSING_RATE, TOO_MANY_INTERVALS }
internal data class StatisticsRow(val key: String, val income: BigDecimal, val expense: BigDecimal, val label: String = key)
internal data class StatisticsResult(
    val currency: String,
    val income: BigDecimal = BigDecimal.ZERO,
    val expense: BigDecimal = BigDecimal.ZERO,
    val rows: List<StatisticsRow> = emptyList(),
    val issue: StatisticsIssue? = null,
)

/** Read-only flow report. Callers must supply reportingTransactions(), never raw forecasts. */
internal object Statistics {
    const val MAX_INTERVALS = 3661
    fun calculate(data: LedgerData, rows: List<DemoTransaction>, preferences: StatisticsPreferences,
        checkCancelled: () -> Unit = {}): StatisticsResult {
        val p = preferences
        val currency = if (p.accounts.size == 1) data.accountCurrencies.getOrNull(p.accounts.first()) ?: "EUR" else "EUR"
        fun unavailable(issue: StatisticsIssue) = StatisticsResult(currency, issue = issue)
        if (p.accounts.isEmpty() || p.accounts.any { it !in data.openings.indices })
            return unavailable(StatisticsIssue.INVALID_SELECTION)
        val from = OperationDates.parse(p.from)
        val until = OperationDates.parse(p.until)
        if (from == null || until == null || from > until || p.categoryDepth !in 0..2)
            return unavailable(StatisticsIssue.INVALID_PERIOD)
        val rates = mutableMapOf<Int, BigDecimal>()
        for (account in p.accounts) {
            val native = data.accountCurrencies.getOrNull(account) ?: "EUR"
            rates[account] = if (native == currency) BigDecimal.ONE
                else data.localRates[native]?.toBigDecimalOrNull()?.takeIf { it.signum() > 0 }
                    ?: return unavailable(StatisticsIssue.MISSING_RATE)
        }
        fun period(date: LocalDate): LocalDate = when (p.interval) {
            StatisticsInterval.DAY -> date
            StatisticsInterval.WEEK -> date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            StatisticsInterval.MONTH -> date.withDayOfMonth(1)
            StatisticsInterval.QUARTER -> date.withMonth((date.monthValue - 1) / 3 * 3 + 1).withDayOfMonth(1)
            StatisticsInterval.YEAR -> date.withDayOfYear(1)
        }
        fun next(date: LocalDate): LocalDate = when (p.interval) {
            StatisticsInterval.DAY -> date.plusDays(1)
            StatisticsInterval.WEEK -> date.plusWeeks(1)
            StatisticsInterval.MONTH -> date.plusMonths(1)
            StatisticsInterval.QUARTER -> date.plusMonths(3)
            StatisticsInterval.YEAR -> date.plusYears(1)
        }
        fun categoryAncestors(name: String): List<String> {
            val path = mutableListOf<String>()
            var current: String? = name
            while (current != null && current !in path) {
                path.add(current)
                current = data.referenceOptions[ReferenceCatalog.key(true, current)]?.parent
            }
            return path.reversed()
        }
        // Catalog names are globally unique; display paths may contain the separator themselves.
        fun category(name: String): String {
            val ancestors = categoryAncestors(name)
            return if (p.categoryDepth == 0) name else ancestors.take(p.categoryDepth).last()
        }
        val buckets = linkedMapOf<String, Pair<BigDecimal, BigDecimal>>()
        fun zero(key: String) { buckets.putIfAbsent(key, BigDecimal.ZERO to BigDecimal.ZERO) }
        fun add(key: String, amount: BigDecimal) {
            val previous = buckets[key] ?: (BigDecimal.ZERO to BigDecimal.ZERO)
            buckets[key] = if (amount.signum() >= 0) previous.first + amount to previous.second
                else previous.first to previous.second - amount
        }
        // Bound both generation of empty intervals and the possible number of period buckets.
        if (p.group == StatisticsGroup.PERIOD) {
            var date = period(from)
            var count = 0
            while (date <= until) {
                checkCancelled()
                if (++count > MAX_INTERVALS) return unavailable(StatisticsIssue.TOO_MANY_INTERVALS)
                if (p.includeZeros) zero(date.toString())
                date = next(date)
            }
        } else if (p.includeZeros) {
            when (p.group) {
                StatisticsGroup.CATEGORY -> data.categories.forEach { zero(category(it)) }
                StatisticsGroup.PAYMENT -> data.payments.forEach(::zero)
                StatisticsGroup.ACCOUNT -> p.accounts.sorted().forEach { zero(it.toString()) }
                StatisticsGroup.PARTY -> rows.filter { it.account in p.accounts }.map { it.merchant }.distinct().forEach(::zero)
                StatisticsGroup.PERIOD -> Unit
            }
        }
        for (row in rows) {
            checkCancelled()
            if (row.account !in p.accounts || row.peerId != null) continue
            val dateText = if (p.valueDates && row.bank.valueDate.isNotEmpty()) row.bank.valueDate else row.date
            val date = OperationDates.forOrdering(dateText) ?: return unavailable(StatisticsIssue.UNDATED_TRANSACTION)
            if (date < from || date > until) continue
            val rate = rates.getValue(row.account)
            if (p.group == StatisticsGroup.CATEGORY && row.splits.isNotEmpty()) {
                // Round cumulative shares; the last delta absorbs rounding and preserves the row total.
                var cumulative = BigDecimal.ZERO
                var converted = BigDecimal.ZERO
                for (line in row.splits) {
                    cumulative += if (row.amount.signum() < 0) line.amount.negate() else line.amount
                    val nextConverted = Fx.convert(cumulative, rate, currency)
                    add(category(line.category), nextConverted - converted)
                    converted = nextConverted
                }
            } else {
                val key = when (p.group) {
                    StatisticsGroup.PERIOD -> period(date).toString()
                    StatisticsGroup.CATEGORY -> category(row.category)
                    StatisticsGroup.PAYMENT -> row.payment
                    StatisticsGroup.PARTY -> row.merchant
                    StatisticsGroup.ACCOUNT -> row.account.toString()
                }
                add(key, Fx.convert(row.amount, rate, currency))
            }
        }
        val result = buckets.entries.sortedBy { it.key }.map { (key, values) ->
            StatisticsRow(key, values.first.setScale(Fx.digits(currency)), values.second.setScale(Fx.digits(currency)),
                label = if (p.group == StatisticsGroup.CATEGORY) categoryAncestors(key).joinToString(" › ") else key)
        }.filter { p.includeZeros || it.income.signum() != 0 || it.expense.signum() != 0 }
        return StatisticsResult(currency, result.fold(BigDecimal.ZERO) { sum, row -> sum + row.income },
            result.fold(BigDecimal.ZERO) { sum, row -> sum + row.expense }, result)
    }
}
