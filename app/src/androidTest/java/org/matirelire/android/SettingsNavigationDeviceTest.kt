package org.matirelire.android

import androidx.compose.material3.Text
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

/** Navigation and reference creation on synthetic data; no personal vault or controller. */
class SettingsNavigationDeviceTest {
    @get:Rule val ui = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private fun model() = DemoViewModel().apply {
        restoreData(LedgerData(emptyList(), listOf("Synthetic"), listOf("Card"),
            listOf(BigDecimal.ZERO), null, accountNames = listOf("Synthetic account")))
    }
    @Test fun eightCategoryHeadersInformationAndBackStayConsistent() {
        val m = model()
        val before = m.exportData()
        ui.setContent { AppTheme { SettingsNavigation(m) { section, _ -> Text(section.name) } } }
        for (section in SettingsSection.entries) {
            ui.onNodeWithTag("settings-overview").performScrollToNode(hasTestTag("settings-section-$section"))
            ui.onNodeWithTag("settings-section-$section").performClick()
            ui.onNodeWithTag("settings-header").assertIsDisplayed()
            ui.onNodeWithText(ui.activity.getString(section.titleRes)).assertIsDisplayed()
            ui.onNodeWithContentDescription(ui.activity.getString(R.string.balance_info)).performClick()
            ui.onNodeWithTag("settings-information-content").assertIsDisplayed()
            ui.onNodeWithText(ui.activity.getString(android.R.string.ok)).performClick()
            ui.onNodeWithContentDescription(ui.activity.getString(R.string.visual_back)).performClick()
            ui.onNodeWithTag("settings-overview").assertIsDisplayed()
            ui.runOnIdle { assertNull(m.settingsSection); assertEquals(before, m.exportData()) }
        }
    }
    @Test fun creationUsesChildPageAndReturnsToSelectedCatalogue() {
        val m = model()
        m.settingsSection = SettingsSection.REFERENCES
        ui.setContent { AppTheme { SettingsNavigation(m) { _, detail -> SettingsReferencesDestination(m, detail) } } }
        ui.onNodeWithTag("settings-categories").performClick()
        ui.onNodeWithTag("settings-reference-create").performClick()
        ui.runOnIdle { assertEquals(SettingsDetail.CATEGORY_CREATE, m.settingsDetail) }
        ui.onNodeWithTag("reference-create-name").performScrollTo().performTextInput("New synthetic")
        ui.onNodeWithTag("reference-create-confirm").performScrollTo().performClick()
        ui.runOnIdle {
            assertEquals(SettingsDetail.CATEGORIES, m.settingsDetail)
            assertTrue("New synthetic" in m.categories)
            assertEquals("New synthetic", referenceMemory(m, "dialog-selected-true") { "" }.value)
        }
        ui.onNodeWithContentDescription(ui.activity.getString(R.string.visual_back)).performClick()
        ui.onNodeWithTag("settings-references-body").assertIsDisplayed()
        ui.onNodeWithContentDescription(ui.activity.getString(R.string.visual_back)).performClick()
        ui.onNodeWithTag("settings-overview").assertIsDisplayed()
    }
}
