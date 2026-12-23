package org.matirelire.android

import java.math.BigDecimal
import java.time.LocalDate

internal data class ReconciliationCriteria(val from: String = "", val through: String = "",
    val minimum: String = "1", val maximum: String = "48") {
    fun valid(): Boolean = (from.isEmpty() || OperationDates.parse(from) != null) &&
        (through.isEmpty() || OperationDates.parse(through) != null) &&
        (from.isEmpty() || through.isEmpty() || from <= through) &&
        minimum.toIntOrNull()?.let { it in 1..128 } == true &&
        maximum.toIntOrNull()?.let { it in (minimum.toIntOrNull() ?: 129)..128 } == true
}

internal data class ReconciliationResult(val choices: List<Set<Long>> = emptyList(),
    val limited: Boolean = false, val tooMany: Boolean = false)

/** Bounded enumeration of recorded amounts, with exact decimal arithmetic. Never a proof of uniqueness. */
internal object ReconciliationSearch {
    const val MAX_CANDIDATES = 128
    fun find(rows: List<DemoTransaction>, selected: Set<Long>, difference: BigDecimal,
        criteria: ReconciliationCriteria, checkCancelled: () -> Unit = {}): ReconciliationResult {
        require(criteria.valid())
        val candidates = rows.filter { row ->
            row.id !in selected && OperationDates.parse(row.date)?.let { date ->
                (criteria.from.isEmpty() || date >= LocalDate.parse(criteria.from)) &&
                (criteria.through.isEmpty() || date <= LocalDate.parse(criteria.through))
            } == true
        }.sortedWith(compareBy<DemoTransaction> { it.date }.thenBy { it.id })
        if (candidates.size > MAX_CANDIDATES) return ReconciliationResult(limited = true, tooMany = true)
        val minimum = criteria.minimum.toInt()
        val maximum = minOf(criteria.maximum.toInt(), candidates.size)
        val low = Array(candidates.size + 1) { BigDecimal.ZERO }
        val high = Array(candidates.size + 1) { BigDecimal.ZERO }
        for (i in candidates.indices.reversed()) {
            low[i] = low[i + 1] + candidates[i].amount.min(BigDecimal.ZERO)
            high[i] = high[i + 1] + candidates[i].amount.max(BigDecimal.ZERO)
        }
        val results = mutableListOf<Set<Long>>()
        val chosen = linkedSetOf<Long>()
        var visited = 0
        var limited = false
        fun visit(index: Int, sum: BigDecimal) {
            if (++visited > 100_000 || results.size >= 8) { limited = true; return }
            if (visited % 256 == 0) checkCancelled()
            if (chosen.size > maximum || chosen.size + candidates.size - index < minimum ||
                difference < sum + low[index] || difference > sum + high[index]) return
            if (index == candidates.size || chosen.size == maximum) {
                if (chosen.size >= minimum && sum.compareTo(difference) == 0) results.add(chosen.toSet())
                return
            }
            chosen.add(candidates[index].id)
            visit(index + 1, sum + candidates[index].amount)
            chosen.remove(candidates[index].id)
            if (!limited) visit(index + 1, sum)
        }
        visit(0, BigDecimal.ZERO)
        checkCancelled()
        return ReconciliationResult(results, limited)
    }
}
