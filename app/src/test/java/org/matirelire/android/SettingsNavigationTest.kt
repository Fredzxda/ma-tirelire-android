package org.matirelire.android

import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal

class SettingsNavigationTest {
    private fun model() = DemoViewModel().apply {
        restoreData(LedgerData(emptyList(), listOf("Synthetic"), listOf("Card"),
            listOf(BigDecimal.ZERO), null, accountNames = listOf("Synthetic account")))
    }
    @Test fun childAndCategoryBackNeverChangeLedger() {
        val m = model()
        val before = m.exportData()
        m.settingsSection = SettingsSection.BACKUPS
        m.settingsDetail = SettingsDetail.BACKUP_CONFIGURATION
        settingsBack(m)
        assertNull(m.settingsDetail)
        assertEquals(SettingsSection.BACKUPS, m.settingsSection)
        settingsBack(m)
        assertNull(m.settingsSection)
        assertEquals(before, m.exportData())
    }
    @Test fun creationBackReturnsToCatalogueAndDropsOnlyCreationDraft() {
        val m = model()
        m.settingsSection = SettingsSection.REFERENCES
        m.settingsDetail = SettingsDetail.CATEGORY_CREATE
        referenceMemory(m, "management-create-true-name") { "Draft" }
        referenceMemory(m, "dialog-selected-true") { "Synthetic" }
        settingsBack(m)
        assertEquals(SettingsDetail.CATEGORIES, m.settingsDetail)
        assertFalse("management-create-true-name" in m.referenceUiStates)
        assertTrue("dialog-selected-true" in m.referenceUiStates)
    }
    @Test fun lockingAndRestoringClearNavigationAndSensitiveUiState() {
        val m = model()
        val before = m.exportData()
        m.settingsSection = SettingsSection.REFERENCES
        m.settingsDetail = SettingsDetail.CATEGORIES
        referenceMemory(m, "dialog-selected-true") { "Synthetic" }
        assertEquals(before, m.exportData())
        m.clearSensitive()
        assertNull(m.settingsSection)
        assertNull(m.settingsDetail)
        assertTrue(m.referenceUiStates.isEmpty())
        m.settingsSection = SettingsSection.BACKUPS
        m.settingsDetail = SettingsDetail.RESTORE
        m.restoreData(before)
        assertNull(m.settingsSection)
        assertNull(m.settingsDetail)
        assertEquals(before, m.exportData())
    }
}
