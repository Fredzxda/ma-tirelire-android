package org.matirelire.android

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** Only a presentation component with synthetic callbacks; no vault/controller is instantiated. */
class SettingsVaultDeviceTest {
    @get:Rule val ui = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    @Test fun backupConfigurationPortraitRequiresMatchingSecretsAndClearsAfterSave() = exercise(false)
    @Test fun backupConfigurationLandscapeLargeTextKeepsSaveReachable() = exercise(true)
    @Test fun exportInputSurvivesPageMaskAndIsClearedWhenLeaving() {
        val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Main.immediate)
        val coordinator = ExportCoordinator(ui.activity, scope)
        val shown = androidx.compose.runtime.mutableStateOf(true)
        ui.setContent { AppTheme {
            if (shown.value) SettingsBody("settings-export-test-body") { SettingsExportReadForm(coordinator, false) }
        } }
        try {
            ui.onNodeWithTag("settings-export-password").performScrollTo().performTextInput("Synthetic local password")
            ui.onNodeWithTag("settings-export-read").performScrollTo().performClick()
            ui.onNodeWithText(ui.activity.getString(R.string.export_plain_confirm)).performClick()
            ui.runOnIdle {
                assertTrue(coordinator.inputRequested)
                assertTrue(coordinator.settingsRead)
                coordinator.consumeInputRequest()
                shown.value = false
            }
            ui.onNodeWithTag("settings-export-password").assertDoesNotExist()
            ui.runOnIdle {
                assertEquals(ExportSource.EncryptedFile, coordinator.source)
                // A rejected provider proves the retained input reached validation after the page disappeared.
                coordinator.selectInput(android.net.Uri.parse("content://unsupported-provider/synthetic"))
            }
            ui.waitUntil(10_000) { coordinator.feedback == R.string.export_read_failed }
            ui.runOnIdle {
                assertTrue(coordinator.requestSettingsInput("Synthetic local password"))
                coordinator.leaveSettingsRead()
                assertFalse(coordinator.inputRequested)
                assertFalse(coordinator.settingsRead)
                assertNull(coordinator.source)
                coordinator.selectInput(android.net.Uri.parse("content://unsupported-provider/stale"))
                assertNull(coordinator.feedback)
            }
        } finally {
            ui.runOnIdle { coordinator.clear() }
            scope.coroutineContext[kotlinx.coroutines.Job]?.cancel()
        }
    }

    private fun exercise(landscape: Boolean) {
        ui.runOnUiThread {
            ui.activity.requestedOrientation = if (landscape) ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            ui.activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        ui.waitUntil(10_000) { ui.activity.resources.configuration.orientation == if (landscape) Configuration.ORIENTATION_LANDSCAPE else Configuration.ORIENTATION_PORTRAIT }
        var saves = 0
        ui.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, if (landscape) 1.5f else 1f)) {
                AppTheme {
                    SettingsBody("settings-test-body") {
                        BackupConfigurationForm(true, false, {}, { value ->
                            assertEquals("synthetic-secret-16", value)
                            saves++
                        })
                    }
                }
            }
        }
        ui.onNodeWithTag("settings-backup-password").performScrollTo().performTextInput("synthetic-secret-16")
        ui.onNodeWithTag("settings-backup-confirm").performScrollTo().performTextInput("different")
        ui.onNodeWithTag("settings-backup-save").performScrollTo().assertIsNotEnabled()
        ui.onNodeWithTag("settings-backup-confirm").performScrollTo().performTextReplacement("synthetic-secret-16")
        ui.onNodeWithTag("settings-backup-save").performScrollTo().assertIsEnabled().performClick()
        ui.runOnIdle { assertEquals(1, saves) }
        ui.onNodeWithTag("settings-backup-save").assertIsNotEnabled()
        assertEquals("", ui.onNodeWithTag("settings-backup-password").fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
        assertEquals("", ui.onNodeWithTag("settings-backup-confirm").fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
    }
}
