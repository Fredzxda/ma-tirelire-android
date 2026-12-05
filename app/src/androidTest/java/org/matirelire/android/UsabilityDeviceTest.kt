package org.matirelire.android

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.*
import org.junit.Assert.*
import java.math.BigDecimal
import java.time.LocalDate

/** Synthetic state only; no personal vault or Android authentication secrets. */
class UsabilityDeviceTest {
    @get:Rule val ui=createAndroidComposeRule<androidx.activity.ComponentActivity>()
    @Before fun awake() { ui.runOnUiThread { ui.activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) } }
    private fun model()=DemoViewModel().apply {
        initialize(listOf(
            DemoTransaction(1,0,"Other account",BigDecimal("-99.00"),"Food","Card",LocalDate.now().toString()),
            DemoTransaction(2,1,"Second account",BigDecimal("-12.34"),"Food","Card",LocalDate.now().toString()),
            DemoTransaction(3,1,"Other amount",BigDecimal("-50.00"),"Food","Card",LocalDate.now().toString())))
        ensureAccountNames(listOf("Current","Savings"))
    }
    @Test fun bankFieldsHideObsoleteFieldsAndShowChequeOnlyForCheque() {
        val m=model();m.addPayment("Chèque");m.beginEntry()
        m.updateDraft(m.draft!!.copy(payment="Card"))
        ui.setContent { MaterialTheme { Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { m.draft?.let { EntryBankFields(m,it) } } } }
        ui.onNodeWithTag("bank-fields-toggle").performClick()
        ui.onNodeWithTag("bank-value-date").assertExists()
        ui.onNodeWithTag("bank-time").assertDoesNotExist()
        ui.onNodeWithTag("bank-statement-number").assertDoesNotExist()
        ui.onNodeWithTag("bank-cheque-number").assertDoesNotExist()
        ui.runOnIdle { m.selectDraftPayment("Chèque") }
        ui.onNodeWithTag("bank-cheque-number").performScrollTo().performTextInput("0073")
        ui.runOnIdle { m.selectDraftPayment("Card") }
        ui.onNodeWithTag("bank-cheque-number").assertDoesNotExist()
        ui.runOnIdle { assertEquals("0073",m.draft!!.bank.chequeNumber) }
    }
    @Test fun navigationResumeKeepsSecondAccountAmountSearchAndNewEntryTarget() {
        val m=model();m.account.intValue=1;m.destination.intValue=1
        m.accountPeriod=AccountPeriod(scope=PeriodScope.ALL);m.searchQuery="12,34";m.operationsMenu=OperationsMenu.SEARCH
        val data=m.exportData();val resume=NavigationResume();var bytes=ByteArray(0)
        resume.capture(m) { bytes=it.copyOf() }
        m.clearSensitive();assertEquals("",m.searchQuery)
        m.restoreData(data);resume.restore(m) { bytes.copyOf() };bytes.fill(0)
        ui.setContent { MaterialTheme { TransactionsScreen(m.accountNames,m.account.intValue,m.balance(m.account.intValue),m.balance(m.account.intValue,true),
            m.transactions.filter { it.account==m.account.intValue },onAccount={m.account.intValue=it},onToggle={},onReconcile={},onEdit={},onNew={m.beginEntry()},model=m) } }
        ui.onNodeWithTag("operation-2").assertExists()
        ui.onNodeWithTag("operation-1").assertDoesNotExist()
        ui.onNodeWithTag("operation-3").assertDoesNotExist()
        ui.onNodeWithTag("operations-add").performClick()
        ui.runOnIdle { assertEquals(1,m.account.intValue);assertEquals(1,m.draft!!.account);assertEquals("12,34",m.searchQuery) }
    }
}
