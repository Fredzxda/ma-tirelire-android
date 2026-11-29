package org.matirelire.android

import android.view.View
import android.view.ViewGroup
import android.view.inspector.WindowInspector
import android.widget.DatePicker
import android.widget.TimePicker
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.*
import org.junit.Assert.*
import java.math.BigDecimal
import java.time.LocalDate
import java.util.Locale

class BankFieldsDeviceTest {
    @get:Rule val ui=createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private fun descendants(v:View):Sequence<View> = sequence {
        yield(v);if(v is ViewGroup) for(i in 0 until v.childCount) yieldAll(descendants(v.getChildAt(i)))
    }
    private fun views()=WindowInspector.getGlobalWindowViews().flatMap { descendants(it).toList() }
    @Test fun nativePickersAndReferencesSaveAndReopenWithoutChangingBalanceRules() {
        val today=LocalDate.now()
        val model=DemoViewModel().apply {
            initialize(listOf(DemoTransaction(1,0,"Fixture",BigDecimal("-1.00"),"Food","Card",today.toString())))
            beginEntry(today);updateDraft(draft!!.copy(amount="10",description="Bank fixture",category="Food",payment="Card"))
        }
        val before=model.balance(0)
        ui.runOnUiThread { ui.activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
        ui.setContent { MaterialTheme { Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            model.draft?.let { EntryBankFields(model,it) }
            Button(onClick={model.saveEntry(Locale.US,"unused")},modifier=Modifier.testTag("bank-fixture-save")) { Text("Save fixture") }
        } } }
        ui.onNodeWithTag("bank-fields-toggle").performClick()
        ui.onNodeWithTag("bank-time").performScrollTo().performClick()
        ui.runOnIdle { views().filterIsInstance<TimePicker>().single().apply { hour=14;minute=35 };views().single { it.id==android.R.id.button1 }.performClick() }
        ui.onNodeWithTag("bank-value-date").performScrollTo().performClick()
        val value=today.plusDays(2)
        ui.runOnIdle { views().filterIsInstance<DatePicker>().single().updateDate(value.year,value.monthValue-1,value.dayOfMonth);views().single { it.id==android.R.id.button1 }.performClick() }
        ui.onNodeWithTag("bank-cheque-number").performScrollTo().performTextInput("0073")
        ui.onNodeWithTag("bank-statement-number").performScrollTo().performTextInput("R-2026-11")
        ui.onNodeWithTag("bank-fixture-save").performScrollTo().performClick()
        ui.runOnIdle {
            assertNull(model.draft)
            val row=model.transactions.last()
            assertEquals(BankDetails("14:35",value.toString(),"0073","R-2026-11"),row.bank)
            assertEquals(before-BigDecimal("10.00"),model.balance(0))
            model.restoreData(SnapshotCodec.decode(SnapshotCodec.encode(model.exportData())))
            model.editEntry(row.id,Locale.US)
            assertEquals(row.bank,model.draft!!.bank)
        }
        ui.onNodeWithTag("bank-cheque-number").performScrollTo().assertTextContains("0073")
    }
}
