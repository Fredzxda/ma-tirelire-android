package org.matirelire.android

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.view.View
import android.view.ViewGroup
import android.view.inspector.WindowInspector
import android.widget.DatePicker
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import java.math.BigDecimal
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** Empty activity and synthetic accounts only; never opens the personal vault. */
class VisualRefreshDeviceTest {
    @get:Rule val ui = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    @Test fun portraitSettingsAccountsAndSystemBarsStayConsistent() = exercise(false)
    @Test fun landscapeLargeTextKeepsSettingsAndLastAccountReachable() = exercise(true)

    private fun exercise(landscape: Boolean) {
        ui.runOnUiThread {
            ui.activity.requestedOrientation = if (landscape) ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            ui.activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        val orientation = if (landscape) Configuration.ORIENTATION_LANDSCAPE else Configuration.ORIENTATION_PORTRAIT
        ui.waitUntil(10_000) {
            ui.activity.resources.configuration.orientation == orientation &&
                ui.activity.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)
        }
        // Rotation recreates this empty ComponentActivity; configure the resulting window.
        ui.runOnUiThread { ui.activity.configureSystemBars() }
        val today = LocalDate.now()
        val names = List(40) { "Synthetic account $it with a deliberately long display name" }
        val model = DemoViewModel().apply {
            restoreData(LedgerData(emptyList(), listOf("Food"), listOf("Card"),
                List(40) { BigDecimal("100.00") }, null, accountNames = names))
        }
        var showSettings by mutableStateOf(true)
        var selected: SettingsSection? = null
        var openedAccount: Int? = null
        var information = 0
        var contentTop = -1f
        var expectedProjection = ""
        ui.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, if (landscape) 1.5f else 1f)) {
                AppTheme {
                    SystemBarFrame {
                        Column(Modifier.fillMaxSize().navigationBarsPadding().testTag("visual-safe-content")
                            .onGloballyPositioned { contentTop = it.positionInWindow().y }) {
                            Row {
                                repeat(4) { AppNavigationIcon(it) }
                            }
                            Box(Modifier.weight(1f)) {
                                if (showSettings) SettingsOverview({ selected = it }, { information++ })
                                else AccountsScreen(names, List(40) { BigDecimal("100.00") },
                                    List(40) { BigDecimal("100.00") }, model, {}, {}, { openedAccount = it })
                            }
                            expectedProjection = money(BigDecimal("4000.00"), "EUR")
                        }
                    }
                }
            }
        }
        ui.onNodeWithTag("visual-safe-content").assertIsDisplayed()
        ui.runOnIdle {
            val controller = WindowCompat.getInsetsController(ui.activity.window, ui.activity.window.decorView)
            assertFalse(controller.isAppearanceLightStatusBars)
            assertTrue(controller.isAppearanceLightNavigationBars)
            val insetTop = ViewCompat.getRootWindowInsets(ui.activity.window.decorView)
                ?.getInsets(WindowInsetsCompat.Type.statusBars())?.top
            assertNotNull(insetTop)
            assertTrue("Content overlaps Android status icons", contentTop >= insetTop!! - 1f)
        }
        repeat(4) { ui.onNodeWithTag("app-navigation-icon-$it", useUnmergedTree = true).assertExists() }
        ui.onNodeWithContentDescription(ui.activity.getString(R.string.balance_info)).performClick()
        ui.runOnIdle { assertEquals(1, information) }
        for (section in SettingsSection.entries) {
            ui.onNodeWithTag("settings-overview").performScrollToNode(hasTestTag("settings-section-$section"))
            ui.onNodeWithTag("settings-section-$section").assertIsDisplayed().performClick()
            ui.runOnIdle { assertEquals(section, selected) }
        }
        ui.onNodeWithTag("settings-overview").performScrollToNode(hasTestTag("settings-section-ABOUT"))
        ui.onNodeWithTag("settings-section-ABOUT").assertIsDisplayed()
        ui.runOnIdle { showSettings = false }
        ui.onNodeWithTag("accounts-list").performScrollToNode(hasTestTag("account-projection-date"))
        ui.onNodeWithTag("account-projection-date").assertTextContains(
            OperationDates.display(today.withDayOfMonth(today.lengthOfMonth()).toString(),
                ui.activity.resources.configuration.locales[0]), substring = true)
        ui.waitUntil(10_000) {
            ui.onAllNodes(hasTestTag("account-projection") and hasAnyDescendant(hasText(expectedProjection)),
                useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        ui.onNodeWithTag("account-projection-date").performClick()
        val chosen = today.plusDays(2)
        ui.runOnUiThread {
            val roots = WindowInspector.getGlobalWindowViews()
            val picker = roots.asSequence().flatMap { descendants(it) }.filterIsInstance<DatePicker>().first()
            picker.updateDate(chosen.year, chosen.monthValue - 1, chosen.dayOfMonth)
            val confirm = roots.asSequence().flatMap { descendants(it) }.first { it.id == android.R.id.button1 }
            assertTrue(confirm.performClick())
        }
        ui.runOnIdle { assertEquals(chosen.toString(), model.accountProjectionDate) }
        ui.onNodeWithTag("accounts-list").performScrollToNode(hasTestTag("account-projection-default"))
        ui.onNodeWithTag("account-projection-default").assertIsDisplayed().performClick()
        ui.runOnIdle { assertNull(model.accountProjectionDate) }
        ui.onNodeWithTag("accounts-list").performScrollToNode(hasText(names.last()))
        ui.onNodeWithText(names.last()).assertIsDisplayed()
        // The large projection card fills the landscape viewport. Account icons are
        // lazy children, so inspect the actual last card only after bringing it onscreen.
        ui.onNode(hasTestTag("app-account-icon") and
            hasAnyAncestor(hasClickAction() and hasAnyDescendant(hasText(names.last()))),
            useUnmergedTree = true).assertIsDisplayed()
        ui.onNodeWithText(names.last()).performClick()
        ui.runOnIdle {
            assertEquals(39, openedAccount)
            assertEquals(40, model.openings.size)
            assertTrue(model.transactions.isEmpty())
            model.clearSensitive()
            assertNull(model.accountProjectionDate)
        }
    }

    @Test fun portraitFullEntryKeepsActionsAboveKeyboard() = fullEntry(false)
    @Test fun landscapeLargeTextFullEntryKeepsActionsAboveKeyboard() = fullEntry(true)

    private fun fullEntry(landscape: Boolean) {
        ui.runOnUiThread {
            ui.activity.requestedOrientation = if (landscape) ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            ui.activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        val expected = if (landscape) Configuration.ORIENTATION_LANDSCAPE else Configuration.ORIENTATION_PORTRAIT
        ui.waitUntil(10_000) {
            ui.activity.resources.configuration.orientation == expected &&
                ui.activity.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)
        }
        ui.runOnUiThread { ui.activity.configureSystemBars() }
        val names = listOf("Synthetic current account", "Synthetic savings account")
        val model = DemoViewModel().apply {
            restoreData(LedgerData(emptyList(), listOf("Food"), listOf("Card"),
                List(2) { BigDecimal("100.00") }, null, accountNames = names))
            beginEntry()
            updateDraft(draft!!.copy(amount = "20", category = "Food", payment = "Card"))
        }
        ui.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, if (landscape) 1.5f else 1f)) {
                AppTheme { SystemBarFrame { EntryDialog(names, model) } }
            }
        }
        ui.onNodeWithTag("entry-account").performScrollTo().performClick()
        ui.onNodeWithText(names[1]).performClick()
        ui.runOnIdle { assertEquals(1, model.draft!!.account) }
        ui.onNodeWithTag("entry-direction-true").performScrollTo().performClick().assertIsSelected()
        ui.runOnIdle { assertTrue(model.draft!!.income) }
        ui.onNodeWithTag("entry-direction-false").performClick().assertIsSelected()
        ui.onNodeWithTag("entry-description").performScrollTo().performClick().performTextInput("Synthetic full entry")
        ui.waitUntil(5_000) { keyboardVisible() }
        ui.onNodeWithTag("entry-cancel").assertIsDisplayed()
        ui.onNodeWithTag("entry-save").assertIsDisplayed()
        ui.onNodeWithTag("entry-information").assertIsDisplayed().performClick()
        ui.onNodeWithTag("entry-information-content").assertExists()
        val helpLayouts = mutableListOf<TextLayoutResult>()
        ui.onNodeWithText(ui.activity.getString(R.string.entry_party_information))
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(helpLayouts) }
        val helpColor = helpLayouts.single().layoutInput.style.color
        assertTrue("Information text must remain dark and opaque on its light dialog surface",
            helpColor.luminance() < .3f && helpColor.alpha > .9f)
        ui.onNodeWithText(ui.activity.getString(android.R.string.ok)).performClick()
        ui.onNodeWithTag("entry-information-content").assertDoesNotExist()
        ui.onNodeWithTag("entry-description").performScrollTo().performClick()
        ui.waitUntil(5_000) { keyboardVisible() }
        // Click the actual action while the IME is open, proving it receives the touch.
        ui.onNodeWithTag("entry-save").assertIsDisplayed().performClick()
        ui.runOnIdle {
            assertNull(model.draft)
            assertEquals(1, model.transactions.size)
            assertEquals("Synthetic full entry", model.transactions.single().description)
            assertEquals(BigDecimal("-20.00"), model.transactions.single().amount)
            model.beginEntry()
        }
        ui.onNodeWithTag("entry-description").performScrollTo().performClick().performTextInput("Synthetic cancelled entry")
        ui.waitUntil(5_000) { keyboardVisible() }
        ui.onNodeWithTag("entry-save").assertIsDisplayed()
        ui.onNodeWithTag("entry-cancel").assertIsDisplayed().performClick()
        ui.runOnIdle {
            assertNull(model.draft)
            assertEquals(1, model.transactions.size)
            assertEquals("Synthetic full entry", model.transactions.single().description)
            model.clearSensitive()
        }
        ui.onAllNodesWithTag("entry-save").assertCountEquals(0)
    }

    private fun keyboardVisible(): Boolean {
        var visible = false
        ui.runOnUiThread {
            visible = WindowInspector.getGlobalWindowViews().any {
                it.hasWindowFocus() && it.rootWindowInsets?.isVisible(android.view.WindowInsets.Type.ime()) == true
            }
        }
        return visible
    }

    private fun descendants(view: View): Sequence<View> = sequence {
        yield(view)
        if (view is ViewGroup) for (index in 0 until view.childCount) yieldAll(descendants(view.getChildAt(index)))
    }
}
