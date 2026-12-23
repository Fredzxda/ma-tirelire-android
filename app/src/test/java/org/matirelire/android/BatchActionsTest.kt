package org.matirelire.android

import java.math.BigDecimal
import java.time.LocalDate
import java.util.Locale
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class BatchActionsTest {
    private val today = LocalDate.of(2026, 12, 23)
    private fun model() = DemoViewModel().apply {
        initialize(listOf(
            DemoTransaction(1, 0, "One", BigDecimal("-10.00"), "Food", "Card", today.toString()),
            DemoTransaction(2, 0, "Two", BigDecimal("-20.00"), "Food", "Card", today.toString()),
            DemoTransaction(3, 1, "Other", BigDecimal("5.00"), "Food", "Card", today.toString())))
        ensureAccountNames(listOf("Current", "Savings"))
    }

    @Test fun markingIsPersistentIndependentAndInversionIsScoped() {
        val m = model(); val before = m.transactions.toList(); val total = m.balance(0)
        var writes = 0; m.onChange = { writes++ }
        m.markOperations(setOf(1))
        assertEquals(1, writes); assertTrue(m.transactions.first().marked)
        assertFalse(m.transactions.first().cleared); assertEquals(total, m.balance(0))
        m.markOperations(setOf(1, 2), invert = true)
        assertEquals(listOf(2L), m.transactions.filter { it.marked }.map { it.id })
        val bytes = SnapshotCodec.encode(m.exportData())
        assertEquals(24, JSONObject(String(bytes)).getInt("schema"))
        assertEquals(m.exportData(), SnapshotCodec.decode(bytes))
        m.clearSensitive(); assertTrue(m.transactions.isEmpty())
        m.restoreData(SnapshotCodec.decode(bytes))
        assertTrue(m.transactions.single { it.id == 2L }.marked)
        assertEquals(before.map { it.amount }, m.transactions.map { it.amount })
    }

    @Test fun batchDeleteRequiresAnUnchangedPreviewAndPreservesHiddenMarks() {
        val m = model(); m.markOperations(setOf(1, 2, 3))
        val preview = m.previewBatch(BatchAction.DELETE, setOf(1, 2))!!
        m.transactions[0] = m.transactions[0].copy(description = "Changed")
        assertFalse(m.applyBatch(preview)); assertEquals(3, m.transactions.size)
        val current = m.previewBatch(BatchAction.DELETE, setOf(1, 2))!!
        var writes = 0; m.onChange = { writes++ }
        assertTrue(m.applyBatch(current)); assertEquals(1, writes)
        assertEquals(listOf(3L), m.transactions.map { it.id }); assertTrue(m.transactions.single().marked)
        assertFalse(m.applyBatch(current))
    }

    @Test fun transferMarkingAndActionsIncludeTheCounterpartOnce() {
        val m = model()
        m.ensureTransferPayment("Transfer")
        m.beginEntry(today); m.updateDraft(m.draft!!.copy(amount = "15", description = "Pair",
            payment = "Transfer", transferTarget = 1))
        assertTrue(m.saveEntry(Locale.US, today.toString()))
        val pair = m.transactions.filter { it.peerId != null }
        m.markOperations(pair.mapTo(hashSetOf()) { it.id }, invert = true)
        assertTrue(m.transactions.filter { it.peerId != null }.all { it.marked })
        val plan = m.previewBatch(BatchAction.CLEAR, setOf(pair.first().id))!!
        assertEquals(2, plan.rows.size)
        assertTrue(m.applyBatch(plan)); assertTrue(m.transactions.filter { it.peerId != null }.all { it.cleared })
        assertTrue(m.applyBatch(m.previewBatch(BatchAction.DELETE, setOf(pair.first().id))!!))
        assertFalse(m.transactions.any { it.peerId != null })
    }

    @Test fun archivedOrBusyStateCannotExecuteAPreview() {
        val m = model(); m.markOperations(setOf(1))
        val plan = m.previewBatch(BatchAction.DELETE, setOf(1))!!
        m.beginEntry(today); assertFalse(m.applyBatch(plan)); m.cancelEntry()
        m.archiveAccount(0); assertFalse(m.applyBatch(plan))
        assertNull(m.previewBatch(BatchAction.DELETE, setOf(1)))
        assertEquals(3, m.transactions.size)
    }

    @Test fun oldSnapshotsHaveNoMarksAndInvalidMarkTypesAreRejected() {
        val m = model()
        val old = SnapshotCodec.encode(m.exportData())
        assertTrue(SnapshotCodec.decode(old).transactions.none { it.marked })
        val json = JSONObject(String(old)).put("schema", 24)
        json.getJSONArray("transactions").getJSONObject(0).put("marked", "yes")
        assertThrows(IllegalArgumentException::class.java) { SnapshotCodec.decode(json.toString().toByteArray()) }
    }
}
