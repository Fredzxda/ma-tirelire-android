package org.matirelire.android

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

/** Synthetic components only; never opens the personal vault. */
class CompactCardsDeviceTest {
    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()
    @Test fun cardCentersVisibleContentAndAmountDoesNotPoint() {
        val today = LocalDate.now()
        val model = DemoViewModel().apply {
            initialize(listOf(DemoTransaction(1, 0, "Fixture compact", BigDecimal("-12.34"), "Food", "Card", today.toString())))
            ensureAccountNames(listOf("Current", "Savings"))
            generateDue(today)
        }
        var edits = 0
        var points = 0
        var displayedAmount = ""
        ui.setContent { AppTheme {
            displayedAmount = money(BigDecimal("-12.34"), "EUR")
            TransactionsScreen(model.accountNames, 0, model.balance(0), model.balance(0, true), model.transactions.toList(),
                {}, { points++ }, {}, { edits++ }, {}, model)
        } }
        ui.waitForIdle()
        val bitmap = ui.onRoot().captureToImage().asAndroidBitmap()
        val directory = java.io.File(androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
            .targetContext.getExternalFilesDir(null), "visual-fix087").apply { check(exists() || mkdirs()) }
        java.io.File(directory, "operations.png").outputStream().use {
            assertTrue(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it))
        }
        val card = ui.onNodeWithTag("operation-1").fetchSemanticsNode().boundsInRoot
        val date = ui.onNodeWithText(OperationDates.display(today.toString(), ui.activity.resources.configuration.locales[0]),
            useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val pointLabel = ui.onNodeWithText(ui.activity.getString(R.string.unmarked), useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val pointer = ui.onNodeWithTag("pointing-1").fetchSemanticsNode()
        // The checkbox is taller than its label: include the entire visible pointing row.
        val visibleBottom = maxOf(pointLabel.bottom, pointer.boundsInRoot.bottom)
        assertEquals("Visible content is centered", date.top - card.top, card.bottom - visibleBottom, 2f)
        val density = ui.activity.resources.displayMetrics.density
        assertTrue("Expanded touch target remains 48 dp", pointer.touchBoundsInRoot.height >= 48f * density - 1f)
        ui.onNode(hasText(displayedAmount) and hasAnyAncestor(hasTestTag("operation-1")),
            useUnmergedTree = true).performTouchInput { click() }
        ui.runOnIdle { assertEquals(1, edits); assertEquals(0, points) }
        ui.onNodeWithTag("pointing-1").performClick()
        ui.runOnIdle { assertEquals(1, edits); assertEquals(1, points) }
    }
    @Test fun sharedRectanglesUseSameTargetHeightAsSegments() {
        ui.setContent { AppTheme { Column {
            AppRectangle("Compte courant", Modifier.testTag("compact-rectangle"), dropdown = true) {}
            AppSegments(listOf(0, 1), 0, { if (it == 0) "Camembert" else "Barres" }, "compact-segments") {}
        } } }
        ui.onNodeWithTag("compact-rectangle").assertHeightIsEqualTo(48.dp)
        ui.onNodeWithTag("compact-segments").assertHeightIsEqualTo(48.dp)
    }
}
