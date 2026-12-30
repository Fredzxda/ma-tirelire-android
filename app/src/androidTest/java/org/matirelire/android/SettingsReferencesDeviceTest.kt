package org.matirelire.android

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import java.math.BigDecimal
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class SettingsReferencesDeviceTest {
    @get:Rule val ui = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    @Test fun portraitCatalogueKeepsTreeAndEditorReachable() = exercise(false)
    @Test fun landscapeLargeTextKeepsTreeAndEditorReachable() = exercise(true)
    private fun exercise(landscape: Boolean) {
        val orientation = if (landscape) Configuration.ORIENTATION_LANDSCAPE else Configuration.ORIENTATION_PORTRAIT
        ui.runOnUiThread { ui.activity.requestedOrientation = if (landscape) ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT }
        ui.waitUntil(10_000) { ui.activity.resources.configuration.orientation == orientation }
        val model = DemoViewModel().apply {
            restoreData(LedgerData(emptyList(), (0..39).map { "Synthetic $it" }, listOf("Card"),
                listOf(BigDecimal.ZERO), null, accountNames = listOf("Synthetic")))
        }
        var creationParent: String? = null
        ui.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, if (landscape) 1.5f else 1f)) {
                AppTheme { ReferenceManagementPage(model, true) { creationParent = it } }
            }
        }
        ui.onNodeWithTag("management-categories-tree").performScrollToNode(hasTestTag("management-categories-select-Synthetic 39"))
        ui.onNodeWithTag("management-categories-select-Synthetic 39").performClick()
        ui.onNodeWithTag("reference-editor").performScrollToNode(hasText(ui.activity.getString(R.string.save)))
        ui.onNodeWithText(ui.activity.getString(R.string.save)).assertIsDisplayed()
        ui.onNodeWithTag("settings-reference-create").performClick()
        ui.runOnIdle {
            assertEquals("Synthetic 39", creationParent)
            assertTrue(model.transactions.isEmpty())
            assertEquals(40, model.categories.size)
        }
    }
}
