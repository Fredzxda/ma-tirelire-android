package org.matirelire.android

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.*
import org.junit.Assert.*
import java.math.BigDecimal
import java.time.LocalDate

/** Two focused synthetic tests; never opens the personal vault. */
class PartiesDeviceTest {
    @get:Rule val ui=createAndroidComposeRule<androidx.activity.ComponentActivity>()
    @Before fun awake() { ui.runOnUiThread { ui.activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) } }
    private fun model()=DemoViewModel().apply {
        initialize(listOf(
            DemoTransaction(1,0,"Fixture",BigDecimal("-25.75"),"Food","Card",LocalDate.now().toString(),cleared=true,merchant="Employer"),
            DemoTransaction(2,0,"Fixture",BigDecimal("25.50"),"Food","Card",LocalDate.now().toString())))
        ensureAccountNames(listOf("Current","Savings"));ensureTransferPayment("Transfer");beginEntry()
    }
    @Composable private fun Form(m: DemoViewModel) { MaterialTheme { Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        EntryHelp(m.draft!!,linked=false);EntryFinancialFields(m,m.draft!!)
        Button(onClick={},modifier=Modifier.testTag("last-action")) { Text("End") }
    } } }
    @Test fun compactRowsIndependentPartyAndInternalTransferInformation() {
        ui.runOnUiThread { ui.activity.requestedOrientation=ActivityInfo.SCREEN_ORIENTATION_PORTRAIT }
        ui.waitUntil(10_000) { ui.activity.resources.configuration.orientation==Configuration.ORIENTATION_PORTRAIT }
        val m=model();ui.setContent { Form(m) }
        val amount=ui.onNodeWithTag("entry-amount").fetchSemanticsNode().boundsInRoot
        val currency=ui.onNodeWithTag("currency-selector").fetchSemanticsNode().boundsInRoot
        val payment=ui.onNodeWithTag("entry-payment").fetchSemanticsNode().boundsInRoot
        assertTrue(amount.left<currency.left && currency.left<payment.left)
        assertTrue(kotlin.math.abs(amount.top-payment.top)<4)
        ui.onNodeWithTag("entry-merchant").performScrollTo().performTextInput("Emp")
        ui.onNodeWithTag("party-suggestion-0").performClick()
        ui.runOnIdle { assertEquals("Employer",m.draft!!.merchant);assertEquals("",m.draft!!.description);assertEquals("",m.draft!!.payment);assertEquals("",m.draft!!.category) }
        ui.runOnIdle { m.updateDraft(m.draft!!.copy(payment="Transfer",transferTarget=1)) }
        ui.onNodeWithTag("entry-merchant").assertDoesNotExist()
        ui.onNodeWithTag("entry-information-content").assertDoesNotExist()
        ui.onNodeWithTag("entry-information").performScrollTo().performClick()
        ui.onNodeWithTag("entry-information-content").assertExists()
        ui.onNodeWithText(ui.activity.getString(android.R.string.ok)).performClick()
        ui.runOnUiThread { ui.activity.requestedOrientation=ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
        ui.waitUntil(10_000) { ui.activity.resources.configuration.orientation==Configuration.ORIENTATION_LANDSCAPE }
        ui.runOnUiThread { ui.activity.setContent { Form(m) } }
        ui.onNodeWithTag("entry-transfer-target").performScrollTo().assertIsDisplayed()
        val target=ui.onNodeWithTag("entry-transfer-target").fetchSemanticsNode().boundsInRoot
        val pay=ui.onNodeWithTag("entry-payment").fetchSemanticsNode().boundsInRoot
        assertTrue(kotlin.math.abs(target.right-pay.right)<4);assertTrue(target.top>pay.top)
        ui.onNodeWithTag("last-action").performScrollTo().assertIsDisplayed()
    }
    @Test fun clearingSearchFiltersCombineWithPartialAmountAndRemainActiveWhenClosed() {
        val m=model();m.cancelEntry();m.operationsMenu=OperationsMenu.SEARCH;m.accountPeriod=AccountPeriod(scope=PeriodScope.ALL)
        ui.setContent { MaterialTheme { TransactionsScreen(m.accountNames,0,m.balance(0),m.balance(0,true),m.transactions,
            onAccount={},onToggle={},onReconcile={},onEdit={},onNew={},model=m) } }
        ui.onNodeWithTag("operations-query").performTextInput("25")
        ui.onNodeWithTag("operation-1").assertExists();ui.onNodeWithTag("operation-2").assertExists()
        ui.onNodeWithTag("operations-clearing-filter").performClick();ui.onNodeWithTag("clearing-UNCLEARED").performScrollTo().assertIsDisplayed().performClick()
        ui.runOnIdle { assertEquals(ClearingFilter.UNCLEARED,m.clearingFilter) }
        ui.waitUntil(5_000) { ui.onAllNodesWithTag("operation-1").fetchSemanticsNodes().isEmpty() }
        ui.onNodeWithTag("operation-1").assertDoesNotExist();ui.onNodeWithTag("operation-2").assertExists()
        ui.onNodeWithTag("operations-clearing-filter").performClick();ui.onNodeWithTag("clearing-CLEARED").performScrollTo().assertIsDisplayed().performClick()
        ui.runOnIdle { assertEquals(ClearingFilter.CLEARED,m.clearingFilter) }
        ui.waitUntil(5_000) { ui.onAllNodesWithTag("operation-2").fetchSemanticsNodes().isEmpty() }
        ui.onNodeWithTag("operation-1").assertExists();ui.onNodeWithTag("operation-2").assertDoesNotExist()
        ui.runOnIdle { m.operationsMenu=OperationsMenu.NONE }
        ui.onNodeWithTag("menu-search-active", useUnmergedTree = true).assertExists()
        ui.onNodeWithTag("operation-2").assertDoesNotExist()
    }
}
