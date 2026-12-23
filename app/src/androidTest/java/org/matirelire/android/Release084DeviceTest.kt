package org.matirelire.android

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.view.WindowInsets
import android.view.inspector.WindowInspector
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import java.math.BigDecimal
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** Only synthetic data in a blank activity, with no personal vault access. */
class Release084DeviceTest {
    @get:Rule val ui = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val today = LocalDate.now()
    private fun orient(landscape: Boolean) {
        val expected = if (landscape) Configuration.ORIENTATION_LANDSCAPE else Configuration.ORIENTATION_PORTRAIT
        ui.runOnUiThread { ui.activity.requestedOrientation = if (landscape) ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT }
        ui.waitUntil(10_000) { ui.activity.resources.configuration.orientation == expected &&
            ui.activity.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED) }
        ui.runOnUiThread { ui.activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
    private fun keyboardVisible(): Boolean {
        var visible = false
        ui.runOnUiThread { visible = WindowInspector.getGlobalWindowViews().any {
            it.hasWindowFocus() && it.rootWindowInsets?.isVisible(WindowInsets.Type.ime()) == true
        } }
        return visible
    }

    @Test fun reconciliationPortraitAndFixedHeader() = reconcile(false)
    @Test fun reconciliationLandscapeAndFixedHeader() = reconcile(true)
    private fun reconcile(landscape: Boolean) {
        orient(landscape)
        val m = DemoViewModel().apply {
            initialize(listOf(
                DemoTransaction(1, 0, "Cleared fixture", BigDecimal("-10"), "Food", "Card", today.toString(), true),
                DemoTransaction(2, 0, "Pending fixture", BigDecimal("-20"), "Food", "Card", today.toString())))
            ensureAccountNames(listOf("Current", "Savings"))
            restoreData(exportData().copy(openings = listOf(BigDecimal.ZERO, BigDecimal.ZERO)))
            accountPeriod = AccountPeriod(scope = PeriodScope.ALL)
        }
        ui.setContent { MaterialTheme {
            TransactionsScreen(m.accountNames, 0, m.balance(0), m.balance(0, true), m.transactions.toList(),
                {}, m::toggleCleared, {}, {}, {}, m)
            ReconciliationDialog(m, m.accountNames)
        } }
        ui.onNodeWithTag("operations-fixed-header").assertIsDisplayed()
        ui.onNodeWithTag("menu-search").performClick()
        ui.onNodeWithTag("operations-query").performTextInput("Pending")
        ui.onNodeWithTag("operations-clear-query").performScrollTo().performClick()
        ui.runOnIdle { m.beginReconciliation(0) }
        ui.onNodeWithTag("reconcile-target").performTextInput("-30")
        ui.onNodeWithTag("reconcile-statement").performTextInput("SYNTH-DEC")
        ui.onNodeWithTag("reconcile-scroll").performScrollToNode(hasTestTag("reconcile-find"))
        ui.onNodeWithTag("reconcile-find").performClick()
        ui.waitUntil(5_000) { ui.onAllNodesWithTag("reconcile-choice-0").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithTag("reconcile-scroll").performScrollToNode(hasTestTag("reconcile-choice-0"))
        ui.onNodeWithTag("reconcile-choice-0").performClick()
        ui.runOnIdle { assertFalse(m.transactions[1].cleared) }
        ui.onNodeWithTag("reconcile-review").performClick()
        ui.onNodeWithTag("reconcile-commit").performClick()
        ui.runOnIdle {
            assertNull(m.reconciliation)
            assertTrue(m.transactions[1].cleared)
            assertEquals("SYNTH-DEC", m.transactions[1].bank.statementNumber)
            assertEquals("", m.transactions[0].bank.statementNumber)
        }
        ui.onNodeWithTag("operations-fixed-header").assertIsDisplayed()
    }

    @Test fun fixedSuggestionsPortrait() = suggestions(false)
    @Test fun fixedSuggestionsLandscape() = suggestions(true)
    private fun suggestions(landscape: Boolean) {
        orient(landscape)
        val m = DemoViewModel().apply {
            initialize((1L..8).map { DemoTransaction(it, 0, "Fixture $it with a long description",
                BigDecimal("-10"), "Food", "Card", today.toString(), merchant = "Store $it with a long name") })
            beginEntry(today)
        }
        var following by mutableStateOf("")
        ui.setContent { MaterialTheme {
            Dialog(onDismissRequest = {}, properties = DialogProperties(usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false, securePolicy = SecureFlagPolicy.SecureOn)) {
                Column(Modifier.fillMaxSize().windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.safeDrawing)
                    .verticalScroll(rememberScrollState()).testTag("fixture-form")) {
                    m.draft?.let { EntryFinancialFields(m, it) }
                    androidx.compose.material3.OutlinedTextField(following, { following = it }, modifier = Modifier.testTag("following-field"))
                }
            }
        } }
        fun exercise(field: String, query: String, strip: String, item: String) {
            ui.onNodeWithTag(field).performScrollTo().performClick().performTextClearance()
            ui.onNodeWithTag(field).performTextInput(query)
            ui.waitUntil(5_000) { keyboardVisible() }
            val fieldLeft = ui.onNodeWithTag(field).fetchSemanticsNode().boundsInRoot.left
            ui.onNodeWithTag(strip).performScrollTo()
            val initial = ui.onNodeWithTag(strip).fetchSemanticsNode().boundsInRoot
            val form = ui.onNodeWithTag("fixture-form").fetchSemanticsNode().boundsInRoot
            assertEquals(form.width, initial.width, 1f)
            assertEquals(fieldLeft, ui.onNodeWithTag(item).fetchSemanticsNode().boundsInRoot.left, 1f)
            ui.onNodeWithTag(strip).performTouchInput { swipeLeft() }
            ui.waitForIdle()
            val scrolled = ui.onNodeWithTag(strip).fetchSemanticsNode().boundsInRoot
            assertEquals(initial.left, scrolled.left, 1f)
            assertEquals(initial.right, scrolled.right, 1f)
            assertTrue(keyboardVisible())
            ui.onNodeWithTag(strip).performTouchInput { swipeRight() }
            ui.waitForIdle()
            val returned = ui.onNodeWithTag(strip).fetchSemanticsNode().boundsInRoot
            assertEquals(initial.left, returned.left, 1f)
            assertEquals(initial.right, returned.right, 1f)
            val last = if (field == "entry-description") "description-suggestion-4" else "party-suggestion-4"
            ui.onNodeWithTag(last).performScrollTo().assertIsDisplayed()
            ui.onNodeWithTag(item).performScrollTo().assertIsDisplayed().performClick()
        }
        exercise("entry-description", "Fixture", "description-suggestions", "description-suggestion-8")
        val selected = m.draft!!.description
        ui.onNodeWithTag("entry-description").performScrollTo().performClick()
            .performTextInputSelection(androidx.compose.ui.text.TextRange(selected.length))
        ui.onNodeWithTag("entry-description").performTextInput(" extra")
        ui.runOnIdle { assertEquals(selected + " extra", m.draft!!.description) }
        exercise("entry-merchant", "Store", "party-suggestions", "party-suggestion-0")
        ui.onNodeWithTag("following-field").performScrollTo().performClick().performTextInput("Continue")
        ui.runOnIdle { assertTrue(m.draft!!.merchant.startsWith("Store")); assertEquals("Continue", following) }
    }
}
