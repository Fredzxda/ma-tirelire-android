package org.matirelire.android

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.math.BigDecimal
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** Captures actual composables in an empty activity, with synthetic fixtures only. */
class VisualFidelityDeviceTest {
    @get:Rule val ui = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    @Test fun captureApprovedScreens() {
        ui.runOnUiThread { ui.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT }
        ui.waitUntil(10_000) {
            ui.activity.resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT &&
                ui.activity.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)
        }
        ui.runOnUiThread {
            ui.activity.configureSystemBars()
            ui.activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        val today = LocalDate.of(2026, 12, 26)
        val names = listOf("Compte courant", "Épargne")
        fun transaction(id: Long, description: String, amount: String, category: String) =
            DemoTransaction(id, 0, description, amount.toBigDecimal(), category, "Carte", today.toString())
        val forecastSeries = "00000000-0000-0000-0000-000000000001"
        val pendingSeries = "00000000-0000-0000-0000-000000000002"
        val confirmedSeries = "00000000-0000-0000-0000-000000000003"
        val operationRows = listOf(
            transaction(1, "Abonnement transport", "-38.00", "Transport").copy(date = "2026-12-28",
                seriesId = forecastSeries, occurrence = 0, amountConfirmed = false),
            transaction(2, "Courses", "-46.80", "Alimentation").copy(date = "2026-12-26", cleared = true),
            transaction(3, "Électricité", "-64.20", "Logement").copy(date = "2026-12-24",
                seriesId = pendingSeries, occurrence = 0, amountConfirmed = false),
            transaction(4, "Salaire", "2600.00", "Revenus").copy(date = "2026-12-23",
                seriesId = confirmedSeries, occurrence = 0, cleared = true),
            transaction(5, "Courses du marché", "-32.40", "Alimentation").copy(date = "2026-12-19", cleared = true),
            transaction(6, "Courses", "-58.10", "Alimentation").copy(date = "2026-12-12", cleared = true))
        val operationData = LedgerData(operationRows,
            listOf("Alimentation", "Logement", "Revenus", "Transport"), listOf("Carte"),
            listOf("2250.00".toBigDecimal(), BigDecimal.ZERO), null, accountNames = names,
            anticipation = Anticipation.MONTH_END,
            rules = operationRows.filter { it.seriesId != null }.map { row ->
                RecurringRule(requireNotNull(row.seriesId), row.date, RepeatFrequency.MONTH,
                    row.account, null, row.amount, row.description, row.category, row.payment, next = 1)
            })
        val operations = DemoViewModel().apply {
            restoreData(SnapshotCodec.decode(SnapshotCodec.encode(operationData)))
            generateDue(today)
        }
        val statistics = DemoViewModel().apply {
            restoreData(LedgerData(listOf(
                transaction(11, "Loyer", "-1000.00", "Loyer"),
                transaction(12, "Énergie", "-200.00", "Énergie"),
                transaction(13, "Courses", "-600.00", "Alimentation"),
                transaction(14, "Transport", "-360.00", "Transport"),
                transaction(15, "Loisirs", "-240.00", "Loisirs"),
                transaction(16, "Salaire", "3600.00", "Revenus")),
                listOf("Logement", "Loyer", "Énergie", "Alimentation", "Transport", "Loisirs", "Revenus"),
                listOf("Carte"), listOf(BigDecimal.ZERO, BigDecimal.ZERO), null, accountNames = names,
                referenceOptions = mapOf(
                    ReferenceCatalog.key(true, "Loyer") to ReferenceOptions(parent = "Logement"),
                    ReferenceCatalog.key(true, "Énergie") to ReferenceOptions(parent = "Logement"))))
            generateDue(today)
            openStatistics()
            statisticsExpanded = setOf("category:Logement")
            statisticsDraft = statisticsDraft!!.copy(accounts = setOf(0, 1), metric = StatisticsMetric.EXPENSE,
                view = StatisticsView.PIE, sort = StatisticsSort.EXPENSE, ascending = false)
        }
        val suggestions = DemoViewModel().apply {
            restoreData(LedgerData(listOf(
                transaction(21, "Courses alimentaires", "-46.80", "Alimentation"),
                transaction(22, "Courses du marché", "-32.00", "Alimentation"),
                transaction(23, "Courses maison", "-24.00", "Alimentation")),
                listOf("Alimentation"), listOf("Carte"), listOf(BigDecimal.ZERO, BigDecimal.ZERO),
                null, accountNames = names))
            generateDue(today)
            beginEntry(today)
            updateDraft(draft!!.copy(amount = "46.80", category = "Alimentation", payment = "Carte"))
        }
        val accounts = DemoViewModel().apply {
            restoreData(LedgerData(emptyList(), emptyList(), emptyList(),
                listOf(BigDecimal("2250.00"), BigDecimal("5000.00")), null, accountNames = names))
            generateDue(today)
        }
        var phase by mutableIntStateOf(0)
        var accountTotal = ""
        ui.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1f)) {
                AppTheme {
                    accountTotal = money(BigDecimal("7250.00"), "EUR")
                    SystemBarFrame {
                        Surface {
                            Column(Modifier.fillMaxSize().navigationBarsPadding()) {
                                Box(Modifier.weight(1f)) {
                                    when (phase) {
                                        0 -> TransactionsScreen(names, 0, "2250.00".toBigDecimal(), "2325.00".toBigDecimal(),
                                            operations.transactions, {}, {}, {}, {}, {}, operations)
                                        1 -> StatisticsScreen(statistics)
                                        3 -> AccountsScreen(names, names.indices.map { accounts.balance(it) },
                                            names.indices.map { accounts.balance(it, clearedOnly = true) }, accounts, {}, {}, {})
                                        else -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
                                            Text("Nouvelle opération", style = MaterialTheme.typography.titleLarge)
                                            EntrySuggestionHost {
                                                suggestions.draft?.let { EntryFinancialFields(suggestions, it) }
                                            }
                                        }
                                    }
                                }
                                NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                                    listOf(R.string.accounts, R.string.transactions, R.string.visual_statistics_nav, R.string.settings)
                                        .forEachIndexed { index, label ->
                                            AppNavigationItem(index, ui.activity.getString(label),
                                                index == when (phase) { 1 -> 2; 3 -> 0; else -> 1 }, {}, Modifier.weight(1f))
                                        }
                                }
                            }
                        }
                    }
                }
            }
        }
        ui.onNodeWithTag("operations-root").assertIsDisplayed()
        ui.onNodeWithTag("operations-panel").assertDoesNotExist()
        ui.onNodeWithTag("operation-1").assertIsDisplayed()
        ui.onNodeWithText(ui.activity.getString(R.string.recurring_forecast)).assertIsDisplayed()
        ui.onNodeWithText(ui.activity.getString(R.string.recurring_pending)).assertIsDisplayed()
        ui.onNodeWithText(ui.activity.getString(R.string.recurring_confirmed)).assertIsDisplayed()
        capture("operations.png")

        ui.onNodeWithTag("menu-search").performClick()
        ui.onNodeWithTag("operations-query").assertIsDisplayed().performTextInput("Courses")
        ui.onNodeWithTag("operations-advanced").assertIsDisplayed()
        ui.runOnUiThread {
            WindowCompat.getInsetsController(ui.activity.window, ui.activity.window.decorView).hide(WindowInsetsCompat.Type.ime())
        }
        ui.waitForIdle()
        ui.runOnIdle { assertEquals("Courses", operations.searchQuery) }
        ui.onNodeWithTag("operation-2").assertIsDisplayed()
        ui.onNodeWithTag("operation-5").assertIsDisplayed()
        ui.onNodeWithTag("operation-6").assertIsDisplayed()
        ui.onNodeWithTag("operation-1").assertDoesNotExist()
        capture("operations-search.png")

        ui.runOnIdle { phase = 1 }
        ui.waitUntil(10_000) { ui.onAllNodesWithTag("statistics-totals").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithTag("statistics-view-PIE").assertIsDisplayed().assertIsSelected().assertHeightIsAtLeast(48.dp)
        val periodHeight = ui.onNodeWithTag("statistics-previous").fetchSemanticsNode().boundsInRoot.height
        val accountsHeight = ui.onNodeWithTag("statistics-accounts").fetchSemanticsNode().boundsInRoot.height
        val filtersHeight = ui.onNodeWithTag("statistics-filters").fetchSemanticsNode().boundsInRoot.height
        assertEquals(periodHeight, accountsHeight, 1f)
        assertEquals(accountsHeight, filtersHeight, 1f)
        ui.onNodeWithTag("statistics-chart").assertIsDisplayed()
        ui.onNodeWithTag("statistics-legend").assertIsDisplayed()
        capture("statistics.png")
        ui.onNodeWithTag("statistics-scroll").performScrollToNode(hasText("Loyer"))
        ui.onNodeWithText("Loyer").assertIsDisplayed()
        ui.onNodeWithTag("statistics-scroll").performScrollToNode(hasText("Énergie"))
        ui.onNodeWithText("Énergie").assertIsDisplayed()

        ui.runOnIdle { phase = 2 }
        ui.onNodeWithTag("entry-description").performScrollTo().performClick().performTextInput("Cour")
        ui.onNodeWithTag("description-suggestions").assertIsDisplayed()
        ui.onNodeWithTag("description-suggestion-21").assertExists()
        ui.runOnUiThread {
            WindowCompat.getInsetsController(ui.activity.window, ui.activity.window.decorView).hide(WindowInsetsCompat.Type.ime())
        }
        ui.waitForIdle()
        ui.onNodeWithTag("description-suggestions").assertIsDisplayed()
        capture("suggestions.png")
        ui.runOnIdle { phase = 3 }
        ui.onNodeWithTag("account-projection").assertIsDisplayed()
        ui.waitUntil(10_000) {
            ui.onAllNodes(hasText(accountTotal)).fetchSemanticsNodes().size >= 2
        }
        capture("accounts.png")
        ui.runOnIdle { operations.clearSensitive(); statistics.clearSensitive(); suggestions.clearSensitive(); accounts.clearSensitive() }
    }

    private fun capture(name: String) {
        ui.waitForIdle()
        val bitmap = ui.onRoot().captureToImage().asAndroidBitmap()
        val directory = File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null),
            "visual-fidelity").apply { check(exists() || mkdirs()) }
        File(directory, name).outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
    }
}
