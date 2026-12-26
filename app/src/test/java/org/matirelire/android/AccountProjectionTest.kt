package org.matirelire.android

import java.math.BigDecimal
import java.time.LocalDate
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class AccountProjectionTest {
    private val today = LocalDate.of(2026, 12, 26)
    private fun row(id: Long, amount: String, date: String, account: Int = 0) =
        DemoTransaction(id, account, "Synthetic", amount.toBigDecimal(), "Food", "Card", date)
    private fun data(rows: List<DemoTransaction> = emptyList()) = LedgerData(rows, listOf("Food"), listOf("Card"),
        listOf("100.00".toBigDecimal(), "50.00".toBigDecimal()), null, accountNames = listOf("A", "B"))
    private fun amount(expected: String, actual: BigDecimal?) {
        assertNotNull(actual); assertEquals(0, expected.toBigDecimal().compareTo(actual!!))
    }

    @Test fun monthEndIsDefaultAndChosenDateChangesOnlyProjection() {
        val data = data(listOf(row(1, "-10.00", "2026-12-31"), row(2, "-20.00", "2027-01-02")))
        amount("140", AccountProjection.calculate(data, today, null).futureBalance)
        amount("120", AccountProjection.calculate(data, today, "2027-01-02").futureBalance)
        assertEquals(2, data.transactions.size)
        assertNull(data.accountProjectionDate)
        assertTrue(data.rules.isEmpty())
    }

    @Test fun archivedAccountsAreExcludedAndInternalTransferIsNotDoubleCounted() {
        val pair = listOf(row(1, "-10.00", "2026-12-30").copy(peerId = 2),
            row(2, "10.00", "2026-12-30", 1).copy(peerId = 1))
        val data = data(pair)
        amount("150", AccountProjection.calculate(data, today, null).futureBalance)
        amount("90", AccountProjection.calculate(data.copy(archivedAccounts = setOf(1)), today, null).futureBalance)
        assertEquals(ForecastIssue.INVALID_SELECTION,
            AccountProjection.calculate(data.copy(archivedAccounts = setOf(0, 1)), today, null).issue)
    }

    @Test fun singleForeignAccountIsConsolidatedInEurAndMissingRateIsUnavailable() {
        val data = data().copy(archivedAccounts = setOf(0), accountCurrencies = listOf("EUR", "USD"),
            localRates = mapOf("USD" to "0.9"))
        val result = AccountProjection.calculate(data, today, null)
        assertEquals("EUR", result.currency); amount("45", result.futureBalance)
        val missing = AccountProjection.calculate(data.copy(localRates = emptyMap()), today, null)
        assertEquals(ForecastIssue.MISSING_RATE, missing.issue)
        assertEquals("EUR", missing.currency); assertNull(missing.futureBalance)
    }

    @Test fun invalidPastAndTooDistantDatesNeverExposePartialBalances() {
        for (date in listOf("2026-02-30", "26/12/2026", "2026-12-25", today.plusDays(3651).toString())) {
            val result = AccountProjection.calculate(data(), today, date)
            assertEquals(date, ForecastIssue.INVALID_PERIOD, result.issue)
            assertNull(result.futureBalance); assertNull(result.todayBalance)
        }
    }

    @Test fun selectedDateRoundTripsAndOldSchema25PreferencesRemainReadable() {
        val selected = data().copy(accountProjectionDate = "2027-01-31")
        val encoded = SnapshotCodec.encode(selected)
        assertEquals(26, JSONObject(String(encoded, Charsets.UTF_8)).getInt("schema"))
        assertEquals(selected, SnapshotCodec.decode(encoded))
        val prefs = StatisticsPreferences(setOf(0), "2026-01-01", "2026-12-31")
        val json = JSONObject(String(SnapshotCodec.encode(data().copy(statisticsPreferences = prefs)), Charsets.UTF_8))
        json.put("schema", 25)
        listOf("metric", "view", "sort", "ascending", "category", "descendants", "payment", "party", "markedOnly")
            .forEach { json.getJSONObject("statisticsPreferences").remove(it) }
        val legacy = SnapshotCodec.decode(json.toString().toByteArray(Charsets.UTF_8))
        assertEquals(prefs, legacy.statisticsPreferences); assertNull(legacy.accountProjectionDate)
    }

    @Test fun storedDateTypesAndValuesAreStrictAndLockingClearsMemoryOnly() {
        for (value in listOf<Any>("", "2026-02-30", "26/12/2026", 123, JSONObject.NULL)) {
            val json = JSONObject(String(SnapshotCodec.encode(data().copy(accountProjectionDate = "2026-12-31")), Charsets.UTF_8))
            json.put("accountProjectionDate", value)
            assertTrue(runCatching { SnapshotCodec.decode(json.toString().toByteArray(Charsets.UTF_8)) }.isFailure)
        }
        assertTrue(runCatching { SnapshotCodec.encode(data().copy(accountProjectionDate = "invalid")) }.isFailure)
        val data = data().copy(accountProjectionDate = "2027-01-31")
        val model = DemoViewModel()
        model.restoreData(data)
        assertEquals("2027-01-31", model.accountProjectionDate)
        model.clearSensitive()
        assertNull(model.accountProjectionDate)
        model.restoreData(data)
        assertEquals("2027-01-31", model.accountProjectionDate)
    }
}
