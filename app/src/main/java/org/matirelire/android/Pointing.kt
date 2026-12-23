package org.matirelire.android

/** A bank clearing confirms that recorded occurrence, never the future template or other occurrences. */
internal object Pointing {
    fun confirmCleared(data: LedgerData): LedgerData {
        val keys = data.transactions.filter { it.cleared && it.seriesId != null }
            .mapTo(hashSetOf()) { it.seriesId to it.occurrence }
        if (keys.isEmpty()) return data
        val rows = data.transactions.map { row ->
            if ((row.seriesId to row.occurrence) in keys && (!row.amountConfirmed || row.readyToConfirm))
                row.copy(amountConfirmed = true, readyToConfirm = false) else row
        }
        val maxima = mutableMapOf<String, Int>()
        rows.forEach { row ->
            val series = row.seriesId
            if (series != null && row.amountConfirmed)
                maxima[series] = maxOf(maxima[series] ?: 0, row.occurrence ?: 0)
        }
        val rules = data.rules.map { rule ->
            val confirmed = maxima[rule.id] ?: 0
            if (confirmed > rule.confirmedThrough) rule.copy(confirmedThrough = confirmed) else rule
        }
        return data.copy(transactions = rows, rules = rules)
    }

    fun set(data: LedgerData, ids: Set<Long>, cleared: Boolean): LedgerData =
        confirmCleared(data.copy(transactions = data.transactions.map {
            if (it.id in ids) it.copy(cleared = cleared) else it
        }))
}

internal fun DemoViewModel.publishOperationState(data: LedgerData) {
    val checked = SnapshotCodec.encode(data)
    checked.fill(0)
    transactions.clear(); transactions.addAll(data.transactions)
    rules.clear(); rules.addAll(data.rules)
    notifySeriesScheduleChanged()
}
