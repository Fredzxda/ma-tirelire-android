package org.matirelire.android

import java.math.BigDecimal
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class ForecastBalancesTest {
    private val today = LocalDate.of(2026, 12, 23)
    private fun row(id: Long, amount: String, date: LocalDate = today, account: Int = 0,
        cleared: Boolean = false, marked: Boolean = false) =
        DemoTransaction(id, account, "Fixture", amount.toBigDecimal(), "Food", "Card", date.toString(),
            cleared = cleared, marked = marked)
    private fun ledger(rows: List<DemoTransaction> = emptyList()) =
        LedgerData(rows, listOf("Food"), listOf("Card"), listOf(BigDecimal("1000"), BigDecimal("200")), null,
            accountNames = listOf("Current", "Savings"))
    private fun rule() = RecurringRule("00000000-0000-0000-0000-000000000085", today.toString(), RepeatFrequency.WEEK, 0, null,
        BigDecimal("-100"), "Fixture", "Food", "Card")
    private fun calculate(data: LedgerData, mode: ForecastMode = ForecastMode.ALL,
        accounts: Set<Int> = setOf(0), days: Long = 30) =
        ForecastBalances.calculate(data, accounts, today, today.plusDays(days), mode)
    private fun amount(expected: String, actual: BigDecimal?) {
        assertNotNull(actual)
        assertEquals(0, expected.toBigDecimal().compareTo(actual!!))
    }

    @Test fun datedBalancesAndDailyMinimumIncludeOpeningButIgnoreBeyondEnd() {
        val data = ledger(listOf(row(1, "-100"), row(2, "-300", today.plusDays(2)),
            row(3, "100", today.plusDays(2)), row(4, "500", today.plusDays(3)),
            row(5, "-9999", today.plusDays(31))))
        val result = calculate(data)
        amount("900", result.todayBalance)
        amount("1200", result.futureBalance)
        amount("700", result.minimumBalance)
        assertEquals(today.plusDays(2), result.minimumDate)
        assertNull(result.issue)
    }

    @Test fun anticipationAndDeferredExactAmountsNeverDuplicateOrUseRevisedTemplate() {
        val first = row(1, "-100", today.plusDays(7)).copy(seriesId = "00000000-0000-0000-0000-000000000085", occurrence = 1, amountConfirmed = false)
        val deferred = row(2, "-125", today.plusDays(14)).copy(seriesId = "00000000-0000-0000-0000-000000000085", occurrence = 2, amountConfirmed = false)
        val data = ledger(listOf(first)).copy(deferredForecasts = listOf(deferred),
            rules = listOf(rule().copy(next = 3, amount = BigDecimal("-200"))))
        val before = SnapshotCodec.encode(data)
        amount("375", calculate(data).futureBalance) // -100 -125 -200 -200
        assertArrayEquals(before, SnapshotCodec.encode(data))
        val withoutAnticipation = data.copy(transactions = emptyList(), deferredForecasts = listOf(first, deferred))
        amount("375", calculate(withoutAnticipation).futureBalance)
    }

    @Test fun consumedDeletedOccurrenceIsNotRecreatedAndRecordedKeysAreAccountSpecific() {
        val data = ledger().copy(rules = listOf(rule().copy(next = 3)))
        amount("800", calculate(data).futureBalance)
        val oneSide = row(1, "-100", today.plusDays(7)).copy(seriesId = "00000000-0000-0000-0000-000000000085", occurrence = 1)
        val transfer = rule().copy(target = 1, count = 2)
        val transferData = ledger(listOf(oneSide)).copy(rules = listOf(transfer))
        amount("300", calculate(transferData, accounts = setOf(1)).futureBalance)
        amount("1200", calculate(transferData, accounts = setOf(0, 1)).futureBalance)
    }

    @Test fun modesAreUnionWithoutDoubleCountingAndExcludeVirtualForecasts() {
        val data = ledger(listOf(row(1, "-10", cleared = true), row(2, "-20", marked = true),
            row(3, "-30", cleared = true, marked = true))).copy(rules = listOf(rule()))
        amount("960", calculate(data, ForecastMode.CLEARED).futureBalance)
        amount("950", calculate(data, ForecastMode.MARKED).futureBalance)
        amount("940", calculate(data, ForecastMode.CLEARED_OR_MARKED).futureBalance)
        amount("540", calculate(data).futureBalance)
    }

    @Test fun dueUnconfirmedAndVirtualBacklogAreSeparateFromConfirmedBalance() {
        val due = row(1, "-100").copy(seriesId = "00000000-0000-0000-0000-000000000085", occurrence = 0, amountConfirmed = false)
        val data = ledger(listOf(due, row(2, "-10"))).copy(rules = listOf(rule().copy(
            anchor = today.minusWeeks(2).toString(), next = 1, count = 3)))
        val result = calculate(data)
        amount("690", result.todayBalance)
        amount("990", result.confirmedBalance)
    }

    @Test fun mixedCurrencyUsesNativeTransferAmountsAndRequiresAllRates() {
        val data = ledger().copy(accountCurrencies = listOf("USD", "EUR"),
            localRates = mapOf("USD" to "0.9"),
            rules = listOf(rule().copy(target = 1, targetAmount = BigDecimal("90"), count = 2)))
        amount("1100", calculate(data, accounts = setOf(0, 1)).futureBalance)
        amount("900", calculate(data).futureBalance)
        assertEquals("USD", calculate(data).currency)
        val missing = calculate(data.copy(localRates = emptyMap()), accounts = setOf(0, 1))
        assertEquals(ForecastIssue.MISSING_RATE, missing.issue)
        assertNull(missing.futureBalance)
    }

    @Test fun invalidDatesSelectionAndPeriodNeverReturnMisleadingBalances() {
        val data = ledger(listOf(row(1, "-10").copy(date = "23/12/26")))
        assertEquals(ForecastIssue.UNDATED_TRANSACTION, calculate(data).issue)
        assertEquals(ForecastIssue.INVALID_SELECTION, calculate(data, accounts = emptySet()).issue)
        assertEquals(ForecastIssue.INVALID_PERIOD, calculate(data, days = -1).issue)
        assertEquals(ForecastIssue.INVALID_PERIOD, calculate(data, days = 3651).issue)
        assertNull(calculate(data).minimumBalance)
    }

    @Test fun archivedSeriesDoNotProjectButTheirRecordedEntriesRemain() {
        val data = ledger(listOf(row(1, "-50", today.plusDays(1)))).copy(
            archivedAccounts = setOf(0), rules = listOf(rule()))
        amount("950", calculate(data).futureBalance)
    }

    @Test fun projectionBudgetAndCancellationAreExplicit() {
        val longPast = rule().copy(anchor = "0001-01-01", next = 1)
        assertEquals(ForecastIssue.PROJECTION_LIMIT, calculate(ledger().copy(rules = listOf(longPast))).issue)
        try {
            ForecastBalances.calculate(ledger(listOf(row(1, "-1"))), setOf(0), today, today) {
                throw java.util.concurrent.CancellationException()
            }
            fail("Cancellation must propagate")
        } catch (_: java.util.concurrent.CancellationException) { }
    }
}
