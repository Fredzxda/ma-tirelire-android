package org.matirelire.android

import java.text.Normalizer
import java.util.Locale
import java.math.BigDecimal

/** Text and amount prefixes combine; an unsigned amount matches debit or credit. */
internal object TransactionSearch {
    private fun normalized(text: String) = Normalizer.normalize(text, Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").lowercase(Locale.ROOT).replace('−', '-').replace(' ', ' ').replace(' ', ' ')
    private val grouping = Regex("(?<![\\p{L}\\p{N}])[+-]?[0-9]{1,3}(?:[ \\u00a0\\u202f][0-9]{3})+(?:[.,][0-9]{1,3})?(?![\\p{L}\\p{N}])")
    private fun number(word: String): BigDecimal? {
        var value = word.replace(Regex("\\p{Sc}"), "")
        if ('.' in value && ',' in value) {
            val decimal = if (value.lastIndexOf('.') > value.lastIndexOf(',')) '.' else ','
            val separator = if (decimal == '.') ',' else '.'
            val parts = value.split(decimal)
            if (parts.size != 2 || !Regex("[+-]?[0-9]{1,3}(?:" + Regex.escape(separator.toString()) + "[0-9]{3})+").matches(parts[0])) return null
            value = parts[0].replace(separator.toString(), "") + "." + parts[1]
        } else value = value.replace(',', '.')
        return value.takeIf { Regex("[+-]?[0-9]{1,18}(?:[.][0-9]{1,3})?").matches(it) }?.toBigDecimalOrNull()
    }
    fun filter(rows: List<DemoTransaction>, query: String, clearing: ClearingFilter = ClearingFilter.ANY): List<DemoTransaction> {
        val compact = grouping.replace(normalized(query)) { it.value.replace(Regex("[ \\u00a0\\u202f]"), "") }
        val tokens = compact.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val hasAmount = tokens.any { number(it) != null }
        val words = tokens.filterNot { hasAmount && it.matches(Regex("\\p{Sc}+")) }
        if (words.isEmpty()) return rows.filter(clearing::accepts)
        return rows.filter(clearing::accepts).filter { row ->
            val text = normalized((listOf(row.description, if (row.peerId == null) row.merchant else "", if (row.splits.isEmpty()) row.category else "", row.payment) + row.splits.flatMap { listOf(it.category, it.description) }).joinToString(" "))
            words.all { word ->
                word in text || number(word)?.let { amount ->
                    listOfNotNull(row.amount, row.originalAmount).any {
                        val signMatches = when { '-' in word -> it.signum() < 0; '+' in word -> it.signum() > 0; else -> true }
                        signMatches && it.abs().toPlainString().startsWith(amount.abs().toPlainString())
                    }
                } == true
            }
        }
    }
}
