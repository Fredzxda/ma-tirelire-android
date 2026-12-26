package org.matirelire.android

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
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
        val model = DemoViewModel().apply {
            restoreData(LedgerData(
                transactions = (1L..40L).map { id ->
                    DemoTransaction(id, 0, "Synthetic transaction $id", BigDecimal("-1.00"),
                        if (id % 2 == 0L) "Fruit" else "Food", "Card", LocalDate.now().toString(),
                        merchant = "Synthetic party %02d with a long display name".format(id))
                },
                categories = listOf("Food", "Fruit"), payments = listOf("Card"),
                openings = List(40) { BigDecimal.ZERO }, draft = null,
                accountNames = List(40) { "Synthetic account $it with a long display name" },
                referenceOptions = mapOf(ReferenceCatalog.key(true, "Fruit") to ReferenceOptions(parent = "Food"))))
            openStatistics()
        }
        val before = model.exportData()
        var changes = 0
        model.onChange = { changes++ }
        var expectedExpense = ""
        var chartDescription = ""
        ui.setContent {
            expectedExpense = money(BigDecimal("40.00"))
            chartDescription = stringResource(R.string.statistics_chart_accessible)
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, if (landscape) 1.5f else 1f)) {
                MaterialTheme { StatisticsDialog(model) }
            }
        }
        fun reach(tag: String, filters: Boolean = false) {
            ui.onNodeWithTag(if (filters) "statistics-filter-scroll" else "statistics-scroll")
                .performScrollToNode(hasTestTag(tag))
            ui.onNodeWithTag(tag).assertIsDisplayed()
        }
        fun waitResult() {
            ui.waitUntil(10_000) {
                runCatching { ui.onNodeWithTag("statistics-scroll").performScrollToNode(hasTestTag("statistics-totals")) }.isSuccess
            }
        }
        waitResult()
        reach("statistics-result-0")
        ui.onNodeWithTag("statistics-result-0").assert(hasAnyDescendant(hasText(expectedExpense)))
        ui.onNodeWithTag("statistics-expand-0").performClick()
        ui.runOnIdle { assertTrue("category:Food" in model.statisticsExpanded) }
        // Opening the branch never changes its aggregate amount.
        ui.onNodeWithTag("statistics-result-0").assert(hasAnyDescendant(hasText(expectedExpense)))
        reach("statistics-result-2")
        ui.onNodeWithTag("statistics-scroll").performScrollToNode(hasContentDescription(chartDescription))
        ui.onNodeWithContentDescription(chartDescription).assertExists()
        // The chart has an accessible description; the legend also exposes exact textual amounts.
        ui.onAllNodes(hasText(expectedExpense, substring = true)).assertAny(hasText(expectedExpense, substring = true))

        reach("statistics-accounts")
        ui.onNodeWithTag("statistics-accounts").performClick()
        reach("statistics-account-39", true)
        ui.onNodeWithTag("statistics-account-39").performClick()
        ui.runOnIdle { assertFalse(39 in model.statisticsDraft!!.accounts) }
        ui.onNodeWithTag("statistics-account-39").performClick()
        ui.runOnIdle { assertTrue(39 in model.statisticsDraft!!.accounts) }
        reach("statistics-apply", true)
        ui.onNodeWithTag("statistics-apply").performClick()

        reach("statistics-filters")
        ui.onNodeWithTag("statistics-filters").performClick()
        reach("statistics-filter-group", true)
        ui.onNodeWithTag("statistics-filter-group").performClick()
        ui.onNodeWithTag("statistics-filter-group-PERIOD").performClick()
        reach("statistics-interval", true)
        ui.onNodeWithTag("statistics-interval").performClick()
        ui.onNodeWithTag("statistics-interval-MONTH").performClick()
        reach("statistics-value-dates", true)
        ui.onNodeWithTag("statistics-value-dates").performClick()
        reach("statistics-zeros", true)
        ui.onNodeWithTag("statistics-zeros").performClick()
        reach("statistics-filter-group", true)
        ui.onNodeWithTag("statistics-filter-group").performClick()
        ui.onNodeWithTag("statistics-filter-group-PARTY").performClick()
        reach("statistics-apply", true)
        ui.onNodeWithTag("statistics-apply").performClick()
        waitResult()

        // The legend scrolls inside its own viewport while the chart stays fixed.
        reach("statistics-chart")
        val chartBounds = ui.onNodeWithTag("statistics-chart").fetchSemanticsNode().boundsInRoot
        ui.onNodeWithTag("statistics-legend").performScrollToIndex(39)
        ui.onNodeWithTag("statistics-legend-39").assertIsDisplayed()
        assertEquals(chartBounds, ui.onNodeWithTag("statistics-chart").fetchSemanticsNode().boundsInRoot)

        reach("statistics-metric-NET")
        ui.onNodeWithTag("statistics-metric-NET").performClick()
        ui.runOnIdle {
            assertEquals(StatisticsMetric.NET, model.statisticsDraft!!.metric)
            assertEquals(StatisticsView.BARS, model.statisticsDraft!!.view)
        }
        ui.onNodeWithTag("statistics-view-PIE").assertIsNotEnabled()
        reach("statistics-sort")
        ui.onNodeWithTag("statistics-sort").performClick()
        ui.onNodeWithTag("statistics-sort-NET").performClick()
        ui.onNodeWithTag("statistics-sort-direction").performClick()
        ui.runOnIdle { assertEquals(StatisticsSort.NET, model.statisticsDraft!!.sort) }
        reach("statistics-view-TABLE")
        ui.onNodeWithTag("statistics-view-TABLE").performClick()
        waitResult()
        reach("statistics-result-39")
        ui.onAllNodesWithTag("statistics-error").assertCountEquals(0)
        ui.runOnIdle {
            assertEquals(before.transactions, model.exportData().transactions)
            assertEquals(before.openings, model.exportData().openings)
            assertEquals(StatisticsGroup.PARTY, model.statisticsDraft!!.group)
            assertTrue(model.statisticsDraft!!.valueDates)
            assertTrue(model.statisticsDraft!!.includeZeros)
        }
        reach("statistics-filters")
        ui.onNodeWithTag("statistics-filters").performClick()
        reach("statistics-save", true)
        ui.onNodeWithTag("statistics-save").performClick()
        ui.runOnIdle {
            assertEquals(1, changes)
            assertNotNull(model.statisticsPreferences)
        }
        reach("statistics-close", true)
        ui.onNodeWithTag("statistics-close").performClick()
        ui.runOnIdle {
            val remembered = model.statisticsPreferences
            model.statisticsDraft = null
            model.openStatistics()
            assertEquals(remembered, model.statisticsDraft)
        }
        ui.waitForIdle()
        ui.runOnIdle {
            model.clearSensitive()
            assertNull(model.statisticsDraft)
            assertNull(model.statisticsPreferences)
            assertTrue(model.statisticsExpanded.isEmpty())
            assertNull(model.statisticsSelectedKey)
        }
        ui.onAllNodesWithTag("statistics-scroll").assertCountEquals(0)
    }
}
