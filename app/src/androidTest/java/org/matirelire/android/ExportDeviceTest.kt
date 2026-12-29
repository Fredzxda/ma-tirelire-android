package org.matirelire.android

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

/** Component journeys in a blank activity, using synthetic data only. */
class ExportDeviceTest {
    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()
    @Before fun awake() {
        ui.runOnUiThread { ui.activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
    private fun source(): ExportSource.Operations {
        val today = LocalDate.now()
        val model = DemoViewModel().apply {
            initialize(listOf(DemoTransaction(1, 0, "Fixture export", BigDecimal("-12.34"), "Food", "Card", today.toString())))
        }
        return ExportSource.Operations(model.exportData(), model.transactions.toList())
    }
    private fun orient(landscape: Boolean) {
        ui.runOnUiThread { ui.activity.requestedOrientation = if (landscape) ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT }
        ui.waitUntil(10_000) { ui.activity.resources.configuration.orientation ==
            if (landscape) Configuration.ORIENTATION_LANDSCAPE else Configuration.ORIENTATION_PORTRAIT }
    }
    @Test fun encryptionIsDefaultAndMatchingPasswordIsRequired() {
        orient(false)
        var encryptedRequest: Pair<Boolean, String>? = null
        ui.setContent { AppTheme {
            ExportOptionsDialog(source = remember { source() }, busy = false, onCancel = {},
                onExport = { encrypted, password -> encryptedRequest = encrypted to password }, onRead = {})
        } }
        ui.onNodeWithTag("export-format-true").assertIsSelected()
        ui.onNodeWithTag("export-save").performScrollTo().assertIsNotEnabled()
        ui.onNodeWithTag("export-password").performScrollTo().performTextInput("Une phrase locale 2026!")
        ui.onNodeWithTag("export-password-confirm").performScrollTo().performTextInput("Une phrase locale 2027!")
        ui.onNodeWithTag("export-save").performScrollTo().assertIsNotEnabled()
        ui.onNodeWithTag("export-password-confirm").performScrollTo().performTextClearance()
        ui.onNodeWithTag("export-password-confirm").performTextInput("Une phrase locale 2026!")
        ui.onNodeWithTag("export-save").performScrollTo().assertIsEnabled().performClick()
        ui.runOnIdle { assertEquals(true to "Une phrase locale 2026!", encryptedRequest) }
        ui.onNodeWithTag("export-confirm-plain").assertDoesNotExist()
    }
    @Test fun plainExportMustBeConfirmedEveryTimeAndCanBeCancelled() {
        orient(false)
        var opened by mutableStateOf(true)
        var count = 0
        val selection = source()
        ui.setContent { AppTheme {
            if (opened) ExportOptionsDialog(selection, false, { opened = false },
                { encrypted, password -> assertFalse(encrypted); assertEquals("", password); count++; opened = false }, {})
        } }
        ui.onNodeWithTag("export-format-false").performClick()
        ui.onNodeWithTag("export-save").performScrollTo().performClick()
        ui.runOnIdle { assertEquals(0, count) }
        ui.onNodeWithTag("export-cancel-plain").performClick()
        ui.runOnIdle { assertEquals(0, count) }
        ui.onNodeWithTag("export-save").performScrollTo().performClick()
        ui.onNodeWithTag("export-confirm-plain").performClick()
        ui.runOnIdle { assertEquals(1, count); opened = true }
        ui.onNodeWithTag("export-format-true").assertIsSelected()
        ui.onNodeWithTag("export-format-false").performClick()
        ui.onNodeWithTag("export-save").performScrollTo().performClick()
        ui.runOnIdle { assertEquals(1, count) }
        ui.onNodeWithTag("export-confirm-plain").performClick()
        ui.runOnIdle { assertEquals(2, count) }
    }
    @Test fun landscapeLargeTextKeepsPasswordAndLastActionReachable() {
        orient(true)
        var saved = false
        ui.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1.5f)) { AppTheme {
                ExportOptionsDialog(remember { source() }, false, {}, { encrypted, _ -> saved = encrypted }, {})
            } }
        }
        ui.onNodeWithTag("export-password").performScrollTo().performTextInput("Une phrase locale 2026!")
        ui.onNodeWithTag("export-password-confirm").performScrollTo().performTextInput("Une phrase locale 2026!")
        ui.onNodeWithTag("export-cancel").performScrollTo().assertIsDisplayed()
        ui.onNodeWithTag("export-save").performScrollTo().performClick()
        ui.runOnIdle { assertTrue(saved) }
    }
    @Test fun operationsExportUsesFilteredRowsAndPreservesPointingTarget() {
        orient(false)
        val today = LocalDate.now()
        val model = DemoViewModel().apply {
            initialize(listOf(
                DemoTransaction(1, 0, "Fixture current", BigDecimal("-10.00"), "Food", "Card", today.toString()),
                DemoTransaction(2, 0, "Fixture previous", BigDecimal("-20.00"), "Food", "Card", today.minusMonths(1).toString()),
                DemoTransaction(3, 0, "Other current", BigDecimal("5.00"), "Food", "Card", today.toString())))
            ensureAccountNames(listOf("Current", "Savings"))
            generateDue(today)
            searchQuery = "Fixture"
        }
        var exported: List<DemoTransaction>? = null
        ui.setContent { AppTheme {
            TransactionsScreen(model.accountNames, 0, model.balance(0), model.balance(0, true), model.transactions.toList(),
                {}, {}, {}, {}, {}, model, onExport = { exported = it })
        } }
        assertTrue(ui.onNodeWithTag("pointing-1").fetchSemanticsNode().touchBoundsInRoot.height >=
            48f * ui.activity.resources.displayMetrics.density - 1f)
        ui.onNodeWithTag("operation-1").assertIsDisplayed()
        ui.onNodeWithTag("operation-2").assertDoesNotExist()
        ui.onNodeWithTag("operation-3").assertDoesNotExist()
        ui.onNodeWithTag("menu-functions").performClick()
        ui.onNodeWithTag("operations-export").performClick()
        ui.runOnIdle {
            assertEquals(listOf(1L), exported!!.map { it.id })
            assertEquals(OperationsMenu.NONE, model.operationsMenu)
        }
    }
    @Test fun statisticsExportUsesCurrentReportAndExcludesLinkedTransfers() {
        orient(false)
        val today = LocalDate.now()
        val model = DemoViewModel().apply {
            initialize(listOf(
                DemoTransaction(1, 0, "Fixture income", BigDecimal("100.00"), "Income", "Card", today.toString()),
                DemoTransaction(2, 0, "Fixture transfer", BigDecimal("-30.00"), "Food", "Transfer", today.toString(), peerId = 3),
                DemoTransaction(3, 1, "Fixture transfer", BigDecimal("30.00"), "Food", "Transfer", today.toString(), peerId = 2)))
            generateDue(today)
            openStatistics()
        }
        var report: ExportSource.Report? = null
        ui.setContent { AppTheme { StatisticsScreen(model, onExport = { report = it }) } }
        ui.waitUntil(10_000) { ui.onAllNodesWithTag("statistics-totals").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithTag("statistics-export").performScrollTo().performClick()
        ui.runOnIdle {
            assertNotNull(report)
            assertEquals(0, report!!.result.income.compareTo(BigDecimal("100.00")))
            assertEquals(0, report!!.result.expense.compareTo(BigDecimal.ZERO))
            assertEquals(model.statisticsDraft, report!!.preferences)
        }
    }
    @Test fun decryptingRequiresPlainWarningAndClearingDropsPendingSession() {
        orient(false)
        var reads = 0
        ui.setContent { MaterialTheme {
            ExportOptionsDialog(ExportSource.EncryptedFile, false, {}, { _, _ -> fail("Unexpected export") }, { reads++ })
        } }
        ui.onNodeWithTag("export-password").performScrollTo().performTextInput("Une phrase locale 2026!")
        ui.onNodeWithTag("export-save").performScrollTo().performClick()
        ui.runOnIdle { assertEquals(0, reads) }
        ui.onNodeWithTag("export-confirm-plain").performClick()
        ui.runOnIdle {
            assertEquals(1, reads)
            val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main.immediate)
            try {
                val coordinator = ExportCoordinator(ui.activity, scope)
                coordinator.open(source())
                coordinator.clear()
                assertNull(coordinator.source); assertNull(coordinator.outputName)
                assertNull(coordinator.destination); assertFalse(coordinator.busy)
            } finally { scope.coroutineContext[kotlinx.coroutines.Job]?.cancel() }
        }
    }
}
