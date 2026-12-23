package org.matirelire.android

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.view.WindowInsets
import android.view.inspector.WindowInspector
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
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
import java.util.Locale
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** Only a blank activity and synthetic ledger; never opens the personal vault. */
class Release083DeviceTest {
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

    @Test fun batchActionsSearchIconsAndRecurringPointing() {
        orient(false)
        val m = DemoViewModel().apply {
            initialize(listOf(DemoTransaction(1, 0, "Other", BigDecimal("-1.00"), "Food", "Card", today.toString())))
            ensureAccountNames(listOf("Current", "Savings"))
            beginEntry(today); updateDraft(draft!!.copy(amount = "10", description = "Series", payment = "Card",
                category = "Food", repeatFrequency = RepeatFrequency.WEEK, repeatCount = "4"))
            assertTrue(saveEntry(Locale.US, today.toString()))
            generateDue(today.plusWeeks(2)); accountPeriod = AccountPeriod(scope = PeriodScope.ALL)
        }
        val pending = m.transactions.first { it.occurrence == 1 }
        val total = m.balance(0)
        ui.setContent { MaterialTheme {
            TransactionsScreen(m.accountNames, 0, m.balance(0), m.balance(0, true),
                m.transactions.filter { it.account == 0 }, {}, m::toggleCleared, {}, {}, {}, m)
        } }
        ui.onNodeWithTag("menu-search").performClick()
        ui.onNodeWithTag("operations-advanced").assertContentDescriptionEquals(ui.activity.getString(R.string.advanced_open))
        ui.onNodeWithTag("operations-clear-query").assertContentDescriptionEquals(ui.activity.getString(R.string.search_clear))
        val query = ui.onNodeWithTag("operations-query").fetchSemanticsNode().boundsInRoot
        val advanced = ui.onNodeWithTag("operations-advanced").fetchSemanticsNode().boundsInRoot
        assertTrue(advanced.left >= query.right - 1f)
        ui.onNodeWithTag("operations-query").performTextInput("Series")
        ui.onNodeWithTag("operations-clear-query").performClick()
        ui.runOnIdle { assertEquals("", m.searchQuery) }
        ui.onNodeWithTag("menu-functions").performClick()
        ui.onNodeWithTag("batch-mode").performScrollTo().performClick()
        ui.onNodeWithTag("operations-list").performScrollToNode(hasTestTag("marking-${pending.id}"))
        ui.onNodeWithTag("marking-${pending.id}").performClick()
        ui.runOnIdle {
            assertTrue(m.transactions.first { it.id == pending.id }.marked)
            assertFalse(m.transactions.first { it.id == pending.id }.cleared)
        }
        ui.onNodeWithTag("menu-functions").performClick()
        ui.onNodeWithTag("batch-clear").performScrollTo().performClick()
        ui.onNodeWithTag("batch-cancel").performClick()
        ui.runOnIdle { assertFalse(m.transactions.first { it.id == pending.id }.amountConfirmed) }
        ui.onNodeWithTag("batch-clear").performClick()
        ui.onNodeWithTag("batch-confirm").performClick()
        ui.runOnIdle {
            val row = m.transactions.first { it.id == pending.id }
            assertTrue(row.cleared && row.amountConfirmed)
            assertEquals(total, m.balance(0))
        }
        ui.onNodeWithTag("batch-delete").performScrollTo().performClick()
        ui.onNodeWithTag("batch-confirm").performClick()
        ui.runOnIdle {
            assertFalse(m.transactions.any { it.id == pending.id })
            assertTrue(m.transactions.any { it.occurrence == 2 })
        }
    }

    @Test fun entrySuggestionsPortraitKeepKeyboardUsable() = suggestions(false)
    @Test fun entrySuggestionsLandscapeKeepKeyboardUsable() = suggestions(true)

    private fun suggestions(landscape: Boolean) {
        orient(landscape)
        val m = DemoViewModel().apply {
            initialize((1L..5L).map { DemoTransaction(it, 0, "Fixture $it", BigDecimal("-10.00"),
                "Food", "Card", today.toString(), merchant = "Store $it") })
            beginEntry(today)
        }
        var following by mutableStateOf("")
        ui.setContent { MaterialTheme {
            Dialog(onDismissRequest = {}, properties = DialogProperties(usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false, securePolicy = SecureFlagPolicy.SecureOn)) {
                Column(Modifier.fillMaxSize().windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.safeDrawing)
                    .verticalScroll(rememberScrollState())) {
                    m.draft?.let { EntryDescriptionSuggestions(m, it); EntryParty(m, it) }
                    OutlinedTextField(following, { following = it }, modifier = Modifier.testTag("following-field"))
                }
            }
        } }
        ui.onNodeWithTag("entry-description").performScrollTo().performClick().performTextInput("Fixture")
        ui.waitUntil(5_000) { keyboardVisible() }
        ui.onNodeWithTag("description-suggestions").performScrollTo()
        ui.onNodeWithTag("description-suggestion-5").performScrollTo().assertIsDisplayed()
        assertTrue(keyboardVisible())
        ui.onNodeWithTag("description-suggestion-5").performClick()
        ui.onNodeWithTag("entry-description").performScrollTo().performClick().performTextInput(" extra")
        ui.runOnIdle { assertEquals("Fixture 5 extra", m.draft!!.description) }
        ui.onNodeWithTag("entry-merchant").performScrollTo().performClick().performTextClearance()
        ui.onNodeWithTag("entry-merchant").performTextInput("Store")
        ui.waitUntil(5_000) { keyboardVisible() }
        ui.onNodeWithTag("party-suggestions").performScrollTo()
        ui.onNodeWithTag("party-suggestion-0").performScrollTo().assertIsDisplayed()
        assertTrue(keyboardVisible())
        ui.onNodeWithTag("party-suggestion-0").performClick()
        ui.onNodeWithTag("following-field").performScrollTo().performClick().performTextInput("Continue")
        ui.runOnIdle { assertEquals("Continue", following); assertTrue(m.draft!!.merchant.startsWith("Store")) }
    }

    @Test fun settingsInformationIsOnlyShownOnDemand() {
        orient(false)
        ui.setContent { MaterialTheme {
            InformationHeader(R.string.settings, listOf(R.string.order_hint, R.string.security_detail),
                Modifier.testTag("settings-information"))
        } }
        val hint = ui.activity.getString(R.string.order_hint)
        ui.onNodeWithText(hint).assertDoesNotExist()
        ui.onNodeWithTag("settings-information").performClick()
        ui.onNodeWithText(hint).assertExists()
        ui.onNodeWithText(ui.activity.getString(android.R.string.ok)).performClick()
        ui.onNodeWithText(hint).assertDoesNotExist()
    }
}
