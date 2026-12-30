package org.matirelire.android

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

/** Isolated form components; never opens the user's vault or changes Android settings. */
class EntryLayoutDeviceTest {
    @get:Rule val ui = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    @Before fun awake() { ui.runOnUiThread {
        ui.activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    } }
    private fun model() = DemoViewModel().apply {
        initialize(listOf(DemoTransaction(1, 0, "Fixture", BigDecimal("-5.00"), "Food", "Card", "2026-11-22")))
        ensureAccountNames(listOf("Current", "Savings"))
        editEntry(transactions.first().id, java.util.Locale.FRANCE)
        updateDraft(draft!!.copy(amount = "50", description = "Fixture", category = "Food", payment = "Card", repeatFrequency = RepeatFrequency.MONTH))
    }
    @Test fun portraitCompanionFieldsKeepMostWidthForAmountAndDescription() = companionRows(false)
    @Test fun landscapeCompanionFieldsAndLastActionRemainReachable() = companionRows(true)
    private fun companionRows(landscape: Boolean) {
        ui.runOnUiThread { ui.activity.requestedOrientation = if (landscape) ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT }
        ui.waitUntil(10_000) { ui.activity.resources.configuration.orientation == if (landscape) Configuration.ORIENTATION_LANDSCAPE else Configuration.ORIENTATION_PORTRAIT }
        val m = model()
        ui.setContent { MaterialTheme { Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            EntryFinancialFields(m, m.draft!!)
            EntryRepeat(m, m.draft!!)
            Button(onClick = {}, modifier = Modifier.testTag("entry-last-action")) { Text("Fixture action") }
        } } }
        val amount = ui.onNodeWithTag("entry-amount").fetchSemanticsNode().boundsInRoot
        val currency = ui.onNodeWithTag("currency-selector").fetchSemanticsNode().boundsInRoot
        val density = ui.activity.resources.displayMetrics.density
        assertEquals("Compact fields keep 56 dp at normal text scale", 56f * density, amount.height, 4f)
        assertTrue(amount.left < currency.left)
        assertTrue(amount.width > currency.width)
        assertTrue(kotlin.math.abs(amount.top - currency.top) < 4)
        assertEquals("Currency must keep the same single-line height as the amount",
            amount.height, currency.height, 4f)
        ui.onNodeWithTag("currency-selector").assert(hasAnyDescendant(hasContentDescription(
            ui.activity.getString(R.string.currency_label) + ": EUR")))
        ui.onNodeWithTag("entry-payment").performScrollTo()
        val paymentField = ui.onNodeWithTag("entry-payment").fetchSemanticsNode().boundsInRoot
        assertTrue("Payment owns the row below amount", paymentField.width > amount.width)
        assertEquals("Payment fits one line at normal scale", amount.height, paymentField.height, 4f)
        val bitmap = ui.onRoot().captureToImage().asAndroidBitmap()
        val directory = java.io.File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null),
            "visual-fix087").apply { check(exists() || mkdirs()) }
        java.io.File(directory, if (landscape) "entry-landscape.png" else "entry-portrait.png").outputStream().use {
            assertTrue(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it))
        }
        ui.onNodeWithTag("description-party-row").performScrollTo()
        val description = ui.onNodeWithTag("entry-description").fetchSemanticsNode().boundsInRoot
        val payment = ui.onNodeWithTag("entry-merchant").fetchSemanticsNode().boundsInRoot
        assertTrue(description.left < payment.left)
        assertTrue(description.width > payment.width)
        ui.onNodeWithTag("entry-last-action").performScrollTo().assertIsDisplayed()
    }
    @Test fun paymentAndTransferTargetShareRowAndTemplateIconLivesBeforeHelp() {
        val m = model()
        m.ensureTransferPayment("Transfer")
        m.selectDraftPayment("Transfer")
        ui.setContent { AppTheme { EntryDialog(m.accountNames, m) } }
        ui.onNodeWithTag("entry-templates").assertIsDisplayed()
            .assert(hasContentDescription(ui.activity.getString(R.string.templates_title)))
        ui.onNodeWithTag("entry-transfer-target").performScrollTo()
        val payment = ui.onNodeWithTag("entry-payment").fetchSemanticsNode().boundsInRoot
        val target = ui.onNodeWithTag("entry-transfer-target").fetchSemanticsNode().boundsInRoot
        assertTrue(payment.left < target.left)
        assertEquals(payment.top, target.top, 4f)
        ui.onNodeWithTag("entry-templates").performClick()
        ui.onNodeWithTag("template-search").assertIsDisplayed()
    }
    @Test fun longPaymentUsesFullRowInCreationAndEdition() {
        val m = model()
        m.addPayment("Prélèvement automatique")
        m.cancelEntry()
        m.beginEntry()
        m.selectDraftPayment("Prélèvement automatique")
        ui.setContent { AppTheme { Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            EntryFinancialFields(m, m.draft!!)
        } } }
        ui.onNodeWithTag("entry-payment").performScrollTo()
        val payment = ui.onNodeWithTag("entry-payment").fetchSemanticsNode().boundsInRoot
        val amount = ui.onNodeWithTag("entry-amount").fetchSemanticsNode().boundsInRoot
        assertEquals(amount.height, payment.height, 4f)
        ui.onNodeWithTag("entry-payment").assert(hasAnyDescendant(hasContentDescription(
            ui.activity.getString(R.string.entry_payment_short) + ": Prélèvement automatique")))
        ui.runOnIdle {
            m.cancelEntry()
            m.editEntry(1, java.util.Locale.FRANCE)
            m.updateDraft(m.draft!!.copy(payment = "Prélèvement automatique"))
        }
        assertEquals(payment.height, ui.onNodeWithTag("entry-payment").fetchSemanticsNode().boundsInRoot.height, 4f)
    }
    @Test fun recurrenceHintsOnlyAppearInInformationPopup() = recurrenceHelp(false)
    @Test fun recurringOccurrenceHelpLivesInTitleInformation() = recurrenceHelp(true)
    private fun recurrenceHelp(editingOccurrence: Boolean) {
        val m = model()
        if (editingOccurrence) {
            // The occurrence is synthetic; this test exercises help, never saves it.
            m.transactions[0] = m.transactions[0].copy(seriesId = "synthetic-series", occurrence = 1)
        } else {
            m.cancelEntry()
            m.beginEntry()
            m.updateDraft(m.draft!!.copy(repeatFrequency = RepeatFrequency.MONTH))
        }
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        ui.setContent { AppTheme { EntryDialog(m.accountNames, m) } }
        ui.onNodeWithTag("repeat-information").assertDoesNotExist()
        val hint = if (editingOccurrence) R.string.repeat_remaining_hint else R.string.repeat_limits_hint
        ui.onNodeWithText(context.getString(hint)).assertDoesNotExist()
        ui.onNodeWithText(context.getString(R.string.repeat_confirm_hint)).assertDoesNotExist()
        ui.onNodeWithTag("entry-information").assertIsDisplayed().performClick()
        ui.onNodeWithTag("entry-information-content").assertExists()
        ui.onNodeWithText(context.getString(hint)).performScrollTo().assertIsDisplayed()
        ui.onNodeWithText(context.getString(R.string.repeat_confirm_hint)).performScrollTo().assertIsDisplayed()
        if (editingOccurrence) {
            ui.onNodeWithText(context.getString(R.string.repeat_scope_hint)).performScrollTo().assertIsDisplayed()
        }
    }
    @Test fun creatingExistingPaymentSelectsItWithoutDuplicate() {
        val m = model()
        val before = m.payments.size
        m.updateDraft(m.draft!!.copy(payment = ""))
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        ui.setContent { MaterialTheme {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { EntryFinancialFields(m, m.draft!!) }
        } }
        ui.onNodeWithTag("entry-payment").performScrollTo().performClick()
        ui.onNodeWithText(context.getString(R.string.add_reference, context.getString(R.string.payment))).performClick()
        ui.onNodeWithTag("entry-payment-create-name").performTextInput("  card  ")
        ui.onNodeWithTag("entry-payment-create-confirm").performClick()
        ui.runOnIdle {
            assertEquals(before, m.payments.size)
            assertEquals("Card", m.draft!!.payment)
        }
    }
    @Test fun enlargedTextStacksSelectorsAndStillReachesFinalAction() {
        val m = model()
        ui.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, 1.6f)) {
                MaterialTheme { Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    EntryFinancialFields(m, m.draft!!)
                    EntryRepeat(m, m.draft!!)
                    Button(onClick = {}, modifier = Modifier.testTag("entry-last-action")) { Text("Fixture action") }
                } }
            }
        }
        ui.onNodeWithTag("amount-currency-row").assertDoesNotExist()
        ui.onNodeWithTag("description-party-row").assertDoesNotExist()
        ui.onNodeWithTag("entry-last-action").performScrollTo().assertIsDisplayed()
    }
}
