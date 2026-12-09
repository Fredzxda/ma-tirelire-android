package org.matirelire.android

import android.content.res.Configuration
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*
import java.math.BigDecimal

class ValueDatesDeviceTest {
    @get:Rule val ui=createAndroidComposeRule<androidx.activity.ComponentActivity>()
    @Test fun valueCalendarSettingsReachLastActionInLandscapeAndPortraitWithoutRecreation() {
        val model=DemoViewModel().apply {
            initialize(listOf(DemoTransaction(1,0,"Fixture",BigDecimal("-1.00"),"Food","Card","2026-12-11")))
        }
        ui.runOnUiThread { ui.activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
        var landscape by mutableStateOf(true)
        ui.setContent {
            val base=LocalConfiguration.current
            val config=Configuration(base).apply {
                orientation=if(landscape) Configuration.ORIENTATION_LANDSCAPE else Configuration.ORIENTATION_PORTRAIT
                screenWidthDp=if(landscape) 800 else 400;screenHeightDp=if(landscape) 360 else 800
            }
            CompositionLocalProvider(LocalConfiguration provides config) {
                MaterialTheme { ValueDateSettingsDialog(model) {} }
            }
        }
        ui.onNodeWithTag("value-rule-enabled").performScrollTo().assertIsOff().performClick().assertIsOn()
        ui.onNodeWithTag("value-delay-plus").performScrollTo().performClick()
        ui.runOnIdle { assertEquals(ValueDateRule("Card",false,1),model.valueDateSettings.rules.single()) }
        ui.onNodeWithTag("value-add-closed-date").performScrollTo().assertIsDisplayed()
        ui.onNodeWithTag("value-settings-close").assertIsDisplayed()
        ui.runOnIdle { landscape=false }
        ui.onNodeWithTag("value-add-closed-date").performScrollTo().assertIsDisplayed()
        ui.onNodeWithTag("value-settings-close").assertIsDisplayed()
        ui.runOnIdle { assertEquals(ValueDateRule("Card",false,1),model.valueDateSettings.rules.single()) }
    }
}
