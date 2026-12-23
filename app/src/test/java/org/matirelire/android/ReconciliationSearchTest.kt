package org.matirelire.android

import java.math.BigDecimal
import java.util.Locale
import org.junit.Assert.*
import org.junit.Test

class ReconciliationSearchTest {
    private fun row(id: Long, amount: String, date: String = "2026-12-23") =
        DemoTransaction(id, 0, "Fixture $id", BigDecimal(amount).setScale(2), "Food", "Card", date)
    private fun model(rows: List<DemoTransaction>) = DemoViewModel().apply {
        initialize(rows); ensureAccountNames(listOf("Current", "Savings"))
        restoreData(exportData().copy(openings = listOf(BigDecimal("0.00"), BigDecimal("0.00"))))
        beginReconciliation(0)
    }

    @Test fun exactSignedCombinationsKeepTheExistingSelectionAndRespectCountAndDates() {
        val rows = listOf(row(1, "-10.00").copy(cleared = true), row(2, "-20.10"),
            row(3, "5.05"), row(4, "-15.05", "2026-12-24"), row(5, "-15.05", "unreadable"))
        val found = ReconciliationSearch.find(rows, setOf(1), BigDecimal("-15.05"),
            ReconciliationCriteria("2026-12-23", "2026-12-23", "2", "2"))
        assertEquals(listOf(setOf(2L, 3L)), found.choices); assertFalse(found.limited)
        val m = model(rows); m.reconciliationTarget("-25.05")
        val before = m.transactions.toList(); var writes = 0; m.onChange = { writes++ }
        m.updateReconciliation { it.copy(selected = it.selected + found.choices.single()) }
        assertEquals(0, m.reconciliationDifference(Locale.US)!!.signum())
        assertEquals(before, m.transactions.toList()); assertEquals(0, writes)
        m.cancelReconciliation(); assertEquals(before, m.transactions.toList())
    }

    @Test fun moreThanPalm48CandidatesCanBeSearchedAnd128LimitIsExplicit() {
        val rows = (1L..100).map { row(it, it.toString()) }
        val found = ReconciliationSearch.find(rows, emptySet(), BigDecimal("100"),
            ReconciliationCriteria(minimum = "1", maximum = "1"))
        assertEquals(listOf(setOf(100L)), found.choices); assertFalse(found.limited)
        val refused = ReconciliationSearch.find((1L..129).map { row(it, "1") }, emptySet(),
            BigDecimal.ONE, ReconciliationCriteria())
        assertTrue(refused.tooMany && refused.limited); assertTrue(refused.choices.isEmpty())
    }

    @Test fun alternativeAndBudgetLimitsNeverClaimExhaustiveFailure() {
        val many = ReconciliationSearch.find((1L..20).map { row(it, "1") }, emptySet(),
            BigDecimal("2"), ReconciliationCriteria(minimum = "2", maximum = "2"))
        assertEquals(8, many.choices.size); assertTrue(many.limited)
        val exhausted = ReconciliationSearch.find((1L..40).map { row(it, "2") }, emptySet(),
            BigDecimal("39"), ReconciliationCriteria())
        assertTrue(exhausted.limited); assertTrue(exhausted.choices.isEmpty())
        assertFalse(ReconciliationCriteria(from = "2026-12-24", through = "2026-12-23").valid())
        assertFalse(ReconciliationCriteria(minimum = "0").valid())
        assertFalse(ReconciliationCriteria(maximum = "129").valid())
        assertThrows(IllegalStateException::class.java) {
            ReconciliationSearch.find((1L..20).map { row(it, "1") }, emptySet(), BigDecimal.TEN,
                ReconciliationCriteria()) { error("cancelled") }
        }
    }

    @Test fun statementOnlyAppliesToNewlyClearedRowsAndRoundTrips() {
        val old = row(1, "-10").copy(cleared = true, bank = BankDetails(statementNumber = "OLD"))
        val other = row(3, "30").copy(account = 1)
        val m = model(listOf(old, row(2, "-20"), other))
        m.reconciliationTarget("-30")
        m.reconciliationToggle(2)
        m.updateReconciliation { it.copy(statement = "DEC-26") }
        var writes = 0; m.onChange = { writes++ }
        assertTrue(m.confirmReconciliation(Locale.US)); assertEquals(1, writes)
        assertEquals("OLD", m.transactions.first().bank.statementNumber)
        assertEquals("DEC-26", m.transactions[1].bank.statementNumber)
        assertEquals(other, m.transactions[2])
        assertEquals(m.exportData(), SnapshotCodec.decode(SnapshotCodec.encode(m.exportData())))
    }

    @Test fun conflictingReferenceStaleRowsAndArchivedAccountAreRejectedAtomically() {
        val m = model(listOf(row(1, "-10").copy(bank = BankDetails(statementNumber = "OTHER"))))
        m.reconciliationTarget("-10"); m.reconciliationToggle(1)
        m.updateReconciliation { it.copy(statement = "NEW") }
        val before = m.transactions.toList()
        assertFalse(m.confirmReconciliation(Locale.US)); assertEquals(before, m.transactions.toList())
        m.updateReconciliation { it.copy(statement = "") }
        m.transactions[0] = m.transactions[0].copy(description = "Changed")
        assertFalse(m.confirmReconciliation(Locale.US)); assertFalse(m.transactions.single().cleared)
        m.beginReconciliation(0); m.reconciliationTarget("-10"); m.reconciliationToggle(1)
        m.archiveAccount(0)
        assertFalse(m.confirmReconciliation(Locale.US)); assertFalse(m.transactions.single().cleared)
    }
}
