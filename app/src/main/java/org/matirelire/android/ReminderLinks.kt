package org.matirelire.android

import java.time.LocalDate
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

/** A fresh notification overrides restored navigation; rotation must not reopen a dismissed one. */
internal fun restoreReminderTarget(incoming: String?, previousIntent: String?, pending: String?, restored: Boolean): String? =
    if (restored && incoming == previousIntent) pending else incoming

/** Stored only inside the open encrypted vault. Android receives a date/token, never these links. */
internal data class ReminderLink(val id: Long? = null, val series: String? = null, val occurrence: Int? = null,
    val account: Int? = null, val accountName: String? = null, val unavailable: Boolean = false) {
    fun row(data: LedgerData): DemoTransaction? =
        if (unavailable) null else (data.transactions + data.deferredForecasts).firstOrNull {
            if (series != null) it.seriesId == series && it.occurrence == occurrence && (id == null || it.id == id)
            else id != null && it.id == id && it.seriesId == null
        }

    val isClearingReminder get() = id != null && series == null && account == null
    fun treated(row: DemoTransaction) = if (row.seriesId == null) row.cleared else row.amountConfirmed

    fun encode() = JSONObject().put("id", id).put("series", series).put("occurrence", occurrence)
        .put("account", account).put("name", accountName).put("unavailable", unavailable)

    companion object {
        fun capture(data: LedgerData, day: LocalDate): List<ReminderLink> {
            return capture(data, AlertPlanner.summary(data, day))
        }
        fun capture(data: LedgerData, summary: AlertSummary): List<ReminderLink> {
            return summary.operations.filter { it.seriesId != null || !it.cleared }.map { ReminderLink(it.id, it.seriesId, it.occurrence) } +
                summary.upcoming.map { ReminderLink(series = it.seriesId, occurrence = it.index) } +
                summary.lowAccounts.map { ReminderLink(account = it, accountName = data.accountNames[it]) }
        }
        fun decode(json: JSONObject) = ReminderLink(
            if (json.has("id")) json.getLong("id") else null,
            json.optString("series").takeIf { it.isNotEmpty() },
            if (json.has("occurrence")) json.getInt("occurrence") else null,
            if (json.has("account")) json.getInt("account") else null,
            json.optString("name").takeIf { it.isNotEmpty() }, json.optBoolean("unavailable"))
    }
}

/** Refresh clearing state at notification touch; do not filter confirmation or balance alerts. */
internal fun visibleReminderLinks(links: List<ReminderLink>, data: LedgerData): List<ReminderLink> {
    if (links.none { it.isClearingReminder }) return links
    val clearedIds = (data.transactions.asSequence() + data.deferredForecasts.asSequence())
        .filter { it.seriesId == null && it.cleared }.mapTo(hashSetOf()) { it.id }
    return links.filterNot { it.isClearingReminder && !it.unavailable && it.id in clearedIds }
}

/** A reminder may clear once, but a stale click must never undo a newer clearing. */
internal fun DemoViewModel.clearReminder(link: ReminderLink): Boolean {
    val row = link.row(exportData()) ?: return false
    if (row.cleared || isArchived(row.account)) return false
    toggleCleared(row.id)
    return true
}

internal fun encodeReminderLinks(links: List<ReminderLink>) = JSONArray().apply { links.forEach { put(it.encode()) } }
internal fun decodeReminderLinks(array: JSONArray) = (0 until array.length()).map { ReminderLink.decode(array.getJSONObject(it)) }

/** Invalidate at deletion time: transaction IDs may later be reused by an unrelated new entry. */
internal fun invalidateReminderBatches(batches: JSONObject, data: LedgerData): Boolean {
    var changed = false
    val ids = (data.transactions + data.deferredForecasts).mapTo(hashSetOf()) { it.id }
    val occurrences = (data.transactions + data.deferredForecasts).mapTo(hashSetOf()) { it.seriesId to it.occurrence }
    val rules = data.rules.associateBy { it.id }
    batches.keys().asSequence().toList().forEach { key ->
        val links = decodeReminderLinks(batches.getJSONArray(key)).map { link ->
            val removed = if (link.id != null) link.id !in ids else if (link.series != null) {
                val rule = rules[link.series]
                (link.series to link.occurrence) !in occurrences && (rule == null || link.occurrence!! < rule.next)
            } else if (link.account != null) data.accountNames.getOrNull(link.account) != link.accountName else false
            if (removed && !link.unavailable) { changed = true; link.copy(unavailable = true) } else link
        }
        batches.put(key, encodeReminderLinks(links))
    }
    return changed
}

internal fun updateReminderBatches(batches: JSONObject, data: LedgerData, days: List<LocalDate>, today: LocalDate,
    delivered: (LocalDate) -> Boolean) {
    batches.keys().asSequence().toList().forEach { key ->
        val day = OperationDates.parse(key)
        if (day != null && day < today.minusDays(60)) batches.remove(key)
    }
    val pending = days.filter { it >= today && !delivered(it) }
    if (pending.isEmpty()) return
    val first = pending.min()
    val count = java.time.temporal.ChronoUnit.DAYS.between(first, pending.max()).toInt() + 1
    val summaries = AlertPlanner.summaries(data, first, count)
    pending.forEach { day ->
        batches.put(day.toString(), encodeReminderLinks(ReminderLink.capture(data,
            summaries[day] ?: AlertSummary(emptyList(), emptyList(), emptyList()))))
    }
}

/** Open a forecast without confirming it; keep any skipped occurrences deferred, never discard them. */
internal fun DemoViewModel.openReminder(link: ReminderLink, locale: Locale): Boolean {
    if (link.unavailable || draft != null || accountDraft != null || reconciliation != null) return false
    val data = exportData()
    var row = link.row(data)
    if (row == null && link.id == null && link.series != null) {
        val rule = rules.firstOrNull { it.id == link.series && it.active } ?: return false
        val index = link.occurrence ?: return false
        if (index < rule.next || rule.account in archivedAccounts || rule.target in archivedAccounts) return false
        val date = rule.copy(next = index).nextDate() ?: return false
        if (index - rule.next >= 1000) return false
        val generated = Recurrences.generate(data.copy(rules = listOf(rule), anticipation = Anticipation.DUE), date, budget = 1000)
        val existing = (data.transactions + data.deferredForecasts).mapTo(hashSetOf()) { it.id }
        val added = generated.data.transactions.filter { it.id !in existing }
        val pair = added.filter { it.seriesId == rule.id && it.occurrence == index }
        if (pair.isEmpty()) return false
        val nextRules = data.rules.map { if (it.id == rule.id) generated.data.rules.single() else it }
        val deferred = added.filter { it.occurrence != index }
        val checked = SnapshotCodec.encode(data.copy(transactions = data.transactions + pair,
            deferredForecasts = data.deferredForecasts + deferred, rules = nextRules))
        checked.fill(0)
        transactions.addAll(pair); deferredForecasts.addAll(deferred)
        rules.clear(); rules.addAll(nextRules)
        row = pair.first { it.account == rule.account }
    }
    row ?: return false
    if (link.treated(row) || !canEditTransaction(row)) return false
    if (row in deferredForecasts) {
        val ids = setOfNotNull(row.id, row.peerId)
        val pair = deferredForecasts.filter { it.id in ids }
        deferredForecasts.removeAll { it.id in ids }; transactions.addAll(pair)
    }
    account.intValue = row.account
    destination.intValue = 1
    editEntry(row.id, locale)
    return draft?.editingId == row.id
}
