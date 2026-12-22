package org.matirelire.android

import java.math.BigDecimal
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import org.json.JSONObject

internal data class AlertSettings(
    val enabled: Boolean = false,
    val recurring: Boolean = true,
    val operations: Boolean = true,
    val leadDays: Int = 3,
    val hour: Int = 9,
    val minute: Int = 0,
    val thresholds: Map<Int, String> = emptyMap(),
) {
    init {
        require(leadDays in 0..30 && hour in 0..23 && minute in 0..59)
        require(thresholds.size <= MAX_THRESHOLDS && thresholds.all { (account, value) ->
            account >= 0 && decimal.matches(value) && (!value.startsWith("-") || value.toBigDecimal().signum() != 0)
        })
    }

    fun validate(accounts: IntRange, currency: (Int) -> String) {
        require(thresholds.all { (account, value) ->
            account in accounts && Fx.validAmount(value.toBigDecimal(), currency(account))
        })
    }

    fun encode(): JSONObject = JSONObject()
        .put("enabled", enabled)
        .put("recurring", recurring)
        .put("operations", operations)
        .put("leadDays", leadDays)
        .put("hour", hour)
        .put("minute", minute)
        .put("thresholds", JSONObject().apply {
            thresholds.toSortedMap().forEach { (account, value) -> put(account.toString(), value) }
        })

    companion object {
        private const val MAX_THRESHOLDS = 50
        private val decimal = Regex("-?(0|[1-9][0-9]{0,11})([.][0-9]{1,3})?")
        private val keys = setOf("enabled", "recurring", "operations", "leadDays", "hour", "minute", "thresholds")

        fun decode(json: JSONObject, accounts: IntRange, currency: (Int) -> String): AlertSettings {
            require(json.length() <= keys.size && json.keys().asSequence().all { it in keys })
            val defaults = AlertSettings()
            val thresholdsJson = json.valueOrDefault("thresholds", JSONObject())
            require(thresholdsJson.length() <= MAX_THRESHOLDS)
            val thresholds = thresholdsJson.keys().asSequence().associate { key ->
                val account = requireNotNull(key.toIntOrNull())
                require(account.toString() == key && account in accounts)
                account to requireNotNull(thresholdsJson.opt(key) as? String)
            }
            return AlertSettings(
                enabled = json.valueOrDefault("enabled", defaults.enabled),
                recurring = json.valueOrDefault("recurring", defaults.recurring),
                operations = json.valueOrDefault("operations", defaults.operations),
                leadDays = json.valueOrDefault("leadDays", defaults.leadDays),
                hour = json.valueOrDefault("hour", defaults.hour),
                minute = json.valueOrDefault("minute", defaults.minute),
                thresholds = thresholds,
            ).also { it.validate(accounts, currency) }
        }

        private inline fun <reified T : Any> JSONObject.valueOrDefault(key: String, default: T): T =
            if (has(key)) requireNotNull(opt(key) as? T) else default
    }
}

internal data class AlertSummary(
    val operations: List<DemoTransaction>,
    val upcoming: List<UpcomingOccurrence>,
    val lowAccounts: List<Int>,
) {
    val total get() = operations.size + upcoming.size + lowAccounts.size
}

internal object AlertPlanner {
    fun notificationDays(
        data: LedgerData, today: LocalDate, days: Int = 30, checkCancelled: () -> Unit = {},
    ): List<LocalDate> {
        checkCancelled()
        require(days in 1..30)
        if (!data.alertSettings.enabled) return emptyList()
        val evaluation = prepare(data, today, days, checkCancelled)
        return (0 until days).mapNotNull { offset ->
            checkCancelled()
            val date = today.plusDays(offset.toLong())
            date.takeIf {
                evaluation.operations.any {
                    checkCancelled()
                    date in it.window
                } || evaluation.upcoming.any {
                    checkCancelled()
                    date in it.window
                } ||
                    evaluation.lowAccounts[offset].isNotEmpty()
            }
        }
    }

    fun summary(data: LedgerData, today: LocalDate): AlertSummary {
        if (!data.alertSettings.enabled) return AlertSummary(emptyList(), emptyList(), emptyList())
        val evaluation = prepare(data, today, 1)
        return AlertSummary(
            evaluation.operations.filter { today in it.window }.map { it.value }
                .sortedWith(compareBy<DemoTransaction> { it.date }.thenBy { it.id }),
            evaluation.upcoming.filter { today in it.window }.map { it.value }
                .sortedWith(compareBy<UpcomingOccurrence> { it.date }.thenBy { it.seriesId }.thenBy { it.index }),
            evaluation.lowAccounts.single(),
        )
    }

    /** One evaluation for encrypted notification membership, without changing notificationDays. */
    fun summaries(data: LedgerData, today: LocalDate, days: Int): Map<LocalDate, AlertSummary> {
        require(days in 1..30)
        if (!data.alertSettings.enabled) return emptyMap()
        val evaluation = prepare(data, today, days)
        return (0 until days).associate { offset ->
            val date = today.plusDays(offset.toLong())
            date to AlertSummary(evaluation.operations.filter { date in it.window }.map { it.value },
                evaluation.upcoming.filter { date in it.window }.map { it.value }, evaluation.lowAccounts[offset])
        }
    }

    private data class Reminder<T>(val value: T, val window: ClosedRange<LocalDate>)

    private data class Evaluation(
        val operations: List<Reminder<DemoTransaction>>,
        val upcoming: List<Reminder<UpcomingOccurrence>>,
        val lowAccounts: List<List<Int>>,
    )

    private fun DemoTransaction.occurrenceKey(): Pair<String, Int>? =
        seriesId?.let { series -> occurrence?.let { series to it } }

    private fun prepare(
        data: LedgerData, today: LocalDate, days: Int, checkCancelled: () -> Unit = {},
    ): Evaluation {
        checkCancelled()
        val settings = data.alertSettings
        val lastDay = today.plusDays(days.toLong() - 1)
        val lead = settings.leadDays.toLong()
        val lastDueDate = lastDay.plusDays(lead)
        val activeAccounts = data.openings.indices.toSet() - data.archivedAccounts
        val rules = if (settings.recurring) data.rules.filter {
            checkCancelled()
            it.active && it.account in activeAccounts && (it.target == null || it.target in activeAccounts)
        } else emptyList()
        val activeSeries = rules.mapTo(hashSetOf()) {
            checkCancelled()
            it.id
        }
        val peerAccounts = (data.transactions.asSequence() + data.deferredForecasts.asSequence()).filter {
            checkCancelled()
            it.peerId != null
        }.associate { it.id to it.account }
        fun eligible(row: DemoTransaction): Boolean = row.account in activeAccounts &&
            (row.peerId == null || (row.id < row.peerId && peerAccounts[row.peerId] in activeAccounts))

        val operations = data.transactions.mapNotNull { row ->
            checkCancelled()
            if (!eligible(row) || row.cleared) return@mapNotNull null
            val recordedSeries = row.seriesId != null
            if (recordedSeries && (row.seriesId !in activeSeries || row.amountConfirmed)) return@mapNotNull null
            if (!recordedSeries && !settings.operations) return@mapNotNull null
            val date = OperationDates.parse(row.date) ?: return@mapNotNull null
            if (date > lastDueDate || (!recordedSeries && date < today)) return@mapNotNull null
            val lastReminder = if (recordedSeries) lastDay else date
            Reminder(row, date.minusDays(lead)..lastReminder)
        }

        val upcoming = buildList {
            if (rules.isEmpty()) return@buildList
            val recorded = data.transactions.mapNotNullTo(hashSetOf()) {
                checkCancelled()
                it.occurrenceKey()
            }
            for (row in data.deferredForecasts) {
                checkCancelled()
                val key = row.occurrenceKey() ?: continue
                val date = OperationDates.parse(row.date)
                if (!eligible(row) || !recorded.add(key) || key.first !in activeSeries ||
                    row.cleared || row.amountConfirmed || date == null || date > lastDueDate) continue
                val item = UpcomingOccurrence(key.first, key.second, date, row.description, row.amount, row.peerId?.let(peerAccounts::get))
                add(Reminder(item, date.minusDays(lead)..lastDay))
            }
            // Count deferred rows even when their date is outside the evaluation window.
            data.deferredForecasts.mapNotNullTo(recorded) {
                checkCancelled()
                it.occurrenceKey()
            }
            val projectionStarts = generateSequence(today.minusDays(1)) { it.plusDays(30) }
                .takeWhile { it < lastDueDate }.toList()
            val rulesByAccount = rules.groupBy {
                checkCancelled()
                it.account
            }
            for ((account, sourceRules) in rulesByAccount) {
                // At most five weekly occurrences per rule per window, below the projection cap per batch.
                for (batch in sourceRules.chunked(100)) {
                    for (start in projectionStarts) {
                        checkCancelled()
                        val projected = UpcomingOccurrences.project(batch, account, start, 30)
                        for (item in projected.items) {
                            checkCancelled()
                            if (item.date <= lastDueDate && recorded.add(item.seriesId to item.index)) {
                                add(Reminder(item, item.date.minusDays(lead)..item.date))
                            }
                        }
                    }
                }
            }
        }

        val lowAccounts = balancesBelowThreshold(data, activeAccounts, today, lastDay, days, checkCancelled)
        return Evaluation(operations, upcoming, lowAccounts)
    }

    private fun balancesBelowThreshold(
        data: LedgerData, activeAccounts: Set<Int>, today: LocalDate, lastDay: LocalDate, days: Int,
        checkCancelled: () -> Unit,
    ): List<List<Int>> {
        checkCancelled()
        val lowAccounts = List(days) { mutableListOf<Int>() }
        val thresholds = data.alertSettings.thresholds.filterKeys { it in activeAccounts }.toSortedMap()
        val changes = thresholds.mapValuesTo(mutableMapOf()) { Array(days) { BigDecimal.ZERO } }
        if (changes.isEmpty()) return lowAccounts

        for (row in data.transactions) {
            checkCancelled()
            val dailyChanges = changes[row.account] ?: continue
            if (row.seriesId != null && !row.amountConfirmed) continue
            val date = OperationDates.parse(row.date)
            if (date == null) {
                // An undated amount makes each balance comparison for this account uncertain.
                changes.remove(row.account)
                continue
            }
            if (date > lastDay) continue
            val offset = ChronoUnit.DAYS.between(today, date).coerceAtLeast(0).toInt()
            dailyChanges[offset] += row.amount
        }
        for ((account, threshold) in thresholds) {
            checkCancelled()
            val dailyChanges = changes[account] ?: continue
            val minimum = threshold.toBigDecimal()
            var balance = data.openings[account]
            dailyChanges.forEachIndexed { day, change ->
                checkCancelled()
                balance += change
                if (balance < minimum) lowAccounts[day].add(account)
            }
        }
        return lowAccounts
    }
}
