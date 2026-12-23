package org.matirelire.android

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import java.math.BigDecimal
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** Only synthetic rows in an empty activity. No personal vault is opened. */
class StatisticsDeviceTest {
    @get:Rule val ui = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    @Test fun statisticsPortraitCalculatesAndRemembersPreferences() = exercise(false)
    @Test fun statisticsLandscapeLargeTextKeepsLastResultAndActionsReachable() = exercise(true)

    private fun exercise(landscape: Boolean) {
        val expected = if (landscape) Configuration.ORIENTATION_LANDSCAPE else Configuration.ORIENTATION_PORTRAIT
        ui.runOnUiThread {
            ui.activity.requestedOrientation = if (landscape) ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        ui.waitUntil(10_000) {
            ui.activity.resources.configuration.orientation == expected &&
                ui.activity.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)
        }
        ui.runOnUiThread { ui.activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
        val today = LocalDate.now()
        val model = DemoViewModel().apply {
            restoreData(LedgerData(
                transactions = (1L..40L).map { id ->
                    DemoTransaction(id, 0, "Synthetic transaction $id", BigDecimal("-1.00"),
                        "Food", "Card", today.toString(),
                        merchant = "Synthetic party %02d with a long display name".format(id))
                },
                categories = listOf("Food"), payments = listOf("Card"),
                openings = List(40) { BigDecimal.ZERO }, draft = null,
                accountNames = List(40) { "Synthetic account $it with a long display name" }))
            openStatistics()
        }
        val before = model.exportData()
        var changes = 0
        model.onChange = { changes++ }
        var expectedExpense = ""
        ui.setContent {
            expectedExpense = money(BigDecimal("40.00"))
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, if (landscape) 1.5f else 1f)) {
                MaterialTheme { StatisticsDialog(model) }
            }
        }
        fun reach(tag: String) {
            ui.onNodeWithTag("statistics-scroll").performScrollToNode(hasTestTag(tag))
            ui.onNodeWithTag(tag).assertIsDisplayed()
        }
        reach("statistics-account-39")
        ui.onNodeWithTag("statistics-account-39").performClick()
        ui.runOnIdle { assertFalse(39 in model.statisticsDraft!!.accounts) }
        ui.onNodeWithTag("statistics-account-39").performClick()
        ui.runOnIdle { assertTrue(39 in model.statisticsDraft!!.accounts) }
        reach("statistics-group")
        ui.onNodeWithTag("statistics-group").performClick()
        ui.onNodeWithTag("statistics-group-PERIOD").performClick()
        reach("statistics-interval")
        ui.onNodeWithTag("statistics-interval").performClick()
        ui.onNodeWithTag("statistics-interval-MONTH").performClick()
        reach("statistics-value-dates")
        ui.onNodeWithTag("statistics-value-dates").performClick()
        reach("statistics-zeros")
        ui.onNodeWithTag("statistics-zeros").performClick()
        reach("statistics-group")
        ui.onNodeWithTag("statistics-group").performClick()
        ui.onNodeWithTag("statistics-group-PARTY").performClick()
        // Totals live in the lazy list: first bring their item into the viewport.
        ui.waitUntil(10_000) {
            runCatching {
                ui.onNodeWithTag("statistics-scroll").performScrollToNode(hasTestTag("statistics-totals"))
            }.isSuccess
        }
        ui.onNodeWithTag("statistics-totals").assertIsDisplayed()
        ui.onNodeWithTag("statistics-totals").assert(hasAnyDescendant(hasText(expectedExpense, substring = true)))
        reach("statistics-result-39")
        ui.onAllNodesWithTag("statistics-error").assertCountEquals(0)
        ui.runOnIdle {
            assertEquals(before.transactions, model.exportData().transactions)
            assertEquals(before.openings, model.exportData().openings)
            assertEquals(StatisticsGroup.PARTY, model.statisticsDraft!!.group)
            assertTrue(model.statisticsDraft!!.valueDates)
            assertTrue(model.statisticsDraft!!.includeZeros)
        }
        reach("statistics-save")
        ui.onNodeWithTag("statistics-save").performClick()
        ui.runOnIdle {
            assertEquals(1, changes)
            assertNotNull(model.statisticsPreferences)
        }
        reach("statistics-close")
        ui.onNodeWithTag("statistics-close").performClick()
        ui.runOnIdle {
            assertNull(model.statisticsDraft)
            val remembered = model.statisticsPreferences
            model.openStatistics()
            assertEquals(remembered, model.statisticsDraft)
        }
        ui.waitForIdle()
        ui.runOnIdle {
            model.clearSensitive()
            assertNull(model.statisticsDraft)
            assertNull(model.statisticsPreferences)
        }
        ui.onAllNodesWithTag("statistics-scroll").assertCountEquals(0)
    }
}
