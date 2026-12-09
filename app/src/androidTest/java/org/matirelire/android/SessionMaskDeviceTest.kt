package org.matirelire.android

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.*
import org.junit.Assert.*

/** Synthetic state only: neither the personal vault nor native authentication is bypassed. */
class SessionMaskDeviceTest {
    @get:Rule val ui=createAndroidComposeRule<androidx.activity.ComponentActivity>()
    @Test fun concealedFinancialContentIsRemovedAndDraftRemainsInTheModel() {
        ui.runOnUiThread { ui.activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
        val model=DemoViewModel().apply { initialize(emptyList());account.intValue=1;beginEntry();updateDraft(draft!!.copy(description="Fixture lookup")) }
        var covered by mutableStateOf(false)
        ui.setContent { MaterialTheme { VaultSessionMask(covered) {
            PinnedLabelField(model.draft!!.description,{model.changeDescription(it)},"Fixture",Modifier.testTag("grace-draft"),maxLength=100)
        } } }
        ui.onNodeWithTag("grace-draft").assertTextContains("Fixture lookup")
        ui.runOnIdle { covered=true }
        ui.onNodeWithTag("vault-session-covered").assertExists()
        ui.onNodeWithTag("grace-draft").assertDoesNotExist()
        ui.runOnIdle { assertEquals(1,model.draft!!.account);assertEquals("Fixture lookup",model.draft!!.description);covered=false }
        ui.onNodeWithTag("grace-draft").assertTextContains("Fixture lookup")
    }
}
