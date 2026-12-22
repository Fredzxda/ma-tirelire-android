package org.matirelire.android

import java.time.LocalDate
import java.util.concurrent.CancellationException
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class AlertsTest {
    private val today = LocalDate.of(2026, 4, 4)
    private val settings = AlertSettings(enabled = true)

    @Test fun settingsRoundTripAndMissingKeysUseDefaults() {
        val saved = settings.copy(recurring = false, operations = false, leadDays = 30, hour = 23, minute = 59,
            thresholds = mapOf(0 to "-4.50", 1 to "120"))
        fun currency(account: Int) = if (account == 0) "EUR" else "JPY"
        assertEquals(saved, AlertSettings.decode(JSONObject(saved.encode().toString()), 0..1, ::currency))
        assertEquals(AlertSettings(), AlertSettings.decode(JSONObject(), 0..1, ::currency))
    }

    @Test fun settingsRejectUnsupportedRangesTypesAndThresholds() {
        listOf(
            JSONObject().put("leadDays", -1),
            JSONObject().put("hour", 24),
            JSONObject().put("minute", 1.5),
            JSONObject().put("enabled", "true"),
            JSONObject().put("thresholds", JSONArray()),
            JSONObject().put("unknown", true),
        ).forEach { invalid ->
            assertThrows(IllegalArgumentException::class.java) { AlertSettings.decode(invalid, 0..1) { "EUR" } }
        }
        listOf("0" to "1e2", "0" to "1.001", "0" to "1000000000000", "00" to "1", "2" to "1", "0" to 12)
            .forEach { (account, value) ->
                val json = JSONObject().put("thresholds", JSONObject().put(account, value))
                assertThrows(IllegalArgumentException::class.java) { AlertSettings.decode(json, 0..1) { "EUR" } }
            }
        val tooMany = JSONObject().apply { (0..50).forEach { put(it.toString(), "1") } }
        assertThrows(IllegalArgumentException::class.java) {
            AlertSettings.decode(JSONObject().put("thresholds", tooMany), 0..50) { "EUR" }
        }
    }

    @Test fun ordinaryRemindersAreLimitedToUnclearedDatesInTheLeadWindow() {
        val data = ledger(listOf(
            row(1, day = -1), row(2, day = 0), row(3, day = 2), row(4, day = 4),
            row(5, day = 1).copy(cleared = true), row(6, day = 0).copy(date = "04/04/26"),
        ), settings.copy(leadDays = 2))
        assertEquals(listOf(2L, 3L), AlertPlanner.summary(data, today).operations.map { it.id })
        val futureOnly = data.copy(transactions = listOf(row(1, day = -1), row(4, day = 4)))
        assertEquals(listOf(today.plusDays(2), today.plusDays(3), today.plusDays(4)),
            AlertPlanner.notificationDays(futureOnly, today, 5))
    }

    @Test fun thresholdsUseNativeBalancesAtEachDateAndExcludeUnconfirmedForecasts() {
        val rule = rule("series", day = 0)
        val data = ledger(listOf(
            row(1, day = -2, amount = "-30").copy(seriesId = rule.id, occurrence = 0, amountConfirmed = false),
            row(2, day = -1, amount = "-30").copy(seriesId = rule.id, occurrence = 1, amountConfirmed = false,
                readyToConfirm = true, cleared = true),
            row(3, day = 0, amount = "-80").copy(date = "bad date", seriesId = rule.id, occurrence = 2,
                amountConfirmed = false),
            row(4, day = 2, amount = "-20").copy(seriesId = rule.id, occurrence = 3, amountConfirmed = true),
            row(5, day = 4, amount = "20"),
            row(6, day = 3, amount = "-1").copy(account = 1),
        ), settings.copy(operations = false, recurring = false, thresholds = mapOf(0 to "100.00", 1 to "200")))
            .copy(rules = listOf(rule.copy(next = 4, confirmedThrough = 3)), accountCurrencies = listOf("EUR", "JPY"))
        assertTrue(AlertPlanner.summary(data, today).lowAccounts.isEmpty())
        assertEquals(listOf(0), AlertPlanner.summary(data, today.plusDays(2)).lowAccounts)
        assertEquals(listOf(0, 1), AlertPlanner.summary(data, today.plusDays(3)).lowAccounts)
        assertEquals(listOf(1), AlertPlanner.summary(data, today.plusDays(4)).lowAccounts)
        assertEquals(listOf(today.plusDays(2), today.plusDays(3), today.plusDays(4)),
            AlertPlanner.notificationDays(data, today, 5))

        val uncertain = data.copy(transactions = data.transactions + row(7, day = 0, amount = "80").copy(date = "bad date"))
        assertEquals(listOf(1), AlertPlanner.summary(uncertain, today.plusDays(3)).lowAccounts)
        assertEquals(listOf(today.plusDays(3), today.plusDays(4)),
            AlertPlanner.notificationDays(uncertain, today, 5))
    }

    @Test fun aTransferIsCountedOnceAndAnOverdueClearedOccurrenceIsExcluded() {
        val rule = rule("active", day = 10)
        val source = row(1, day = 1).copy(peerId = 2)
        val target = source.copy(id = 2, account = 1, amount = source.amount.negate(), peerId = 1)
        val overdue = row(3, day = -30).copy(seriesId = rule.id, occurrence = 0, amountConfirmed = false, cleared = true)
        val confirmed = row(4, day = 0).copy(seriesId = rule.id, occurrence = 1, amountConfirmed = true)
        val pending = overdue.copy(id = 5, date = today.minusWeeks(2).toString(), occurrence = 2, cleared = false)
        val data = ledger(listOf(target, source, overdue, confirmed, pending)).copy(rules = listOf(rule.copy(next = 3)))
        val summary = AlertPlanner.summary(data, today)
        assertEquals(listOf(pending, source), summary.operations)
        assertEquals(2, summary.total)
        val onlyCleared = data.copy(transactions = listOf(overdue))
        assertTrue(AlertPlanner.notificationDays(onlyCleared, today, 5).isEmpty())
        assertTrue(AlertPlanner.summaries(onlyCleared, today, 5).values.all { it.total == 0 })
        assertEquals(listOf(overdue), onlyCleared.transactions)
        assertTrue(!overdue.amountConfirmed)
    }

    @Test fun inactiveSeriesAndArchivedAccountsDoNotProduceAlerts() {
        val stopped = rule("stopped", day = 1).copy(active = false)
        val archived = rule("archived", day = 1).copy(account = 1)
        val data = ledger(listOf(
            row(1, day = 0).copy(account = 1),
            row(2, day = -2).copy(seriesId = stopped.id, occurrence = 0, amountConfirmed = false),
            row(3, day = 1).copy(account = 1, seriesId = archived.id, occurrence = 0, amountConfirmed = false),
        ), settings.copy(thresholds = mapOf(1 to "1000"))).copy(
            rules = listOf(stopped, archived), archivedAccounts = setOf(1),
        )
        assertEquals(0, AlertPlanner.summary(data, today).total)
        assertTrue(AlertPlanner.notificationDays(data, today).isEmpty())
    }

    @Test fun projectedAndDeferredOccurrencesAreUniqueAndDoNotAdvanceRules() {
        val todayRule = rule("today", day = 0).copy(target = 1)
        val deferredRule = rule("deferred", day = 2)
        val recordedRule = rule("recorded", day = 3)
        val deferred = row(1, day = 1).copy(seriesId = deferredRule.id, occurrence = 1, amountConfirmed = false)
        val recorded = row(2, day = 3).copy(seriesId = recordedRule.id, occurrence = 1, amountConfirmed = false)
        val rules = listOf(todayRule, deferredRule, recordedRule)
        val data = ledger(listOf(recorded)).copy(rules = rules, deferredForecasts = listOf(deferred))

        val summary = AlertPlanner.summary(data, today)
        assertEquals(listOf(recorded), summary.operations)
        assertEquals(listOf(todayRule.id, deferredRule.id), summary.upcoming.map { it.seriesId })
        assertEquals(listOf(today, today.plusDays(1)), summary.upcoming.map { it.date })
        assertEquals(listOf(1, null), summary.upcoming.map { it.otherAccount })
        assertTrue(AlertPlanner.notificationDays(data, today, 1).contains(today))
        assertEquals(rules, data.rules)
        assertEquals(listOf(deferred), data.deferredForecasts)
        assertEquals(listOf(recorded), data.transactions)
    }

    @Test fun clearedDeferredOccurrenceIsNotReprojectedAndFutureOccurrencesRemainEligible() {
        val series = rule("deferred", day = 0)
        val cleared = row(1, day = 0).copy(seriesId = series.id, occurrence = 1,
            amountConfirmed = false, cleared = true)
        val data = ledger().copy(rules = listOf(series), deferredForecasts = listOf(cleared))
        assertEquals(0, AlertPlanner.summary(data, today).total)
        assertEquals(listOf(today.plusDays(4), today.plusDays(5), today.plusDays(6), today.plusDays(7)),
            AlertPlanner.notificationDays(data, today, 8))
        assertEquals(listOf(series.id to 2),
            AlertPlanner.summary(data, today.plusDays(4)).upcoming.map { it.seriesId to it.index })
        assertEquals(listOf(cleared), data.deferredForecasts)
        assertEquals(listOf(series), data.rules)
    }

    @Test fun futureProjectionCoversAnOccurrenceAtTheLeadBoundaryOfTheLastDay() {
        val futureRule = rule("future", day = 59).copy(count = 2)
        val data = ledger(alertSettings = settings.copy(leadDays = 30)).copy(rules = listOf(futureRule))
        assertEquals(listOf(today.plusDays(29)), AlertPlanner.notificationDays(data, today))
        assertEquals(1, AlertPlanner.summary(data, today.plusDays(29)).total)
    }

    @Test fun notificationPlanningStopsWhenCancelledDuringEvaluation() {
        val data = ledger((1L..20L).map { row(it, day = 0) })
        val cancelled = CancellationException("Test cancellation")
        var checks = 0
        val thrown = assertThrows(CancellationException::class.java) {
            AlertPlanner.notificationDays(data, today) {
                checks++
                if (checks == 4) throw cancelled
            }
        }
        assertEquals(cancelled, thrown)
        assertEquals(4, checks)
    }

    @Test fun disabledSettingsKeepSummariesAndSchedulesEmpty() {
        val data = ledger(listOf(row(1, day = 0)), AlertSettings(thresholds = mapOf(0 to "200")))
        assertEquals(0, AlertPlanner.summary(data, today).total)
        assertTrue(AlertPlanner.notificationDays(data, today).isEmpty())
        assertThrows(IllegalArgumentException::class.java) { AlertPlanner.notificationDays(data, today, 31) }
    }

    private fun ledger(rows: List<DemoTransaction> = emptyList(), alertSettings: AlertSettings = settings) =
        LedgerData(rows, listOf("Example"), listOf("Card"), listOf("100".toBigDecimal(), "200".toBigDecimal()),
            draft = null, alertSettings = alertSettings)

    private fun row(id: Long, day: Long, amount: String = "-10") =
        DemoTransaction(id, 0, "Example", amount.toBigDecimal(), "Example", "Card", today.plusDays(day).toString())

    private fun rule(id: String, day: Long) =
        RecurringRule(id, today.plusDays(day).minusWeeks(1).toString(), RepeatFrequency.WEEK, 0, null,
            "-10".toBigDecimal(), "Example", "Example", "Card")
}
