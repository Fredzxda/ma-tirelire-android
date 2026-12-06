package org.matirelire.android

import java.text.Normalizer
import java.util.Locale

internal object PartySuggestions {
    private fun normalized(value: String) = Normalizer.normalize(value.trim(), Normalizer.Form.NFD)
        .replace(Regex("""\p{M}+"""), "").lowercase(Locale.ROOT)
    fun find(rows: List<DemoTransaction>, draft: EntryDraft): List<String> {
        val query = normalized(draft.merchant)
        if (draft.transferTarget != null || query.isEmpty()) return emptyList()
        return rows.asSequence().filter { it.peerId == null && it.id != draft.editingId &&
            (it.seriesId == null || it.amountConfirmed) && it.merchant.isNotBlank() && normalized(it.merchant).startsWith(query) }
            .sortedByDescending { it.id }.map { it.merchant }.distinctBy(::normalized).take(5).toList()
    }
}
internal fun DemoViewModel.changeParty(value: String) {
    val current = draft ?: return
    if (current.transferTarget == null) updateDraft(current.copy(merchant = value.take(100), merchantEdited = true))
}
internal fun DemoViewModel.selectParty(value: String) {
    val current = draft ?: return
    if (value in PartySuggestions.find(transactions, current)) changeParty(value)
}
