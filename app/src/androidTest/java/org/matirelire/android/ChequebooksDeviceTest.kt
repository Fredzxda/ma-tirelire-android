package org.matirelire.android

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.*
import org.junit.Assert.*
import java.math.BigDecimal
import java.time.LocalDate
import java.util.Locale

class ChequebooksDeviceTest {
    @get:Rule val ui=createAndroidComposeRule<androidx.activity.ComponentActivity>()
    @Before fun awake() { ui.runOnUiThread { ui.activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) } }
    private fun model()=DemoViewModel().apply {
        initialize(listOf(DemoTransaction(1,0,"Fixture",BigDecimal("-1.00"),"Food","Card",LocalDate.now().toString())))
        ensureAccountNames(listOf("Current","Savings"))
    }
    private fun rotate(request: Int, expected: Int) {
        val previous=ui.activity
        if(previous.resources.configuration.orientation==expected) return
        ui.runOnUiThread { previous.requestedOrientation=request }
        ui.waitUntil(10_000) { ui.activity !== previous && ui.activity.resources.configuration.orientation==expected &&
            ui.activity.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED) }
    }
    @Composable private fun Settings(m: DemoViewModel) { MaterialTheme { ChequebookSettings(m) } }
    @Test fun bookCreationSwitchingAndLandscapeLastActionRemainReachable() {
        // Start in landscape: reattaching a test composition after recreation is unstable.
        rotate(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE,Configuration.ORIENTATION_LANDSCAPE)
        val m=model();ui.setContent { Settings(m) }
        ui.onNodeWithTag("chequebooks-settings").performClick()
        ui.onNodeWithTag("books-name").performScrollTo().performTextInput("Fixture book")
        ui.onNodeWithTag("books-first").performScrollTo().performTextInput("0001")
        ui.onNodeWithTag("books-last").performScrollTo().performTextInput("0002")
        ui.onNodeWithTag("books-add").performScrollTo().performClick()
        ui.runOnIdle { assertEquals("0001",m.chequebooks.single().first);assertTrue(m.addChequebook(0,"Other book","0010","0011")) }
        val id=m.chequebooks.first().id
        ui.onNodeWithTag("book-activate-$id").performScrollTo().performClick()
        ui.runOnIdle { assertTrue(m.chequebooks.first().active);assertFalse(m.chequebooks.last().active) }
        ui.onNodeWithTag("books-last").performScrollTo().assertIsDisplayed()
        ui.onNodeWithTag("books-add").performScrollTo().assertIsDisplayed()
        ui.onNodeWithTag("books-close").performScrollTo().assertIsDisplayed().performClick()
    }
    @Test fun chequeNumberProposedCancelledAndConsumedOnlyWhenSaving() {
        val m=model();assertTrue(m.payments.none(::isChequePayment))
        assertTrue(m.addChequebook(0,"Fixture book","0001","0002"));m.beginEntry()
        ui.setContent { MaterialTheme { Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { m.draft?.let {
            EntryFinancialFields(m,it);EntryBankFields(m,it)
        } } } }
        ui.onNodeWithTag("entry-payment").performScrollTo().performClick()
        ui.onNodeWithText("Chèque").performScrollTo().performClick()
        ui.onNodeWithTag("entry-chequebook").performScrollTo().assertIsDisplayed()
        ui.onNodeWithTag("bank-cheque-number").performScrollTo().assertTextContains("0001")
        ui.runOnIdle {
            assertEquals(1L,m.chequebooks.single().next);m.cancelEntry();m.beginEntry();m.selectDraftPayment("Chèque")
            m.updateDraft(m.draft!!.copy(amount="10",description="Fixture cheque",category="Food"))
            assertTrue(m.saveEntry(Locale.US,LocalDate.now().toString()))
            m.beginEntry();m.selectDraftPayment("Chèque");assertEquals(2L,m.chequebooks.single().next)
        }
        ui.onNodeWithTag("bank-cheque-number").performScrollTo().assertTextContains("0002")
    }
}
