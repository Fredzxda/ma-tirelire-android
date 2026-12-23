package org.matirelire.android

internal enum class BatchAction { CLEAR, DELETE }
internal data class BatchPlan(val action: BatchAction, val rows: List<DemoTransaction>)

/** Scope is captured from the currently visible marked rows; transfer counterparts are indivisible. */
internal fun DemoViewModel.operationPairIds(rows: Collection<DemoTransaction>): Set<Long> =
    rows.flatMap { listOfNotNull(it.id, it.peerId) }.toSet()

internal fun DemoViewModel.markOperations(ids: Set<Long>, invert: Boolean = false, marked: Boolean = true) {
    val selected = transactions.filter { it.id in ids }
    val handled = hashSetOf<Long>()
    val byId = transactions.associateBy { it.id }
    val changes = mutableMapOf<Long, Boolean>()
    for (row in selected) {
        if (row.id in handled) continue
        val pairIds = operationPairIds(listOf(row))
        val pair = pairIds.mapNotNull(byId::get)
        if (pair.any { isArchived(it.account) } || pair.size != pairIds.size) continue
        val value = if (invert) !row.marked else marked
        pairIds.forEach { changes[it] = value }
        handled.addAll(pairIds)
    }
    val next = transactions.map { row -> changes[row.id]?.let { row.copy(marked = it) } ?: row }
    if (next != transactions.toList()) publishOperationState(exportData().copy(transactions = next))
}

internal fun DemoViewModel.previewBatch(action: BatchAction, visibleIds: Set<Long>): BatchPlan? {
    if (draft != null || accountDraft != null || reconciliation != null) return null
    val selected = transactions.filter { it.id in visibleIds && it.marked }
    if (selected.isEmpty()) return null
    val ids = operationPairIds(selected)
    val rows = transactions.filter { it.id in ids }
    if (rows.size != ids.size || rows.any { isArchived(it.account) }) return null
    return BatchPlan(action, rows)
}

internal fun DemoViewModel.applyBatch(plan: BatchPlan): Boolean {
    if (draft != null || accountDraft != null || reconciliation != null || plan.rows.isEmpty()) return false
    val ids = plan.rows.mapTo(hashSetOf()) { it.id }
    val current = transactions.filter { it.id in ids }
    if (current != plan.rows || current.any { !it.marked || isArchived(it.account) } ||
        operationPairIds(current) != ids) return false
    val data = when (plan.action) {
        BatchAction.CLEAR -> Pointing.set(exportData(), ids, true)
        BatchAction.DELETE -> exportData().copy(transactions = transactions.filterNot { it.id in ids })
    }
    publishOperationState(data)
    return true
}
