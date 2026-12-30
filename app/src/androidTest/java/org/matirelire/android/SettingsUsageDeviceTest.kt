package org.matirelire.android

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import java.math.BigDecimal
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** Only synthetic models in an empty activity; no real permissions, notifications or vault. */
class SettingsUsageDeviceTest {
    @get:Rule val ui = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    @Test fun directValueRulesAndCalendarKeepHistoryUnchanged() {
        val model = synthetic()
        var page by mutableStateOf<SettingsDetail?>(null)
        val before = model.transactions.toList()
        ui.setContent { AppTheme {
            when(page) {
                SettingsDetail.VALUE_CALENDAR -> SettingsValueCalendarPage(model)
                else -> SettingsValueDatesPage(model, { page = it })
            }
        } }
        ui.onNodeWithTag("value-rule-enabled").performClick()
        ui.onNodeWithTag("settings-value-dates-body").performScrollToNode(hasTestTag("value-delay-plus"))
        ui.onNodeWithTag("value-delay-plus").performClick()
        ui.runOnIdle { assertEquals(1, model.valueDateSettings.rules.single().days) }
        ui.onNodeWithTag("settings-value-dates-body").performScrollToNode(hasTestTag("settings-value-calendar"))
        ui.onNodeWithTag("settings-value-calendar").performClick()
        ui.onNodeWithTag("settings-calendar-body").performScrollToNode(hasTestTag("settings-closed-day-1"))
        ui.onNodeWithTag("settings-closed-day-1").performClick()
        ui.runOnIdle {
            assertTrue(1 in model.valueDateSettings.closedWeekdays)
            assertEquals(before, model.transactions.toList())
        }
    }
    @Test fun landscapeLargeTextReachesThresholdSaveAndDisplayWithoutDialogs() {
        ui.runOnUiThread { ui.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
        ui.waitUntil(10_000) { ui.activity.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE }
        val model = synthetic()
        var display by mutableStateOf(false)
        ui.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1.5f)) { AppTheme {
                if (display) SettingsDisplayPage(model) else SettingsThresholdsPage(model)
            } }
        }
        ui.onNodeWithTag("settings-thresholds-body").performScrollToNode(hasTestTag("alerts-threshold"))
        ui.onNodeWithTag("alerts-threshold").performTextInput("10")
        ui.onNodeWithTag("settings-thresholds-body").performScrollToNode(hasTestTag("alerts-threshold-save"))
        ui.onNodeWithTag("alerts-threshold-save").performClick()
        ui.runOnIdle {
            assertEquals("10", model.alertSettings.thresholds[0])
            display = true
        }
        ui.onNodeWithTag("settings-display-body").performScrollToNode(hasTestTag("settings-show-icons"))
        ui.onNodeWithTag("settings-show-icons").performClick()
        ui.runOnIdle { assertFalse(model.showCategoryIcons) }
    }
    private fun synthetic() = DemoViewModel().apply {
        restoreData(LedgerData(listOf(DemoTransaction(1,0,"Synthetic",BigDecimal("-1.00"),"Food","Card","2026-12-30")),
            listOf("Food"), listOf("Card"), listOf(BigDecimal.ZERO), null, accountNames = listOf("Synthetic")))
    }
}
