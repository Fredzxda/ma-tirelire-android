package org.matirelire.android

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import java.math.BigDecimal
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** Only synthetic snapshots; never opens or changes a personal vault. */
class CsvImportDeviceTest {
    @get:Rule val ui = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    @Test fun csvPortraitPreviewDecisionsAndLockClearSensitiveState() = exercise(false)
    @Test fun csvLandscapeLargeTextKeepsPreviewAndFinalActionsReachable() = exercise(true)
    private fun exercise(landscape: Boolean) {
        val orientation = if (landscape) Configuration.ORIENTATION_LANDSCAPE else Configuration.ORIENTATION_PORTRAIT
        ui.runOnUiThread {
            ui.activity.requestedOrientation = if (landscape) ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            ui.activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        ui.waitUntil(10_000) { ui.activity.resources.configuration.orientation == orientation }
        val today = LocalDate.now()
        val existing = DemoTransaction(1, 0, "Manual synthetic", BigDecimal("-12.00"), "Food", "Card", today.toString(), true)
        val data = LedgerData(listOf(existing), listOf("Food"), listOf("Card"), listOf(BigDecimal.ZERO), null,
            accountNames = listOf("Synthetic account"))
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        val c = CsvImportCoordinator(ui.activity, scope)
        var backupRequests = 0
        var committed: CsvImportResult? = null
        ui.runOnIdle {
            c.open(data, 0)
            c.profile = CsvImportProfile(datePattern = "uuuu-MM-dd")
            c.start = today.minusDays(1)
            c.end = today
            c.acceptContent(("date;label;amount\n" +
                "$today;Bank synthetic;-12,00\n" +
                "$today;New synthetic;-7,00\n" +
                "${today.minusDays(2)};Outside synthetic;-3,00\n").toByteArray())
        }
        ui.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, if (landscape) 1.5f else 1f)) {
                AppTheme {
                    if (c.active) CsvImportDialog(c, data, { backupRequests++ },
                        { plan, decisions -> committed = CsvImport.apply(plan, data, decisions) })
                }
            }
        }
        fun reach(tag: String) {
            ui.onNodeWithTag("import-scroll").performScrollToNode(hasTestTag(tag))
            ui.onNodeWithTag(tag).assertIsDisplayed()
        }
        try {
            reach("import-from")
            reach("import-until")
            reach("import-preview")
            ui.onNodeWithTag("import-preview").performClick()
            ui.waitUntil(10_000) { c.plan != null && !c.busy }
            ui.runOnIdle {
                assertTrue(c.plan!!.lines[2].outside)
                assertEquals(existing, c.plan!!.lines[0].candidates.single())
                assertEquals(data, c.plan!!.before)
            }
            reach("import-associate-0-1")
            ui.onNodeWithTag("import-associate-0-1").performClick()
            reach("import-decision-1-ADD")
            ui.onNodeWithTag("import-decision-1-ADD").performClick()
            reach("import-category-1")
            ui.onNodeWithTag("import-category-1").performClick()
            ui.onNodeWithText("Food").performClick()
            reach("import-payment-1")
            ui.onNodeWithTag("import-payment-1").performClick()
            ui.onNodeWithText("Card").performClick()
            reach("import-summary")
            ui.runOnIdle {
                assertNull(committed)
                assertEquals(CsvImportAction.ASSOCIATE, c.decisions[0]?.action)
                assertEquals(CsvImportAction.ADD, c.decisions[1]?.action)
                assertEquals(listOf(existing), data.transactions)
            }
            reach("import-backup")
            ui.onNodeWithTag("import-backup").performClick()
            ui.runOnIdle { assertEquals(1, backupRequests); assertNull(committed) }
            reach("import-commit")
            ui.onNodeWithTag("import-commit").performClick()
            ui.onNodeWithTag("import-confirm").performClick()
            ui.runOnIdle {
                val result = requireNotNull(committed)
                assertEquals(1, result.added)
                assertEquals(1, result.associated)
                assertEquals(1, result.outside)
                assertEquals(existing, result.data.transactions.first())
                assertFalse(result.data.transactions.last().cleared)
                c.clear()
                assertFalse(c.active)
                assertNull(c.bytes)
                assertNull(c.plan)
                assertTrue(c.decisions.isEmpty())
            }
            ui.onNodeWithTag("import-scroll").assertDoesNotExist()
        } finally { scope.cancel() }
    }
}
