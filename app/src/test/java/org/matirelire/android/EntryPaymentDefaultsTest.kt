package org.matirelire.android

import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class EntryPaymentDefaultsTest {
    private fun row(id: Long, account: Int = 0, income: Boolean = false, payment: String = "Card") =
        DemoTransaction(id, account, "Fixture", BigDecimal(if (income) "10" else "-10"), "Food", payment, "2026-12-29")
    @Test fun mostRecentlyRecordedPaymentUsesSameAccountDirectionAndAllowedCatalog() {
        val rows = listOf(row(1), row(2, payment = "Cash"), row(3, account = 1, payment = "Other"),
            row(4, income = true, payment = "Income"), row(5, payment = "Hidden"))
        assertEquals("Cash", EntryPaymentDefaults.latest(rows, listOf("Card", "Cash", "Other", "Income"), 0, false))
        assertEquals("Income", EntryPaymentDefaults.latest(rows, listOf("Income"), 0, true))
        assertEquals("", EntryPaymentDefaults.latest(rows, emptyList(), 0, false))
    }
    @Test fun generatedForecastsAndLinkedTransfersDoNotReplaceLastRecordedPayment() {
        val rows = listOf(row(1), row(2, payment = "Cash").copy(seriesId = "fixture-series", amountConfirmed = false),
            row(3, payment = "Transfer").copy(peerId = 4))
        assertEquals("Card", EntryPaymentDefaults.latest(rows, listOf("Card", "Cash", "Transfer"), 0, false))
    }
    @Test fun changingContextFollowsDefaultButKeepsADifferentExplicitPayment() {
        val model = DemoViewModel().apply {
            initialize(listOf(row(1), row(2, income = true, payment = "Income"), row(3, account = 1, payment = "Cash")))
            ensureAccountNames(listOf("Current", "Savings"))
        }
        model.beginEntry()
        assertEquals("Card", model.draft!!.payment)
        model.updateDraft(model.draft!!.copy(income = true))
        assertEquals("Income", model.draft!!.payment)
        model.updateDraft(model.draft!!.copy(account = 1, income = false))
        assertEquals("Cash", model.draft!!.payment)
        model.selectDraftPayment("Card")
        model.updateDraft(model.draft!!.copy(account = 0))
        assertEquals("Card", model.draft!!.payment)
        model.selectDraftPayment("Cash")
        model.updateDraft(model.draft!!.copy(income = true))
        assertEquals("Cash", model.draft!!.payment)
    }
    @Test fun beginningAnEntryReusesOnlyPaymentAndAnExistingDraftKeepsItsChoice() {
        val model = DemoViewModel().apply { initialize(listOf(row(1), row(2, payment = "Cash"))) }
        model.beginEntry(LocalDate.of(2026, 12, 29))
        assertEquals("Cash", model.draft!!.payment)
        assertEquals("", model.draft!!.amount)
        assertEquals("", model.draft!!.description)
        assertEquals("", model.draft!!.bank.chequeNumber)
        model.updateDraft(model.draft!!.copy(payment = "Card"))
        model.beginEntry()
        assertEquals("Card", model.draft!!.payment)
        model.cancelEntry()
        model.editEntry(1, java.util.Locale.FRANCE)
        assertEquals("Card", model.draft!!.payment)
    }
}
