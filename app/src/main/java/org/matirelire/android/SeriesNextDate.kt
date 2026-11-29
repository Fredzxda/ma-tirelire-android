package org.matirelire.android

import java.time.LocalDate

private fun DemoViewModel.movableSeriesForecasts(id: String, today: LocalDate): List<List<DemoTransaction>> {
    val editing = draft?.editingId
    return (transactions + deferredForecasts).filter { it.seriesId == id }.groupBy { it.occurrence }.values.filter { group ->
        group.all { row -> !row.amountConfirmed && !row.readyToConfirm && !row.cleared && !isArchived(row.account) &&
            (editing == null || (row.id != editing && row.peerId != editing)) && OperationDates.parse(row.date)?.let { it > today } == true }
    }.sortedWith(compareBy<List<DemoTransaction>> { requireNotNull(OperationDates.parse(it.first().date)) }.thenBy { it.first().occurrence })
}

internal fun DemoViewModel.nextSeriesEditableDate(id: String, today: LocalDate = LocalDate.now()): LocalDate? =
    movableSeriesForecasts(id, today).firstOrNull()?.first()?.date?.let(OperationDates::parse)
        ?: rules.firstOrNull { it.id == id }?.copy(active = true)?.nextDate()

internal fun DemoViewModel.nextSeriesMinimumDate(id: String, today: LocalDate = LocalDate.now()): LocalDate? {
    val rule = rules.firstOrNull { it.id == id } ?: return null
    if (isArchived(rule.account) || rule.target?.let(::isArchived) == true) return null
    val movable = movableSeriesForecasts(id, today).flatten().map { it.id }.toSet()
    if (movable.isEmpty() && rule.count != null && rule.next >= rule.count) return null
    val lastProtected = (transactions + deferredForecasts).filter { it.seriesId == id && it.id !in movable }
        .mapNotNull { OperationDates.parse(it.date) }.maxOrNull()
    val minimum = if (lastProtected != null) runCatching { maxOf(today, lastProtected.plusDays(1)) }.getOrNull() ?: return null else today
    return minimum.takeIf { it.year in 1..9999 && (rule.until == null || it <= requireNotNull(OperationDates.parse(rule.until))) }
}

/** Replan exact forecast records and the future template together; never rewind consumed indices. */
internal fun DemoViewModel.setSeriesNextDate(id: String, date: LocalDate, today: LocalDate = LocalDate.now()): Boolean {
    val minimum = nextSeriesMinimumDate(id, today) ?: return false
    if (date < minimum || date.year !in 1..9999) return false
    val index = rules.indexOfFirst { it.id == id }
    val rule = rules[index]
    if (nextSeriesEditableDate(id, today) == date) return true // Do not change month-end anchors for an unchanged date.
    if (rule.until != null && date > requireNotNull(OperationDates.parse(rule.until))) return false
    val groups = movableSeriesForecasts(id, today)
    val probe = rule.copy(anchor = date.toString(), scheduleBase = 0, scheduleOffset = 0)
    val moved = mutableListOf<DemoTransaction>()
    groups.forEachIndexed { offset, group ->
        val due = probe.dateAt(offset) ?: return false
        if (rule.until != null && due > requireNotNull(OperationDates.parse(rule.until))) return false
        group.forEach { moved.add(it.copy(date = due.toString())) }
    }
    val ids = moved.map { it.id }.toSet()
    val last = ((transactions + deferredForecasts).filter { it.seriesId == id && it.id !in ids } + moved)
        .mapNotNull { OperationDates.parse(it.date) }.maxOrNull()
    val revised = rule.copy(anchor = date.toString(), scheduleBase = rule.next, scheduleOffset = groups.size, generatedThrough = last?.toString())
    val nextRules = rules.toMutableList().also { it[index] = revised }
    val horizon = anticipation.horizon(today)
    val nextRows = transactions.filterNot { it.id in ids } + moved.filter { requireNotNull(OperationDates.parse(it.date)) <= horizon }
    val nextDeferred = deferredForecasts.filterNot { it.id in ids } + moved.filter { requireNotNull(OperationDates.parse(it.date)) > horizon }
    val checked = try { SnapshotCodec.encode(exportData().copy(rules = nextRules, transactions = nextRows, deferredForecasts = nextDeferred)) }
        catch (_: IllegalArgumentException) { return false }
    checked.fill(0)
    rules[index] = revised
    transactions.clear(); transactions.addAll(nextRows)
    deferredForecasts.clear(); deferredForecasts.addAll(nextDeferred)
    notifySeriesScheduleChanged()
    return true
}
