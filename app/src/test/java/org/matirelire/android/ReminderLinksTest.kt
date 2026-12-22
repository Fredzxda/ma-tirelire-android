package org.matirelire.android

import java.math.BigDecimal
import java.time.LocalDate
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class ReminderLinksTest {
    @Test fun coldStartNewIntentRotationAndDismissalKeepTheRightNotification() {
        assertEquals("first", restoreReminderTarget("first", null, null, false))
        assertEquals("new", restoreReminderTarget("new", "old", null, true))
        assertEquals("new", restoreReminderTarget("new", "new", "new", true))
        assertNull(restoreReminderTarget("new", "new", null, true))
        assertEquals("pending", restoreReminderTarget(null, null, "pending", true))
    }
    private val today = LocalDate.now()
    private fun model() = DemoViewModel().apply {
        initialize(listOf(
            DemoTransaction(1, 0, "Selected", BigDecimal("-1.00"), "Food", "Card", today.toString()),
            DemoTransaction(2, 1, "Unrelated", BigDecimal("-2.00"), "Food", "Card", today.plusDays(20).toString())))
        ensureAccountNames(listOf("Current", "Savings"))
        setAlertSettings(AlertSettings(enabled = true))
    }

    @Test fun deliveredMembershipIsFrozenWhileFuturePlansCanChange() {
        val m = model(); val book = JSONObject()
        val tomorrow = today.plusDays(1)
        updateReminderBatches(book, m.exportData(), listOf(today, tomorrow), today) { false }
        val old = book.getJSONArray(today.toString()).toString()
        m.transactions.add(m.transactions[0].copy(id = 3, description = "Later", date = tomorrow.toString()))
        val reopened = JSONObject(book.toString())
        updateReminderBatches(reopened, m.exportData(), listOf(today, tomorrow), today) { it == today }
        assertEquals(old, reopened.getJSONArray(today.toString()).toString())
        assertEquals(listOf(3L), decodeReminderLinks(reopened.getJSONArray(tomorrow.toString())).map { it.id })
        val expected = AlertPlanner.notificationDays(m.exportData(), today)
        val summaries = AlertPlanner.summaries(m.exportData(), today, 30)
        assertEquals(expected, summaries.filterValues { it.total > 0 }.keys.toList())
        m.deleteEntry(1)
        val captured = decodeReminderLinks(reopened.getJSONArray(today.toString())).single()
        assertNull(captured.row(m.exportData()))
    }

    @Test fun deletedLinksStayUnavailableEvenWhenAnIdIsReused() {
        val m = model(); val book = JSONObject().put("delivery", encodeReminderLinks(listOf(ReminderLink(id = 2))))
        m.deleteEntry(2)
        assertTrue(invalidateReminderBatches(book, m.exportData()))
        m.transactions.add(m.transactions.single().copy(id = 2, description = "Unrelated replacement"))
        val link = decodeReminderLinks(JSONObject(book.toString()).getJSONArray("delivery")).single()
        assertTrue(link.unavailable); assertNull(link.row(m.exportData()))
        assertFalse(m.openReminder(link, Locale.US))
    }

    @Test fun capturedBatchSurvivesReopeningAndNeverIncludesNewReminders() {
        val m = model()
        val links = decodeReminderLinks(JSONArray(encodeReminderLinks(ReminderLink.capture(m.exportData(), today)).toString()))
        assertEquals(listOf(1L), links.map { it.id })
        m.transactions.add(m.transactions[0].copy(id = 3, description = "Added after notification"))
        val reopened = DemoViewModel().apply { restoreData(SnapshotCodec.decode(SnapshotCodec.encode(m.exportData()))) }
        reopened.destination.intValue = 2
        assertTrue(reopened.openReminder(links.single(), Locale.US))
        assertEquals(1L, reopened.draft?.editingId)
        assertEquals(1, reopened.destination.intValue)
        assertEquals(0, reopened.account.intValue)
        assertEquals(listOf(1L), links.map { it.id })
    }

    @Test fun editingPointingDeletionAndBusyDraftHaveExplicitOutcomes() {
        val m = model(); val link = ReminderLink(id = 1)
        m.beginEntry(today); val draft = m.draft
        assertFalse(m.openReminder(link, Locale.US)); assertEquals(draft, m.draft)
        m.cancelEntry()
        assertTrue(m.openReminder(link, Locale.US))
        m.updateDraft(m.draft!!.copy(description = "Edited"))
        assertTrue(m.saveEntry(Locale.US, today.toString()))
        assertEquals("Edited", link.row(m.exportData())?.description)
        m.toggleCleared(1)
        assertTrue(link.treated(link.row(m.exportData())!!)); assertFalse(m.openReminder(link, Locale.US))
        m.deleteEntry(1)
        assertNull(link.row(m.exportData())); assertFalse(m.openReminder(link, Locale.US))
        assertEquals(2L, m.transactions.single().id)
    }

    @Test fun mixedClearingBatchContainsOnlyTransactionsStillToClear() {
        val m=model()
        m.transactions[1]=m.transactions[1].copy(date=today.toString(),cleared=true)
        val data=m.exportData()
        assertEquals(listOf(1L),AlertPlanner.summary(data,today).operations.map {it.id})
        val captured=ReminderLink.capture(data,today)
        assertEquals(listOf(1L),captured.map {it.id})
        // Even a stale summary must not capture an already cleared ordinary transaction.
        assertEquals(captured,ReminderLink.capture(data,AlertSummary(data.transactions,emptyList(),emptyList())))
        val delivered=listOf(ReminderLink(id=1),ReminderLink(id=2))
        assertEquals(listOf(1L),visibleReminderLinks(delivered,data).map {it.id})
        assertTrue(m.openReminder(visibleReminderLinks(delivered,data).single(),Locale.US))
        assertEquals(1L,m.draft?.editingId)
        assertTrue(m.transactions.single {it.id==2L}.cleared)
    }

    @Test fun entirelyClearedBatchDoesNotTriggerOrOfferClearingReminders() {
        val m=model()
        m.transactions.indices.forEach {i -> m.transactions[i]=m.transactions[i].copy(date=today.toString(),cleared=true)}
        val data=m.exportData()
        assertTrue(AlertPlanner.notificationDays(data,today).isEmpty())
        assertTrue(ReminderLink.capture(data,today).isEmpty())
        val delivered=listOf(ReminderLink(id=1),ReminderLink(id=2))
        assertTrue(visibleReminderLinks(delivered,data).isEmpty())
        assertFalse(m.openReminder(delivered.first(),Locale.US))
        assertFalse(m.clearReminder(delivered.first()))
        assertTrue(m.transactions.all {it.cleared})
    }

    @Test fun clearingAfterDeliveryIsRecheckedAndNeverUnclearedByAStaleAction() {
        val m=model()
        m.transactions[1]=m.transactions[1].copy(date=today.toString())
        val delivered=decodeReminderLinks(JSONArray(encodeReminderLinks(ReminderLink.capture(m.exportData(),today)).toString()))
        assertEquals(listOf(1L,2L),delivered.map {it.id})
        m.toggleCleared(1)
        val remaining=visibleReminderLinks(delivered,m.exportData())
        assertEquals(listOf(2L),remaining.map {it.id})
        assertEquals(listOf(1L,2L),delivered.map {it.id}) // Frozen notification membership.
        assertFalse(m.openReminder(delivered.first(),Locale.US))
        assertFalse(m.clearReminder(delivered.first()))
        assertTrue(m.openReminder(remaining.single(),Locale.US))
        assertEquals(2L,m.draft?.editingId);m.cancelEntry()
        assertTrue(m.clearReminder(remaining.single()))
        assertFalse(m.clearReminder(remaining.single()))
        assertTrue(visibleReminderLinks(delivered,m.exportData()).isEmpty())
        assertTrue(m.transactions.all {it.cleared})
        // Manual undo outside the reminder keeps its established behaviour.
        m.editEntry(1,Locale.US);m.toggleCleared(1)
        assertFalse(m.transactions.single {it.id==1L}.cleared)
        assertEquals(1L,m.draft?.editingId)
    }

    @Test fun recurringClearedAfterSchedulingIsHiddenWithoutChangingConfirmationOrOtherAlerts() {
        val m = recurring(false)
        val index = m.transactions.indexOfFirst { it.seriesId != null }
        m.transactions[index] = m.transactions[index].copy(date = today.minusWeeks(4).toString(), amountConfirmed = false)
        val row = m.transactions[index]
        val confirmation = ReminderLink(row.id, row.seriesId, row.occurrence)
        val projected = ReminderLink(series = row.seriesId, occurrence = row.occurrence)
        val threshold = ReminderLink(account = 0, accountName = "Current")
        val future = ReminderLink(series = row.seriesId, occurrence = 1)
        val book = JSONObject()
        updateReminderBatches(book, m.exportData(), listOf(today), today) { false }
        val scheduled = decodeReminderLinks(JSONArray(book.getJSONArray(today.toString()).toString()))
        assertTrue(confirmation in scheduled)
        val staleSummary = AlertPlanner.summary(m.exportData(), today)
        m.toggleCleared(row.id)
        val data = m.exportData()
        val history = data.transactions
        val links = listOf(confirmation, projected, threshold, future)
        assertEquals(listOf(threshold, future), visibleReminderLinks(links, data))
        assertFalse(confirmation in visibleReminderLinks(scheduled, data))
        assertFalse(confirmation in ReminderLink.capture(data, staleSummary))
        assertTrue(confirmation.treated(confirmation.row(data)!!))
        assertFalse(m.openReminder(confirmation, Locale.US))
        assertFalse(m.openReminder(projected, Locale.US))
        assertFalse(m.clearReminder(confirmation))
        assertNull(m.draft)
        assertEquals(history, m.exportData().transactions)
        assertTrue(m.transactions[index].cleared)
        assertFalse(m.transactions[index].amountConfirmed)
        assertEquals(scheduled, decodeReminderLinks(book.getJSONArray(today.toString())))

        updateReminderBatches(book, data, listOf(today), today) { false }
        assertFalse(confirmation in decodeReminderLinks(book.getJSONArray(today.toString())))
        assertTrue(m.openReminder(future, Locale.US))
    }

    private fun recurring(transfer: Boolean) = model().apply {
        ensureTransferPayment("Transfer")
        beginEntryWithReferences(today)
        updateDraft(draft!!.copy(amount = "10", description = "Series", repeatFrequency = RepeatFrequency.WEEK,
            repeatCount = "6", payment = if (transfer) "Transfer" else "Card", transferTarget = if (transfer) 1 else null))
        assertTrue(saveEntry(Locale.US, today.toString()))
    }

    @Test fun projectedTransferOpensExactPairAndPreservesSkippedOccurrencesAndHistory() {
        val m = recurring(true)
        val history = m.transactions.toList()
        val rule = m.rules.single()
        val link = ReminderLink(series = rule.id, occurrence = 3)
        assertTrue(m.openReminder(link, Locale.US))
        assertEquals(3, m.transactions.first { it.id == m.draft!!.editingId }.occurrence)
        assertEquals(history, m.transactions.filter { it.occurrence != 3 })
        assertEquals(setOf(1, 2), m.deferredForecasts.map { it.occurrence }.toSet())
        assertEquals(2, m.transactions.count { it.occurrence == 3 })
        assertTrue(m.transactions.filter { it.occurrence == 3 }.all { !it.amountConfirmed && !it.cleared })
        assertTrue(m.saveEntry(Locale.US, today.toString())) // Prepare, never confirm in the first action.
        assertTrue(m.transactions.filter { it.occurrence == 3 }.all { it.readyToConfirm && !it.amountConfirmed && !it.cleared })
        val restored = SnapshotCodec.decode(SnapshotCodec.encode(m.exportData()))
        m.restoreData(restored)
        assertTrue(m.openReminder(link, Locale.US))
        assertTrue(m.saveEntry(Locale.US, today.toString()))
        assertTrue(m.transactions.filter { it.occurrence == 3 }.all { it.amountConfirmed && !it.cleared })
        m.generateDue(today.plusWeeks(3))
        assertEquals(2, m.transactions.count { it.occurrence == 3 })
        assertEquals(2, m.transactions.count { it.occurrence == 1 })
        assertEquals(2, m.transactions.count { it.occurrence == 2 })
        SnapshotCodec.decode(SnapshotCodec.encode(m.exportData()))
    }

    @Test fun deletedOccurrenceIsNotRecreatedAndDeferredPairIsOpenedWithoutDuplicates() {
        val m = recurring(true); val rule = m.rules.single()
        m.setAnticipation(Anticipation.DAYS_30)
        m.setAnticipation(Anticipation.DUE)
        val link = ReminderLink(series = rule.id, occurrence = 1)
        assertTrue(m.openReminder(link, Locale.US))
        assertEquals(2, m.transactions.count { it.occurrence == 1 })
        assertFalse(m.deferredForecasts.any { it.occurrence == 1 })
        val row = link.row(m.exportData())!!
        m.cancelEntry(); m.deleteEntry(row.id)
        assertFalse(m.openReminder(link, Locale.US))
        assertFalse(m.transactions.any { it.occurrence == 1 })
        SnapshotCodec.decode(SnapshotCodec.encode(m.exportData()))
    }
}
