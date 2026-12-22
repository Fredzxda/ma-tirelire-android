package org.matirelire.android

import java.math.BigDecimal
import java.time.LocalDate
import java.util.Locale
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class AdvancedSearchTest {
    private val today = LocalDate.of(2026, 12, 22)
    private val rows = listOf(
        DemoTransaction(1, 0, "Café", BigDecimal("-12.50"), "Food", "Card", "2026-12-01",
            bank = BankDetails(chequeNumber = "0012", statementNumber = "R-01")),
        DemoTransaction(2, 0, "Salary", BigDecimal("1250"), "Income", "Transfer", "2026-12-22", cleared = true),
        DemoTransaction(3, 0, "Forecast", BigDecimal("-20"), "Food", "Cash", "2026-12-31",
            seriesId = "series", occurrence = 1, amountConfirmed = false),
        DemoTransaction(4, 0, "Ready", BigDecimal("-20"), "Bills", "Card", "2027-01-01",
            cleared = true, seriesId = "series", occurrence = 2, amountConfirmed = false, readyToConfirm = true),
        DemoTransaction(5, 0, "Confirmed", BigDecimal("-20"), "Bills", "Card", "2026-12-22",
            seriesId = "series", occurrence = 0),
    )
    private fun find(criteria: AdvancedSearch = AdvancedSearch(), query: String = "",
        clearing: ClearingFilter = ClearingFilter.ANY, source: List<DemoTransaction> = rows) =
        AdvancedTransactionSearch.filter(source, query, clearing, criteria).map { it.id }

    @Test fun allAnyAndNorCombineOnlyActiveCriteria() {
        val base = AdvancedSearch(category = "Food", payment = "Card")
        assertEquals(listOf(1L), find(base))
        assertEquals(listOf(1L, 3L, 4L, 5L), find(base.copy(logic = SearchLogic.ANY)))
        assertEquals(listOf(2L), find(base.copy(logic = SearchLogic.NONE)))
        SearchLogic.entries.forEach { assertEquals(rows.map { row -> row.id }, find(AdvancedSearch(logic = it))) }
        assertEquals(listOf(1L), find(AdvancedSearch(category = "Food"), "cafe 12"))
        // Within the text criterion all words still have to match.
        assertEquals(emptyList<Long>(), find(AdvancedSearch(), "cafe cash"))
    }

    @Test fun outerPeriodAndClearingNeverBecomeAlternatives() {
        val period = AccountPeriod(scope = PeriodScope.RANGE, from = LocalDate.of(2026, 12, 1),
            until = LocalDate.of(2026, 12, 31))
        val scoped = period.filter(rows, today)
        assertEquals(listOf(1L, 3L, 5L), find(AdvancedSearch(logic = SearchLogic.ANY, payment = "Card"),
            query = "forecast", clearing = ClearingFilter.UNCLEARED, source = scoped))
        assertEquals(listOf(1L, 3L), find(AdvancedSearch(logic = SearchLogic.NONE, category = "Bills"),
            clearing = ClearingFilter.UNCLEARED, source = scoped))
    }

    @Test fun signedAmountsUseExactDecimalComparisonsInAccountCurrency() {
        val base = AdvancedSearch(amountMatch = AmountMatch.EQUAL, amount = BigDecimal("-12.5"))
        assertEquals(listOf(1L), find(base))
        assertTrue(find(base.copy(amount = BigDecimal("12.5"))).isEmpty())
        assertEquals(listOf(3L, 4L, 5L), find(base.copy(amountMatch = AmountMatch.MAXIMUM, amount = BigDecimal("-20"))))
        assertEquals(listOf(1L, 3L, 4L, 5L), find(base.copy(amountMatch = AmountMatch.RANGE,
            amount = BigDecimal("-20"), upperAmount = BigDecimal("-12.50"))))
        assertEquals(listOf(2L), find(base.copy(amountMatch = AmountMatch.MINIMUM, amount = BigDecimal.ZERO)))
        assertTrue(find(base, source = listOf(rows[1].copy(originalAmount = BigDecimal("-12.5")))).isEmpty())
        assertThrows(IllegalArgumentException::class.java) {
            base.copy(amountMatch = AmountMatch.RANGE, upperAmount = BigDecimal("-30"))
        }
    }

    @Test fun exactReferencesDoNotLoseLeadingZerosOrMatchOtherTextFields() {
        assertEquals(listOf(1L), find(AdvancedSearch(cheque = "0012", statement = "R-01")))
        assertTrue(find(AdvancedSearch(cheque = "12")).isEmpty())
        assertTrue(find(AdvancedSearch(statement = "R-0")).isEmpty())
        assertTrue(find(AdvancedSearch(cheque = "Café")).isEmpty())
        assertTrue(find(AdvancedSearch(payment = "Car")).isEmpty())
    }

    @Test fun splitCategoriesExcludeLegacyAndInternalTransferCategories() {
        val split = rows[0].copy(category = "Legacy", splits = listOf(
            OperationSplit("Child", "", BigDecimal("5")), OperationSplit("Food", "", BigDecimal("7.50"))))
        assertEquals(listOf(1L), find(AdvancedSearch(category = "Child"), source = listOf(split)))
        assertTrue(find(AdvancedSearch(category = "Legacy"), source = listOf(split)).isEmpty())
        assertTrue(find(AdvancedSearch(category = "Food"), source = listOf(rows[0].copy(peerId = 99))).isEmpty())
        assertEquals(listOf(split), AdvancedTransactionSearch.filter(listOf(split), "", ClearingFilter.ANY,
            AdvancedSearch(category = "Parent", descendants = true), setOf("Child")))
    }

    @Test fun confirmationAndClearingRemainIndependentInEveryState() {
        assertEquals(listOf(1L, 2L), find(AdvancedSearch(recurrence = RecurrenceMatch.ORDINARY)))
        assertEquals(listOf(3L, 4L, 5L), find(AdvancedSearch(recurrence = RecurrenceMatch.RECURRING)))
        assertEquals(listOf(3L), find(AdvancedSearch(recurrence = RecurrenceMatch.FORECAST)))
        assertEquals(listOf(4L), find(AdvancedSearch(recurrence = RecurrenceMatch.READY), clearing = ClearingFilter.CLEARED))
        assertEquals(listOf(5L), find(AdvancedSearch(recurrence = RecurrenceMatch.CONFIRMED)))
        assertTrue(find(AdvancedSearch(recurrence = RecurrenceMatch.CONFIRMED), clearing = ClearingFilter.CLEARED).isEmpty())
        assertTrue(rows[3].cleared && !rows[3].amountConfirmed)
    }

    @Test fun dateBoundsAreInclusiveAndExcludeUnreadableDates() {
        val period = AccountPeriod(scope = PeriodScope.RANGE, from = today, until = today)
        assertEquals(listOf(2L, 5L), period.filter(rows + rows[0].copy(id = 9, date = "22/12/26"), today).map { it.id })
        assertThrows(IllegalArgumentException::class.java) { period.copy(from = today.plusDays(1)) }
        assertEquals(PeriodScope.MONTH, period.move(1, today)!!.scope)
    }

    @Test fun invalidEditorCannotPartiallyApplyAndLocalePrecisionIsChecked() {
        val model = DemoViewModel().apply { initialize(rows) }
        val original = model.exportData()
        model.beginAdvancedSearch(Locale.FRANCE)
        model.advancedSearchDraft = model.advancedSearchDraft!!.copy(amountMode = AmountMatch.EQUAL, amount = "-12,50",
            criteria = AdvancedSearch(payment = "Card"), customDates = true, from = "2026-12-31", until = "2026-12-01")
        assertFalse(model.applyAdvancedSearch(Locale.FRANCE))
        assertEquals(AdvancedSearch(), model.advancedSearch)
        assertEquals(PeriodScope.MONTH, model.accountPeriod.scope)
        model.advancedSearchDraft = model.advancedSearchDraft!!.copy(until = "2026-12-31")
        assertTrue(model.applyAdvancedSearch(Locale.FRANCE))
        assertEquals(BigDecimal("-12.50"), model.advancedSearch.amount)
        assertEquals(AmountMatch.EQUAL, model.advancedSearch.amountMatch)
        assertEquals(original, model.exportData())
        model.beginAdvancedSearch(Locale.FRANCE)
        model.advancedSearchDraft = model.advancedSearchDraft!!.copy(amount = "12,501")
        assertFalse(model.applyAdvancedSearch(Locale.FRANCE))
        assertEquals(BigDecimal("-12.50"), model.advancedSearch.amount)
        assertNull(model.draft)
    }

    @Test fun delayedFieldEditsPreserveNewerSelectionsAndCannotReopenALockedDraft() {
        val model = DemoViewModel().apply { initialize(rows) }
        model.beginAdvancedSearch(Locale.US)
        // Created before selection, as an IME callback may be.
        val editStatement: (String) -> Unit = { value ->
            model.updateAdvancedSearchDraft { it.copy(criteria = it.criteria.copy(statement = value)) }
        }
        model.updateAdvancedSearchDraft { it.copy(criteria = it.criteria.copy(payment = "Card")) }
        editStatement("R-01")
        assertEquals("Card", model.advancedSearchDraft!!.criteria.payment)
        assertEquals("R-01", model.advancedSearchDraft!!.criteria.statement)
        model.clearSensitive()
        editStatement("Obsolete")
        assertNull(model.advancedSearchDraft)
    }

    @Test fun criteriaCodecIsBoundedAndRoundTripsWithoutAffectingLedger() {
        val criteria = AdvancedSearch(logic = SearchLogic.NONE, amountMatch = AmountMatch.RANGE,
            amount = BigDecimal("-12.5"), upperAmount = BigDecimal("50"), category = "Food", descendants = true,
            payment = "Card", cheque = "0012", statement = "R-01", recurrence = RecurrenceMatch.READY)
        assertEquals(criteria, AdvancedSearch.decode(JSONObject(criteria.encode().toString())))
        assertEquals(AdvancedSearch(), AdvancedSearch.decode(null))
        assertThrows(IllegalArgumentException::class.java) { AdvancedSearch(cheque = "1".repeat(41)) }
        assertThrows(IllegalArgumentException::class.java) { AdvancedSearch.decode(criteria.encode().put("amount", "NaN")) }
    }
}
