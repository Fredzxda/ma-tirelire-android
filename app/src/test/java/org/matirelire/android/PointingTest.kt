package org.matirelire.android

import java.math.BigDecimal
import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.*
import org.junit.Test

class PointingTest {
    private val today = LocalDate.of(2026, 12, 23)
    private fun model(transfer: Boolean = false) = DemoViewModel().apply {
        initialize(listOf(DemoTransaction(1, 0, "Fixture", BigDecimal("-1.00"), "Food", "Card", today.toString())))
        ensureAccountNames(listOf("Current", "Savings")); ensureTransferPayment("Transfer")
        beginEntry(today)
        updateDraft(draft!!.copy(amount = "10", description = "Series", category = "Food", payment = if (transfer) "Transfer" else "Card",
            transferTarget = if (transfer) 1 else null, repeatFrequency = RepeatFrequency.WEEK, repeatCount = "4"))
        assertTrue(saveEntry(Locale.US, today.toString()))
        generateDue(today.plusWeeks(3))
    }

    @Test fun pointingConfirmsTheSelectedOccurrenceAndUnclearingNeverUnconfirms() {
        val m = model()
        val row = m.transactions.first { it.occurrence == 1 }
        val others = m.transactions.filter { it.id != row.id }
        val rule = m.rules.single(); val total = m.balance(0)
        m.toggleCleared(row.id)
        val pointed = m.transactions.first { it.id == row.id }
        assertTrue(pointed.cleared && pointed.amountConfirmed && !pointed.readyToConfirm)
        assertEquals(others, m.transactions.filter { it.id != row.id })
        assertEquals(rule.copy(confirmedThrough = 1), m.rules.single())
        assertEquals(total, m.balance(0))
        m.toggleCleared(row.id)
        assertFalse(m.transactions.first { it.id == row.id }.cleared)
        assertTrue(m.transactions.first { it.id == row.id }.amountConfirmed)
    }

    @Test fun transferConfirmationIsAtomicButBankFlagsRemainAccountSpecific() {
        val m = model(true); val row = m.transactions.first { it.occurrence == 1 && it.account == 0 }
        m.toggleCleared(row.id)
        val pair = m.transactions.filter { it.occurrence == 1 }
        assertTrue(pair.all { it.amountConfirmed && !it.readyToConfirm })
        assertEquals(1, pair.count { it.cleared })
        assertEquals(m.exportData(), SnapshotCodec.decode(SnapshotCodec.encode(m.exportData())))
    }

    @Test fun legacyPointedPendingOccurrencesAreNormalizedWithoutChangingAmountsOrFutureTemplate() {
        val m = model(true)
        val raw = m.exportData().copy(transactions = m.transactions.map {
            if (it.occurrence == 2) it.copy(cleared = it.account == 1, readyToConfirm = true) else it
        })
        val restored = SnapshotCodec.decode(SnapshotCodec.encode(raw))
        assertTrue(restored.transactions.filter { it.occurrence == 2 }.all { it.amountConfirmed })
        assertTrue(restored.transactions.filter { it.occurrence == 3 }.all { !it.amountConfirmed })
        assertEquals(raw.transactions.map { it.amount }, restored.transactions.map { it.amount })
        assertEquals(raw.rules.single().copy(confirmedThrough = 2), restored.rules.single())
    }

    @Test fun bulkPointingConfirmsOnlyVisibleMarkedOccurrences() {
        val m = model(); val row = m.transactions.first { it.occurrence == 2 }
        m.markOperations(setOf(row.id))
        assertTrue(m.applyBatch(m.previewBatch(BatchAction.CLEAR, setOf(row.id))!!))
        assertTrue(m.transactions.single { it.id == row.id }.amountConfirmed)
        assertTrue(m.transactions.filter { it.occurrence == 1 || it.occurrence == 3 }.all { !it.amountConfirmed })
    }
}
