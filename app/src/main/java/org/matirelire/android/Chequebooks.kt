package org.matirelire.android

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

internal data class Chequebook(val id: String, val account: Int, val name: String,
    val first: String, val last: String, val next: Long, val active: Boolean = true) {
    fun format(value: Long) = value.toString().padStart(first.length, '0')
}
internal data class ChequeReservation(val books: List<Chequebook>, val bank: BankDetails)

internal object Chequebooks {
    fun number(text: String): Long? {
        val digits = text.trim().takeIf { Regex("[0-9]{1,40}").matches(it) } ?: return null
        return digits.trimStart('0').ifEmpty { "0" }.takeIf { it.length <= 12 }?.toLongOrNull()
    }
    fun nextNumber(book: Chequebook, rows: List<DemoTransaction>): String? {
        val used = rows.filter { it.account == book.account && it.amount.signum() < 0 && isChequePayment(it.payment) }
            .mapNotNull { number(it.bank.chequeNumber) }.toHashSet()
        var candidate = book.next
        while (candidate <= book.last.toLong() && candidate in used) candidate++
        return candidate.takeIf { it <= book.last.toLong() }?.let(book::format)
    }
    fun propose(draft: EntryDraft, books: List<Chequebook>, rows: List<DemoTransaction>): EntryDraft {
        if (draft.editingId != null || draft.income || draft.transferTarget != null || !isChequePayment(draft.payment)) return draft
        val book = books.firstOrNull { it.account == draft.account && it.active } ?: return draft
        return draft.copy(bank = draft.bank.copy(chequebookId = book.id, chequeNumber = nextNumber(book, rows).orEmpty()))
    }
    /** A number is consumed only by a successfully validated transaction snapshot. */
    fun reserve(books: List<Chequebook>, rows: List<DemoTransaction>, draft: EntryDraft, previous: DemoTransaction?): ChequeReservation? {
        val bank = draft.bank.normalized()
        if (draft.income || draft.transferTarget != null || !isChequePayment(draft.payment)) return ChequeReservation(books, bank.copy(chequebookId = null))
        val chosen = number(bank.chequeNumber)
        val same = previous?.let { it.account == draft.account && it.amount.signum() < 0 && isChequePayment(it.payment) &&
            (chosen != null && chosen == number(it.bank.chequeNumber) || bank.chequeNumber == it.bank.chequeNumber) } == true
        if (!same && bank.chequeNumber.isNotBlank() && rows.any { it.id != previous?.id && it.account == draft.account && it.amount.signum() < 0 &&
            isChequePayment(it.payment) && (chosen != null && chosen == number(it.bank.chequeNumber) || bank.chequeNumber == it.bank.chequeNumber) }) return null
        val book = if (bank.chequebookId != null) books.firstOrNull { it.id == bank.chequebookId && it.account == draft.account } ?: return null
            else chosen?.let { value -> books.firstOrNull { it.account == draft.account && value in it.first.toLong()..it.last.toLong() } }
        if (book == null) return ChequeReservation(books, bank)
        if (chosen == null || chosen !in book.first.toLong()..book.last.toLong() || (!same && chosen < book.next)) return null
        return ChequeReservation(books.map { if(it.id == book.id) it.copy(next = maxOf(it.next, chosen + 1)) else it }, bank.copy(chequebookId = book.id))
    }
    fun validate(data: LedgerData) {
        val books = data.chequebooks
        require(books.size <= 500 && books.map { it.id }.distinct().size == books.size)
        books.forEach { book ->
            require(book.id.length == 36 && UUID.fromString(book.id).toString() == book.id && book.account in data.openings.indices)
            require(book.name.isNotBlank() && book.name == book.name.trim() && book.name.length <= 60 && book.name.none(Character::isISOControl))
            val first = requireNotNull(number(book.first)); val last = requireNotNull(number(book.last))
            require(book.first.length <= 12 && book.last.length <= 12 && last >= first && last - first < 10_000 && book.next in first..last+1)
            require(books.none { it.id != book.id && it.account == book.account && maxOf(first,it.first.toLong()) <= minOf(last,it.last.toLong()) })
        }
        require(books.filter { it.active }.groupBy { it.account }.values.all { it.size <= 1 })
        (data.transactions + data.deferredForecasts).forEach { row -> row.bank.chequebookId?.let { id ->
            val book = requireNotNull(books.firstOrNull { it.id == id })
            val number = requireNotNull(number(row.bank.chequeNumber))
            require(row.account == book.account && row.amount.signum() < 0 && row.peerId == null && isChequePayment(row.payment))
            require(number in book.first.toLong()..book.last.toLong() && number < book.next)
        } }
        require((data.transactions + data.deferredForecasts).filter { it.bank.chequebookId != null }
            .groupBy { it.account to number(it.bank.chequeNumber) }.values.all { it.size == 1 })
        data.draft?.let { draft -> draft.bank.chequebookId?.let { id ->
            require(books.any { it.id == id && it.account == draft.account })
            require(!draft.income && draft.transferTarget == null && isChequePayment(draft.payment))
        } }
    }
    fun encode(books: List<Chequebook>) = JSONArray(books.map { b -> JSONObject().put("id",b.id).put("account",b.account)
        .put("name",b.name).put("first",b.first).put("last",b.last).put("next",b.next).put("active",b.active) })
    fun decode(list: JSONArray): List<Chequebook> {
        require(list.length() <= 500)
        return (0 until list.length()).map { i -> list.getJSONObject(i).let {
            Chequebook(it.getString("id"),it.getInt("account"),it.getString("name"),it.getString("first"),it.getString("last"),it.getLong("next"),it.getBoolean("active")) } }
    }
}

private data class ChequePaymentUpdate(val payments: List<String>, val options: Map<String, ReferenceOptions>)

private fun DemoViewModel.chequePaymentUpdate(account: Int, defaultName: String): ChequePaymentUpdate? {
    val candidates = payments.filter { isChequePayment(it) && !isTransferPayment(it) }
    val selectable = referenceChoices(false,account,false)
    val existing = candidates.firstOrNull { it in selectable } ?: candidates.firstOrNull()
    val name = existing ?: run {
        if(payments.size >= 500) { reportReferenceLimit(); return null }
        val base = (if(isChequePayment(defaultName)) defaultName.trim() else "Chèque").take(50)
        var proposed = base; var suffix = 2
        while(payments.any { it.equals(proposed,ignoreCase=true) }) proposed = "$base (${suffix++})"
        proposed
    }
    val key = ReferenceCatalog.key(false,name)
    val previous = referenceOptions[key] ?: ReferenceOptions()
    // Creating a book explicitly enables cheque expenses for this account, preserving other scopes.
    val visible = previous.copy(hidden=false,kind=if(previous.kind==ReferenceKind.INCOME) ReferenceKind.ANY else previous.kind,
        accounts=if(previous.accounts.isEmpty()) emptySet() else previous.accounts+account)
    val options = referenceOptions.toMutableMap().apply { if(visible==ReferenceOptions()) remove(key) else put(key,visible) }
    return ChequePaymentUpdate(if(existing==null) payments.toList()+name else payments.toList(),options)
}

/** Repair older books only when no cheque payment exists; explicit hiding is left intact. */
internal fun DemoViewModel.ensureChequebookPayment(defaultName: String) {
    if(chequebooks.isEmpty() || payments.any { isChequePayment(it) && !isTransferPayment(it) }) return
    val change = chequePaymentUpdate(chequebooks.first().account,defaultName) ?: return
    SnapshotCodec.encode(exportData().copy(payments=change.payments,referenceOptions=change.options)).fill(0)
    payments.clear();payments.addAll(change.payments)
    referenceOptions.clear();referenceOptions.putAll(change.options)
    onChange?.invoke()
}

internal fun DemoViewModel.addChequebook(account: Int, name: String, first: String, last: String, chequePaymentName: String = "Chèque"): Boolean {
    if(isArchived(account) || account !in openings.indices || chequebooks.size >= 500) return false
    val start = Chequebooks.number(first) ?: return false; val end = Chequebooks.number(last) ?: return false
    if (first.trim().length > 12 || last.trim().length > 12 || end < start || end - start >= 10_000 || name.trim().isEmpty() || name.trim().length > 60 || name.any(Character::isISOControl)) return false
    val historical = (transactions + deferredForecasts).filter { it.account == account && it.amount.signum() < 0 && isChequePayment(it.payment) }
        .mapNotNull { Chequebooks.number(it.bank.chequeNumber) }.filter { it in start..end }.maxOrNull()
    val cursor = maxOf(start, (historical ?: (start - 1)) + 1)
    val book = Chequebook(UUID.randomUUID().toString(),account,name.trim(),first.trim(),last.trim(),cursor)
    val next = chequebooks.map { if(it.account == account) it.copy(active = false) else it } + book
    val payment = chequePaymentUpdate(account,chequePaymentName) ?: return false
    val check = runCatching { SnapshotCodec.encode(exportData().copy(chequebooks = next,payments=payment.payments,referenceOptions=payment.options)) }.getOrNull() ?: return false
    check.fill(0)
    payments.clear();payments.addAll(payment.payments)
    referenceOptions.clear();referenceOptions.putAll(payment.options)
    chequebooks.clear(); chequebooks.addAll(next); onChange?.invoke(); return true
}
internal fun DemoViewModel.activateChequebook(id: String) {
    val book = chequebooks.firstOrNull { it.id == id } ?: return
    if(isArchived(book.account)) return
    val next = chequebooks.map { if(it.account == book.account) it.copy(active = it.id == id) else it }
    SnapshotCodec.encode(exportData().copy(chequebooks = next)).fill(0)
    chequebooks.clear();chequebooks.addAll(next);onChange?.invoke()
}
internal fun DemoViewModel.chooseChequebook(id: String?) {
    val current = draft ?: return
    if(current.income || current.transferTarget != null || !isChequePayment(current.payment)) return
    val book = chequebooks.firstOrNull { it.id == id && it.account == current.account }
    if(id != null && book == null) return
    updateDraft(current.copy(bank = current.bank.copy(chequebookId = book?.id,
        chequeNumber = book?.let { Chequebooks.nextNumber(it,transactions + deferredForecasts) }.orEmpty())))
}
