package org.matirelire.android

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.inspector.WindowInspector
import android.widget.DatePicker
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

/** All fixtures live in a blank activity; never opens or changes the personal vault. */
class AdvancedSearchDeviceTest {
    @get:Rule val ui = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val today = LocalDate.now()
    private fun orient(landscape: Boolean) {
        val expected = if (landscape) Configuration.ORIENTATION_LANDSCAPE else Configuration.ORIENTATION_PORTRAIT
        ui.runOnUiThread {
            ui.activity.requestedOrientation = if (landscape) ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        ui.waitUntil(10_000) {
            ui.activity.resources.configuration.orientation == expected &&
                ui.activity.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)
        }
        ui.runOnUiThread { ui.activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
    private fun model() = DemoViewModel().apply {
        initialize(listOf(
            DemoTransaction(1, 0, "Fixture current", BigDecimal("-10.00"), "Food", "Card",
                today.withDayOfMonth(1).toString(), bank = BankDetails(chequeNumber = "0012", statementNumber = "R-01")),
            DemoTransaction(2, 0, "Fixture previous", BigDecimal("-10.00"), "Food", "Card",
                today.minusMonths(1).withDayOfMonth(1).toString(), bank = BankDetails(chequeNumber = "0012", statementNumber = "R-01")),
            DemoTransaction(3, 0, "Other fixture", BigDecimal("-20.00"), "Bills", "Cash", today.toString())))
        ensureAccountNames(listOf("Current", "Savings"))
    }
    private fun screen(model: DemoViewModel, large: Boolean = false, onEdit: (Long) -> Unit = {}) {
        ui.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, if (large) 1.6f else density.fontScale)) {
                MaterialTheme {
                    TransactionsScreen(model.accountNames, 0, model.balance(0), model.balance(0, true),
                        model.transactions.toList(), {}, {}, {}, onEdit, {}, model)
                }
            }
        }
    }
    private fun openEditor() {
        ui.onNodeWithTag("menu-search").performClick()
        ui.onNodeWithTag("operations-advanced").performScrollTo().performClick()
    }
    private fun descendants(view: View): Sequence<View> = sequence {
        yield(view)
        if (view is ViewGroup) for (index in 0 until view.childCount) yieldAll(descendants(view.getChildAt(index)))
    }
    private fun pickDate(tag: String, date: LocalDate) {
        ui.onNodeWithTag(tag).performScrollTo().performClick()
        ui.runOnIdle {
            val views = WindowInspector.getGlobalWindowViews().flatMap { descendants(it).toList() }
            views.filterIsInstance<DatePicker>().single().updateDate(date.year, date.monthValue - 1, date.dayOfMonth)
            views.single { it.id == android.R.id.button1 }.performClick()
        }
    }

    @Test fun portraitCriteriaCombineDatesAmountsReferencesAndKeepAccountingIntact() {
        orient(false)
        val model = model()
        val before = model.exportData()
        var edits = 0
        screen(model, onEdit = { edits++ })
        openEditor()
        ui.onNodeWithTag("advanced-custom-dates").performScrollTo().performClick()
        pickDate("advanced-from", today.minusMonths(1).withDayOfMonth(1))
        pickDate("advanced-until", today.withDayOfMonth(today.lengthOfMonth()))
        ui.onNodeWithTag("advanced-amount-mode").performScrollTo().performClick()
        ui.onNodeWithTag("advanced-amount-mode-EQUAL").performClick()
        ui.onNodeWithTag("advanced-amount").performScrollTo().performTextInput("-10")
        ui.onNodeWithTag("advanced-cheque").performScrollTo().performTextInput("0012")
        ui.onNodeWithTag("advanced-statement").performScrollTo().performTextInput("R-01")
        ui.onNodeWithTag("advanced-apply").performScrollTo().performClick()
        ui.onNodeWithTag("operations-list").performScrollToNode(hasTestTag("operation-1"))
        ui.onNodeWithTag("operation-1").assertExists()
        ui.onNodeWithTag("operations-list").performScrollToNode(hasTestTag("operation-2"))
        ui.onNodeWithTag("operation-3").assertDoesNotExist()
        ui.onNodeWithTag("menu-search-active", useUnmergedTree = true).assertExists()
        ui.runOnIdle {
            assertEquals(PeriodScope.RANGE, model.accountPeriod.scope)
            assertEquals(before, model.exportData())
        }
        // Dismissed changes never replace the applied criteria.
        ui.onNodeWithTag("operations-advanced").performScrollTo().performClick()
        ui.onNodeWithTag("advanced-cheque").performScrollTo().performTextInput("99")
        ui.onNodeWithTag("advanced-cancel").performScrollTo().performClick()
        ui.runOnIdle { assertEquals("0012", model.advancedSearch.cheque) }
        ui.onNodeWithTag("operations-list").performScrollToNode(hasTestTag("operation-1"))
        ui.onNodeWithTag("operation-1").performClick()
        ui.runOnIdle { assertEquals(1, edits); assertEquals(OperationsMenu.NONE, model.operationsMenu) }
        openEditor()
        ui.onNodeWithTag("advanced-reset").performScrollTo().performClick()
        ui.onNodeWithTag("advanced-apply").performScrollTo().performClick()
        ui.runOnIdle {
            assertEquals(AdvancedSearch(), model.advancedSearch)
            assertEquals(PeriodScope.ALL, model.accountPeriod.scope)
            assertEquals(before, model.exportData())
        }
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

    private fun awaitKeyboardVisible() {
        ui.waitUntil(5_000) { keyboardVisible() }
    }

    @Test fun landscapeLargeTextAndKeyboardReachLastReferencesAndActions() {
        orient(true)
        val model = model()
        for (index in 0..44) {
            model.addPayment("Payment fixture $index with a long label")
            model.createReference(true, "Category fixture $index", "Food")
        }
        val before = model.exportData()
        screen(model, large = true)
        openEditor()
        ui.onNodeWithTag("advanced-category-open").performScrollTo().performClick()
        ui.onNodeWithTag("advanced-category-search").performClick().performTextInput("Category fixture 44")
        awaitKeyboardVisible()
        ui.onNodeWithTag("advanced-category-tree").performScrollToNode(hasTestTag("advanced-category-select-Category fixture 44"))
        assertTrue("Le clavier doit rester ouvert pour selectionner la categorie", keyboardVisible())
        ui.onNodeWithTag("advanced-category-select-Category fixture 44").assertIsDisplayed().performClick()
        ui.runOnIdle {
            assertEquals("Selection de la categorie avec clavier ouvert",
                "Category fixture 44", model.advancedSearchDraft!!.criteria.category)
        }
        ui.onNodeWithTag("advanced-payment").performScrollTo().performClick()
        ui.onNodeWithTag("advanced-payment-query").performClick().performTextInput("Payment fixture 44")
        awaitKeyboardVisible()
        ui.onNodeWithTag("advanced-payments").performScrollToNode(hasTestTag("advanced-payment-option-0"))
        assertTrue("Le clavier doit rester ouvert pour selectionner le moyen", keyboardVisible())
        ui.onNodeWithTag("advanced-payment-option-0").assertIsDisplayed().performClick()
        ui.runOnIdle {
            assertEquals("Selection du moyen avant la saisie suivante",
                "Payment fixture 44 with a long label", model.advancedSearchDraft!!.criteria.payment)
        }
        ui.onNodeWithTag("advanced-statement").performScrollTo().performClick().performTextInput("Last fixture")
        awaitKeyboardVisible()
        ui.runOnIdle {
            assertEquals("Conservation du moyen apres saisie au clavier",
                "Payment fixture 44 with a long label", model.advancedSearchDraft!!.criteria.payment)
        }
        // All final actions remain reachable while the IME is open.
        ui.onNodeWithTag("advanced-apply").performScrollTo().assertIsDisplayed()
        assertTrue("Appliquer doit etre accessible sans fermer le clavier", keyboardVisible())
        ui.onNodeWithTag("advanced-apply").performClick()
        ui.runOnIdle {
            assertEquals("Category fixture 44", model.advancedSearch.category)
            assertEquals("Payment fixture 44 with a long label", model.advancedSearch.payment)
            assertEquals("Last fixture", model.advancedSearch.statement)
            assertEquals(before, model.exportData())
        }
        ui.onNodeWithTag("operations-advanced").performScrollTo().performClick()
        ui.onNodeWithTag("advanced-logic").performScrollTo().performClick()
        ui.onNodeWithTag("advanced-logic-NONE").performClick()
        ui.onNodeWithTag("advanced-apply").performScrollTo().performClick()
        ui.runOnIdle { assertEquals(SearchLogic.NONE, model.advancedSearch.logic) }
        ui.onNodeWithTag("operations-list").performScrollToNode(hasTestTag("operation-3"))
        ui.onNodeWithTag("operation-3").assertExists()
    }
}
