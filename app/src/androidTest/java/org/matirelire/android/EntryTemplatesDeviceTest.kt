package org.matirelire.android

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import java.math.BigDecimal
import java.time.LocalDate
import java.util.Locale
import org.junit.*
import org.junit.Assert.*

class EntryTemplatesDeviceTest {
    @get:Rule val ui=createAndroidComposeRule<androidx.activity.ComponentActivity>()
    @Test fun saveFindApplyAndLandscapeControlsRemainReachable() {
        val previous=ui.activity
        if (previous.resources.configuration.orientation!=Configuration.ORIENTATION_LANDSCAPE) {
            ui.runOnUiThread { previous.requestedOrientation=ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
            ui.waitUntil(10000) { ui.activity !== previous && ui.activity.resources.configuration.orientation==Configuration.ORIENTATION_LANDSCAPE &&
                ui.activity.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED) }
        }
        ui.runOnUiThread { ui.activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
        val m=DemoViewModel().apply {
            initialize(listOf(DemoTransaction(1,0,"Fixture",BigDecimal("-1.00"),"Food","Card",LocalDate.now().toString())))
            ensureAccountNames(listOf("Current","Savings"));beginEntry()
            updateDraft(draft!!.copy(amount="25",description="Lunch",category="Food",payment="Card"))
        }
        ui.setContent { MaterialTheme { Column(Modifier.fillMaxSize()) { EntryTemplateButton(m);EntryTemplateDialog(m) } } }
        ui.onNodeWithTag("entry-templates").performClick()
        ui.onNodeWithTag("template-search").performScrollTo().performTextInput("Lunch template")
        ui.onNodeWithTag("template-remember").performScrollTo().performClick()
        ui.onNodeWithTag("template-name").performScrollTo().assertTextContains("Lunch template")
        ui.runOnIdle { assertEquals("",m.templateUi.shortcut);assertEquals("Lunch template",m.templateUi.name) }
        ui.onNodeWithTag("template-shortcut").performTextInput("123456789")
        ui.onNodeWithTag("template-save").performScrollTo().assertIsNotEnabled()
        ui.onNodeWithText(ui.activity.getString(R.string.templates_shortcut_format)).performScrollTo().assertIsDisplayed()
        ui.onNodeWithTag("template-shortcut").performScrollTo().performTextClearance()
        ui.onNodeWithTag("template-shortcut").performScrollTo().performTextInput("L")
        ui.onNodeWithTag("template-save").performScrollTo().performClick()
        ui.onNodeWithTag("template-search").performScrollTo().performTextInput("L")
        val id=m.entryTemplates.single().id
        ui.onNodeWithTag("templates-close").performScrollTo().assertIsDisplayed()
        ui.onNodeWithTag("template-apply-$id").performScrollTo().performClick()
        ui.runOnIdle { assertFalse(m.templateUi.open);assertEquals("Lunch",m.draft!!.description);assertEquals(1,m.transactions.size) }
        ui.runOnUiThread { ui.activity.requestedOrientation=ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
    }
}
