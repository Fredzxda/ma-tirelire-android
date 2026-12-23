package org.matirelire.android

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.view.WindowInsets
import android.view.inspector.WindowInspector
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

/** Synthetic fixtures in an empty activity; never opens or changes the personal vault. */
class ForecastBalancesDeviceTest {
    @get:Rule val ui = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    @Test fun forecastPortraitKeepsAnticipationAndLedgerIntact() = exercise(false)
    @Test fun forecastLandscapeLargeTextKeepsControlsReachable() = exercise(true)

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
        val m = DemoViewModel().apply {
            restoreData(LedgerData(
                transactions = (1L..40L).map { id ->
                    DemoTransaction(id, 0, "Synthetic forecast fixture $id with long description",
                        BigDecimal("-1.00"), "Food", "Card", today.plusDays(id % 30).toString(),
                        marked = id % 2 == 0L)
                } + DemoTransaction(41, 0, "Generated recurring fixture", BigDecimal("-10.00"),
                    "Food", "Card", today.plusDays(7).toString(),
                    seriesId = "fixture", occurrence = 1, amountConfirmed = false),
                categories = listOf("Food"), payments = listOf("Card"),
                openings = List(40) { BigDecimal("1000.00") }, draft = null,
                accountNames = List(40) { "Synthetic account $it with a long name" },
                anticipation = Anticipation.MONTH_END,
                deferredForecasts = listOf(DemoTransaction(42, 0, "Deferred recurring fixture", BigDecimal("-10.00"),
                    "Food", "Card", today.plusDays(14).toString(),
                    seriesId = "fixture", occurrence = 2, amountConfirmed = false)),
                rules = listOf(RecurringRule("fixture", today.toString(), RepeatFrequency.WEEK, 0, null,
                    BigDecimal("-10.00"), "Future recurring fixture", "Food", "Card", next = 3, count = 5))))
            accountPeriod = AccountPeriod(scope = PeriodScope.ALL)
        }
        val before = m.exportData()
        var expectedMarked = ""
        var expectedAll = ""
        ui.setContent {
            expectedMarked = money(BigDecimal("1980.00"))
            expectedAll = money(BigDecimal("1920.00"))
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, if (landscape) 1.5f else 1f)) {
                MaterialTheme {
                    if (m.accountNames.isNotEmpty()) TransactionsScreen(
                        m.accountNames, 0, m.balance(0), m.balance(0, true), m.transactions.toList(),
                        {}, m::toggleCleared, {}, {}, {}, m)
                }
            }
        }
        ui.onNodeWithTag("menu-functions").performClick()
        ui.onNodeWithTag("forecast-open").performScrollTo().performClick()
        ui.runOnIdle {
            assertEquals(OperationsMenu.NONE, m.operationsMenu)
            assertNotNull(m.forecastDraft)
        }
        ui.onNodeWithTag("forecast-scroll").performScrollToNode(hasTestTag("forecast-account-39"))
        ui.onNodeWithTag("forecast-account-39").assertIsDisplayed().performClick()
        ui.runOnIdle { assertEquals(setOf(0, 39), m.forecastDraft!!.accounts) }
        ui.onNodeWithTag("forecast-scroll").performScrollToNode(hasTestTag("forecast-days"))
        ui.onNodeWithTag("forecast-days").performClick().performTextClearance()
        ui.onNodeWithTag("forecast-days").performTextInput("30")
        ui.waitUntil(5_000) { keyboardVisible() }
        ui.waitUntil(10_000) { ui.onAllNodesWithTag("forecast-minimum").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithTag("forecast-scroll").performScrollToNode(hasTestTag("forecast-minimum"))
        ui.onNodeWithTag("forecast-minimum").assertIsDisplayed()
        ui.onNodeWithTag("forecast-scroll").performScrollToNode(hasTestTag("forecast-close"))
        ui.onNodeWithTag("forecast-close").assertIsDisplayed()
        ui.onNodeWithTag("forecast-scroll").performScrollToNode(hasTestTag("forecast-mode"))
        ui.onNodeWithTag("forecast-mode").performClick()
        ui.onNodeWithTag("forecast-mode-MARKED").performClick()
        ui.runOnIdle { assertEquals(ForecastMode.MARKED, m.forecastDraft!!.mode) }
        ui.waitUntil(10_000) {
            ui.onAllNodes(hasTestTag("forecast-future") and hasAnyDescendant(hasText(expectedMarked)))
                .fetchSemanticsNodes().isNotEmpty()
        }
        ui.onNodeWithTag("forecast-mode").performClick()
        ui.onNodeWithTag("forecast-mode-ALL").performClick()
        ui.waitUntil(10_000) {
            ui.onAllNodes(hasTestTag("forecast-future") and hasAnyDescendant(hasText(expectedAll)))
                .fetchSemanticsNodes().isNotEmpty()
        }
        ui.onNodeWithTag("forecast-minimum").assert(hasAnyDescendant(hasText(expectedAll)))
        ui.onAllNodesWithTag("forecast-error").assertCountEquals(0)
        ui.runOnIdle {
            assertEquals(before, m.exportData())
            assertEquals(Anticipation.MONTH_END, m.anticipation)
        }
        ui.onNodeWithTag("forecast-scroll").performScrollToNode(hasTestTag("forecast-close"))
        ui.onNodeWithTag("forecast-close").performClick()
        ui.runOnIdle { assertNull(m.forecastDraft) }
        ui.onNodeWithTag("menu-functions").performClick()
        ui.onNodeWithTag("forecast-open").performScrollTo().performClick()
        ui.runOnIdle { m.clearSensitive(); assertNull(m.forecastDraft) }
        ui.onAllNodesWithTag("forecast-scroll").assertCountEquals(0)
    }

    private fun keyboardVisible(): Boolean {
        var visible = false
        ui.runOnUiThread {
            visible = WindowInspector.getGlobalWindowViews().any {
                it.hasWindowFocus() && it.rootWindowInsets?.isVisible(WindowInsets.Type.ime()) == true
            }
        }
        return visible
    }
}
