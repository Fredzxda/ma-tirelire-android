package org.matirelire.android

import java.math.BigDecimal
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class StatisticsPreferencesTest {
    private val preferences = StatisticsPreferences(setOf(0, 2), "2026-01-01", "2026-12-31",
        StatisticsGroup.PERIOD, StatisticsInterval.QUARTER, true, 2, true,
        metric = StatisticsMetric.NET, view = StatisticsView.TABLE, sort = StatisticsSort.INCOME,
        ascending = true, category = "Food", descendants = false, payment = "Card", party = "Synthetic", markedOnly = true)
    private fun ledger() = LedgerData(emptyList(), listOf("Food"), listOf("Card"),
        List(3) { BigDecimal("0.00") }, null, accountNames = listOf("A", "B", "C"))

    @Test fun encryptedSnapshotPayloadRoundTripsAllPreferences() {
        val data = ledger().copy(statisticsPreferences = preferences)
        val bytes = SnapshotCodec.encode(data)
        assertEquals(26, JSONObject(String(bytes, Charsets.UTF_8)).getInt("schema"))
        assertEquals(data, SnapshotCodec.decode(bytes))
    }

    @Test fun legacyPreferencesDefaultNewOptionalFieldsAndRejectMalformedOnes() {
        val json = StatisticsPreferencesCodec.encode(preferences)
        listOf("metric", "view", "sort", "ascending", "category", "descendants", "payment", "party", "markedOnly").forEach { json.remove(it) }
        val decoded = StatisticsPreferencesCodec.decode(json, 0..2)
        assertEquals(StatisticsMetric.EXPENSE, decoded.metric)
        assertEquals(StatisticsView.PIE, decoded.view)
        assertEquals(StatisticsSort.EXPENSE, decoded.sort)
        assertFalse(decoded.ascending); assertTrue(decoded.descendants); assertFalse(decoded.markedOnly)
        assertEquals("", decoded.category); assertEquals("", decoded.payment); assertEquals("", decoded.party)
        for ((key, invalid) in listOf("metric" to "BAD", "view" to 3, "sort" to "BAD",
            "ascending" to "true", "descendants" to 1, "markedOnly" to "false",
            "category" to 1, "payment" to JSONObject.NULL, "party" to "x".repeat(101))) {
            val corrupted = JSONObject(json.toString()).put(key, invalid)
            assertTrue(key, runCatching { StatisticsPreferencesCodec.decode(corrupted, 0..2) }.isFailure)
        }
    }

    @Test fun olderSnapshotsKeepDefaultAbsenceOfPreferences() {
        val data = ledger()
        val bytes = SnapshotCodec.encode(data)
        assertTrue(JSONObject(String(bytes, Charsets.UTF_8)).getInt("schema") < 25)
        assertNull(SnapshotCodec.decode(bytes).statisticsPreferences)
    }

    @Test fun malformedPreferencesAreRejectedInsteadOfCoerced() {
        val changes: List<(JSONObject) -> Unit> = listOf(
            { it.put("accounts", JSONArray()) },
            { it.put("accounts", JSONArray(listOf(0, 0))) },
            { it.put("accounts", JSONArray(listOf(3))) },
            { it.put("accounts", JSONArray(listOf("0"))) },
            { it.put("from", "2026-02-30") },
            { it.put("until", "2025-01-01") },
            { it.put("until", "2040-01-01") },
            { it.put("group", "UNKNOWN") },
            { it.put("interval", "UNKNOWN") },
            { it.put("valueDates", "true") },
            { it.put("includeZeros", 1) },
            { it.put("categoryDepth", 3) },
            { it.remove("until") }
        )
        for (change in changes) {
            val json = StatisticsPreferencesCodec.encode(preferences)
            change(json)
            assertTrue(runCatching { StatisticsPreferencesCodec.decode(json, 0..2) }.isFailure)
        }
    }

    @Test fun deletingAccountRemapsSelectionAndPreservesPeriodAndOptions() {
        val model = DemoViewModel()
        model.restoreData(ledger().copy(statisticsPreferences = preferences))
        assertTrue(model.deleteAccount(1))
        assertEquals(preferences.copy(accounts = setOf(0, 1)), model.exportData().statisticsPreferences)
        assertEquals(model.exportData(), SnapshotCodec.decode(SnapshotCodec.encode(model.exportData())))
    }

    @Test fun deletingOnlySelectedAccountClearsPreferences() {
        val model = DemoViewModel()
        model.restoreData(ledger().copy(statisticsPreferences = preferences.copy(accounts = setOf(1))))
        assertTrue(model.deleteAccount(1))
        assertNull(model.exportData().statisticsPreferences)
    }

    @Test fun lockingClearsPreferencesAndRestoreRecoversThem() {
        val data = ledger().copy(statisticsPreferences = preferences)
        val model = DemoViewModel()
        model.restoreData(data)
        model.clearSensitive()
        assertNull(model.exportData().statisticsPreferences)
        model.restoreData(data)
        assertEquals(preferences, model.exportData().statisticsPreferences)
    }
}
