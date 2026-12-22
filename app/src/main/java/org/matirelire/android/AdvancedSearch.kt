package org.matirelire.android

import java.math.BigDecimal
import org.json.JSONObject

internal enum class SearchLogic { ALL, ANY, NONE }
internal enum class AmountMatch { ANY, EQUAL, MINIMUM, MAXIMUM, RANGE }
internal enum class RecurrenceMatch { ANY, ORDINARY, RECURRING, FORECAST, READY, CONFIRMED }

/** Applied navigation criteria only; never part of the accounting snapshot. */
internal data class AdvancedSearch(
    val logic: SearchLogic = SearchLogic.ALL,
    val amountMatch: AmountMatch = AmountMatch.ANY,
    val amount: BigDecimal? = null,
    val upperAmount: BigDecimal? = null,
    val category: String = "",
    val descendants: Boolean = false,
    val payment: String = "",
    val cheque: String = "",
    val statement: String = "",
    val recurrence: RecurrenceMatch = RecurrenceMatch.ANY,
) {
    init {
        require(category.length <= 60 && payment.length <= 60 && cheque.length <= 40 && statement.length <= 40)
        require(listOf(category, payment, cheque, statement).none { s -> s.any(Character::isISOControl) })
        require(listOfNotNull(amount, upperAmount).all { it.abs() < BigDecimal("1000000000000") && it.scale() in 0..3 })
        require(amountMatch == AmountMatch.ANY || amount != null)
        require(amountMatch != AmountMatch.RANGE || (upperAmount != null && amount!! <= upperAmount))
    }
    val active get() = amountMatch != AmountMatch.ANY || category.isNotEmpty() || payment.isNotEmpty() ||
        cheque.isNotEmpty() || statement.isNotEmpty() || recurrence != RecurrenceMatch.ANY

    fun encode(): JSONObject = JSONObject().put("logic", logic.name).put("amountMatch", amountMatch.name)
        .put("amount", amount?.toPlainString()).put("upper", upperAmount?.toPlainString())
        .put("category", category).put("descendants", descendants).put("payment", payment)
        .put("cheque", cheque).put("statement", statement).put("recurrence", recurrence.name)

    companion object {
        fun decode(json: JSONObject?) = if (json == null) AdvancedSearch() else AdvancedSearch(
            SearchLogic.valueOf(json.getString("logic")), AmountMatch.valueOf(json.getString("amountMatch")),
            if (json.has("amount")) json.getString("amount").toBigDecimal() else null,
            if (json.has("upper")) json.getString("upper").toBigDecimal() else null,
            json.getString("category"), json.getBoolean("descendants"), json.getString("payment"),
            json.getString("cheque"), json.getString("statement"), RecurrenceMatch.valueOf(json.getString("recurrence")),
        )
    }
}

internal object AdvancedTransactionSearch {
    /** Account, period and clearing are outer constraints, even for ANY and NONE. */
    fun filter(rows: List<DemoTransaction>, query: String, clearing: ClearingFilter, criteria: AdvancedSearch,
        categoryChildren: Set<String> = emptySet()): List<DemoTransaction> {
        val predicates = mutableListOf<(DemoTransaction) -> Boolean>()
        if (query.isNotBlank()) {
            val matches = TransactionSearch.filter(rows, query).mapTo(hashSetOf()) { it.id }
            predicates += { it.id in matches }
        }
        if (criteria.amountMatch != AmountMatch.ANY) predicates += { row ->
            when (criteria.amountMatch) {
                AmountMatch.EQUAL -> row.amount.compareTo(criteria.amount!!) == 0
                AmountMatch.MINIMUM -> row.amount >= criteria.amount!!
                AmountMatch.MAXIMUM -> row.amount <= criteria.amount!!
                AmountMatch.RANGE -> row.amount >= criteria.amount!! && row.amount <= criteria.upperAmount!!
                AmountMatch.ANY -> true
            }
        }
        if (criteria.category.isNotEmpty()) predicates += { row ->
            val names = if (row.splits.isEmpty()) listOf(row.category) else row.splits.map { it.category }
            row.peerId == null && names.any { it == criteria.category || (criteria.descendants && it in categoryChildren) }
        }
        if (criteria.payment.isNotEmpty()) predicates += { it.payment == criteria.payment }
        if (criteria.cheque.isNotEmpty()) predicates += { it.bank.chequeNumber == criteria.cheque }
        if (criteria.statement.isNotEmpty()) predicates += { it.bank.statementNumber == criteria.statement }
        if (criteria.recurrence != RecurrenceMatch.ANY) predicates += { row ->
            when (criteria.recurrence) {
                RecurrenceMatch.ANY -> true
                RecurrenceMatch.ORDINARY -> row.seriesId == null
                RecurrenceMatch.RECURRING -> row.seriesId != null
                RecurrenceMatch.FORECAST -> row.seriesId != null && !row.amountConfirmed && !row.readyToConfirm
                RecurrenceMatch.READY -> row.seriesId != null && !row.amountConfirmed && row.readyToConfirm
                RecurrenceMatch.CONFIRMED -> row.seriesId != null && row.amountConfirmed
            }
        }
        return rows.filter { row -> clearing.accepts(row) && (predicates.isEmpty() || when (criteria.logic) {
            SearchLogic.ALL -> predicates.all { it(row) }
            SearchLogic.ANY -> predicates.any { it(row) }
            SearchLogic.NONE -> predicates.none { it(row) }
        }) }
    }
}
