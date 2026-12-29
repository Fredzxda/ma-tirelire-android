package org.matirelire.android

import java.math.BigDecimal
import java.time.LocalDate
import java.time.DayOfWeek
import java.time.temporal.TemporalAdjusters

internal enum class StatisticsGroup { PERIOD, CATEGORY, PAYMENT, PARTY, ACCOUNT }
internal enum class StatisticsInterval { DAY, WEEK, BIWEEK, MONTH, QUARTER, YEAR }
internal enum class StatisticsMetric { EXPENSE, INCOME, NET }
internal enum class StatisticsView { PIE, BARS, TABLE }
internal enum class StatisticsSort { NAME, EXPENSE, INCOME, NET }
internal data class StatisticsPreferences(
    val accounts: Set<Int> = emptySet(),
    val from: String = "",
    val until: String = "",
    val group: StatisticsGroup = StatisticsGroup.CATEGORY,
    val interval: StatisticsInterval = StatisticsInterval.MONTH,
    val valueDates: Boolean = false,
    val categoryDepth: Int = 0,
    val includeZeros: Boolean = false,
    val metric: StatisticsMetric = StatisticsMetric.EXPENSE,
    val view: StatisticsView = StatisticsView.PIE,
    val sort: StatisticsSort = StatisticsSort.EXPENSE,
    val ascending: Boolean = false,
    val category: String = "",
    val descendants: Boolean = true,
    val payment: String = "",
    val party: String = "",
    val markedOnly: Boolean = false,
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
            StatisticsInterval.BIWEEK -> LocalDate.of(1970, 1, 5).let { anchor ->
                anchor.plusDays(Math.floorDiv(java.time.temporal.ChronoUnit.DAYS.between(anchor, date), 14) * 14)
            }
            StatisticsInterval.MONTH -> date.withDayOfMonth(1)
            StatisticsInterval.QUARTER -> date.withMonth((date.monthValue - 1) / 3 * 3 + 1).withDayOfMonth(1)
            StatisticsInterval.YEAR -> date.withDayOfYear(1)
        }
        fun next(date: LocalDate): LocalDate = when (p.interval) {
            StatisticsInterval.DAY -> date.plusDays(1)
            StatisticsInterval.WEEK -> date.plusWeeks(1)
            StatisticsInterval.BIWEEK -> date.plusWeeks(2)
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
        fun acceptsCategory(name: String) = p.category.isEmpty() || name == p.category ||
            (p.descendants && p.category in categoryAncestors(name))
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
                StatisticsGroup.CATEGORY -> data.categories.filter(::acceptsCategory).forEach { zero(category(it)) }
                StatisticsGroup.PAYMENT -> data.payments.filter { p.payment.isEmpty() || it == p.payment }.forEach(::zero)
                StatisticsGroup.ACCOUNT -> p.accounts.sorted().forEach { zero(it.toString()) }
                StatisticsGroup.PARTY -> rows.filter { it.account in p.accounts && (p.party.isEmpty() || it.merchant == p.party) }.map { it.merchant }.distinct().forEach(::zero)
                StatisticsGroup.PERIOD -> Unit
            }
        }
        for (row in rows) {
            checkCancelled()
            if (row.account !in p.accounts || row.peerId != null || (p.markedOnly && !row.marked) ||
                (p.payment.isNotEmpty() && row.payment != p.payment) ||
                (p.party.isNotEmpty() && row.merchant != p.party)) continue
            val dateText = if (p.valueDates && row.bank.valueDate.isNotEmpty()) row.bank.valueDate else row.date
            val date = OperationDates.forOrdering(dateText) ?: return unavailable(StatisticsIssue.UNDATED_TRANSACTION)
            if (date < from || date > until) continue
            val rate = rates.getValue(row.account)
            fun key(name: String) = when (p.group) {
                StatisticsGroup.PERIOD -> period(date).toString()
                StatisticsGroup.CATEGORY -> category(name)
                StatisticsGroup.PAYMENT -> row.payment
                StatisticsGroup.PARTY -> row.merchant
                StatisticsGroup.ACCOUNT -> row.account.toString()
            }
            if (row.splits.isNotEmpty()) {
                // Allocate rounding before filtering: identical shares in every grouping.
                var cumulative = BigDecimal.ZERO
                var converted = BigDecimal.ZERO
                for (line in row.splits) {
                    cumulative += if (row.amount.signum() < 0) line.amount.negate() else line.amount
                    val nextConverted = Fx.convert(cumulative, rate, currency)
                    if (acceptsCategory(line.category)) add(key(line.category), nextConverted - converted)
                    converted = nextConverted
                }
            } else if (acceptsCategory(row.category)) {
                add(key(row.category), Fx.convert(row.amount, rate, currency))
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

/** Presentation keys are tagged to distinguish a category from its direct-amount detail. */
internal data class StatisticsDisplayRow(
    val key: String, val label: String, val income: BigDecimal, val expense: BigDecimal,
    val parent: String? = null, val depth: Int = 0, val expandable: Boolean = false,
    val isDirect: Boolean = false,
) {
    val net: BigDecimal get() = income - expense
    fun barValue(metric: StatisticsMetric): BigDecimal =
        if (metric == StatisticsMetric.EXPENSE) expense.negate() else metricValue(metric)
    fun pieMagnitude(metric: StatisticsMetric): BigDecimal = metricValue(metric).abs()
    fun metricValue(metric: StatisticsMetric): BigDecimal = when (metric) {
        StatisticsMetric.EXPENSE -> expense
        StatisticsMetric.INCOME -> income
        StatisticsMetric.NET -> net
    }
}

internal object StatisticsPresentation {
    private fun sorted(rows: List<StatisticsDisplayRow>, p: StatisticsPreferences): List<StatisticsDisplayRow> {
        val comparator = Comparator<StatisticsDisplayRow> { a, b ->
            val primary = when (p.sort) {
                StatisticsSort.NAME -> a.label.compareTo(b.label, ignoreCase = true)
                StatisticsSort.EXPENSE -> a.expense.compareTo(b.expense)
                StatisticsSort.INCOME -> a.income.compareTo(b.income)
                StatisticsSort.NET -> a.net.compareTo(b.net)
            }
            val ordered = if (p.ascending) primary else -primary
            if (ordered != 0) ordered else a.label.compareTo(b.label).takeIf { it != 0 } ?: a.key.compareTo(b.key)
        }
        return rows.sortedWith(comparator)
    }

    fun roots(data: LedgerData, result: StatisticsResult, p: StatisticsPreferences): List<StatisticsDisplayRow> =
        tree(data, result, p, emptySet())

    fun tree(data: LedgerData, result: StatisticsResult, p: StatisticsPreferences,
        expanded: Set<String>): List<StatisticsDisplayRow> {
        if (result.issue != null) return emptyList()
        if (p.group != StatisticsGroup.CATEGORY) return sorted(result.rows.map {
            val label = if (p.group == StatisticsGroup.ACCOUNT)
                it.key.toIntOrNull()?.let { index -> data.accountNames.getOrNull(index) } ?: it.label else it.label
            StatisticsDisplayRow(it.key, label, it.income, it.expense)
        }, p)
        val totals = linkedMapOf<String, Pair<BigDecimal, BigDecimal>>()
        val direct = result.rows.associateBy { it.key }
        val parents = mutableMapOf<String, String?>()
        for (row in result.rows) {
            var name: String? = row.key
            val visited = mutableSetOf<String>()
            while (name != null && visited.add(name)) {
                val previous = totals[name] ?: (BigDecimal.ZERO to BigDecimal.ZERO)
                totals[name] = previous.first + row.income to previous.second + row.expense
                val parent = data.referenceOptions[ReferenceCatalog.key(true, name)]?.parent
                parents[name] = parent
                name = parent
            }
        }
        fun key(name: String) = "category:" + name
        val children = totals.keys.groupBy { parents[it] }
        fun display(name: String, depth: Int): StatisticsDisplayRow {
            val value = totals.getValue(name)
            return StatisticsDisplayRow(key(name), name, value.first, value.second,
                parents[name]?.let(::key), depth, children[name].orEmpty().isNotEmpty())
        }
        val output = mutableListOf<StatisticsDisplayRow>()
        fun visit(row: StatisticsDisplayRow) {
            output.add(row)
            if (!row.expandable || row.key !in expanded) return
            val name = row.key.removePrefix("category:")
            val details = children[name].orEmpty().map { display(it, row.depth + 1) }.toMutableList()
            direct[name]?.takeIf { p.includeZeros || it.income.signum() != 0 || it.expense.signum() != 0 }?.let {
                details.add(StatisticsDisplayRow("direct:" + name, name, it.income, it.expense,
                    row.key, row.depth + 1, isDirect = true))
            }
            sorted(details, p).forEach(::visit)
        }
        sorted(children[null].orEmpty().map { display(it, 0) }, p).forEach(::visit)
        return output
    }
}
