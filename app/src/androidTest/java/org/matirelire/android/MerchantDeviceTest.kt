package org.matirelire.android

import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import android.content.pm.ActivityInfo
import android.content.res.Configuration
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

/** Isolated components, never the personal vault. */
class MerchantDeviceTest {
    @get:Rule val ui=createAndroidComposeRule<androidx.activity.ComponentActivity>()
    @Composable private fun Form(m: DemoViewModel) {
        MaterialTheme { Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            EntryFinancialFields(m,m.draft!!)
            Button(onClick={},modifier=Modifier.testTag("last-action")) { Text("End") }
        } }
    }
    @Test fun merchantSuggestionAndManualOverrideRemainReachableInPortraitAndLandscape() {
        ui.runOnUiThread {
            ui.activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            ui.activity.requestedOrientation=ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        ui.waitUntil(10_000) { ui.activity.resources.configuration.orientation==Configuration.ORIENTATION_PORTRAIT }
        val m=DemoViewModel().apply {
            initialize(listOf(DemoTransaction(1,0,"Fixture shop",BigDecimal("-10.00"),"Food","Card","2026-12-05",merchant="Merchant fixture")))
            beginEntry()
        }
        ui.setContent { Form(m) }
        ui.onNodeWithTag("entry-description").performScrollTo().performTextInput("Fixture")
        ui.onNodeWithTag("description-suggestion-1").performClick()
        ui.onNodeWithTag("entry-merchant").performScrollTo().assertTextContains("Merchant fixture")
        ui.onNodeWithTag("entry-merchant").performTextReplacement("My merchant")
        ui.runOnUiThread { ui.activity.requestedOrientation=ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
        ui.waitUntil(10_000) { ui.activity.resources.configuration.orientation==Configuration.ORIENTATION_LANDSCAPE }
        ui.runOnUiThread { ui.activity.setContent { Form(m) } }
        ui.onNodeWithTag("entry-merchant").performScrollTo().assertTextContains("My merchant")
        ui.onNodeWithTag("entry-merchant").performTextReplacement("")
        ui.runOnIdle { m.completeDescription();assertEquals("",m.draft!!.merchant) }
        ui.onNodeWithTag("last-action").performScrollTo().assertIsDisplayed()
    }
}
