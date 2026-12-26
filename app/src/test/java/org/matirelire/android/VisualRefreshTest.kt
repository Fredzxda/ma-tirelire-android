package org.matirelire.android

import java.math.BigDecimal
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class VisualRefreshTest {
    private fun model() = DemoViewModel().apply {
        restoreData(LedgerData(emptyList(), listOf("Food", "Other", "Unused"), listOf("Card", "Cash"),
            listOf(BigDecimal("0.00")), null, accountNames = listOf("Synthetic"),
            statisticsPreferences = StatisticsPreferences(setOf(0), "2026-12-01", "2026-12-31",
                category = "Food", payment = "Card")))
    }
    @Test fun referenceRenameReplacementAndRemovalKeepStatisticsFiltersCoherent() {
        val m = model()
        m.openStatistics()
        m.statisticsExpanded = setOf("category:Food")
        m.statisticsSelectedKey = "category:Food"
        assertTrue(m.saveReference(true, "Food", "Groceries", ReferenceOptions()))
        assertEquals("Groceries", m.statisticsPreferences!!.category)
        assertEquals("Groceries", m.statisticsDraft!!.category)
        assertEquals(setOf("category:Groceries"), m.statisticsExpanded)
        assertEquals("category:Groceries", m.statisticsSelectedKey)
        assertTrue(m.saveReference(false, "Card", "Debit", ReferenceOptions()))
        assertEquals("Debit", m.statisticsPreferences!!.payment)
        assertTrue(m.removeReference(true, "Groceries", "Other"))
        assertEquals("Other", m.statisticsPreferences!!.category)
        m.statisticsDraft = m.statisticsDraft!!.copy(category = "Unused")
        assertTrue(m.saveStatisticsPreferences())
        assertTrue(m.removeReference(true, "Unused", null))
        assertEquals("", m.statisticsPreferences!!.category)
        assertEquals("", m.statisticsDraft!!.category)
        assertEquals(m.statisticsPreferences, SnapshotCodec.decode(SnapshotCodec.encode(m.exportData())).statisticsPreferences)
    }
    @Test fun legacySettingsDestinationMigratesAndStatisticsDestinationRestores() {
        val source = model()
        var bytes = byteArrayOf()
        val navigation = NavigationResume()
        source.destination.intValue = 2
        navigation.capture(source) { bytes = it.copyOf() }
        val stats = model()
        NavigationResume().restore(stats) { bytes.copyOf() }
        assertEquals(2, stats.destination.intValue)
        assertNotNull(stats.statisticsDraft)
        val old = JSONObject(bytes.toString(Charsets.UTF_8)).put("version", 1).put("destination", 2)
        val settings = model()
        NavigationResume().restore(settings) { old.toString().toByteArray() }
        assertEquals(3, settings.destination.intValue)
        assertNull(settings.statisticsDraft)
    }
    @Test fun lockingDropsAllNewSensitiveViewState() {
        val m = model()
        m.openStatistics()
        m.statisticsExpanded = setOf("category:Food")
        m.statisticsSelectedKey = "category:Food"
        m.settingsSection = SettingsSection.BACKUPS
        m.setAccountProjectionDate("2026-12-31")
        m.clearSensitive()
        assertNull(m.statisticsDraft)
        assertNull(m.statisticsPreferences)
        assertNull(m.statisticsSelectedKey)
        assertTrue(m.statisticsExpanded.isEmpty())
        assertNull(m.settingsSection)
        assertNull(m.accountProjectionDate)
    }
}
