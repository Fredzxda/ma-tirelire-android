package org.matirelire.android

/** Called only after the user-authorized, verified recovery backup. */
internal object InternalPartyCleanup {
    fun clean(data: LedgerData) = data.copy(
        transactions = data.transactions.map { if(it.peerId != null) it.copy(merchant = "") else it },
        deferredForecasts = data.deferredForecasts.map { if(it.peerId != null) it.copy(merchant = "") else it },
        rules = data.rules.map { if(it.target != null) it.copy(merchant = "") else it },
        draft = data.draft?.let { if(it.transferTarget != null) it.copy(merchant = "", merchantEdited = false) else it })
    fun pending(data: LedgerData) = clean(data) != data
    suspend fun execute(before: LedgerData, backup: suspend () -> Unit, current: () -> LedgerData, replace: (LedgerData) -> Unit): Boolean {
        val after = clean(before)
        if(after == before) return false
        backup() // A failed write or failed verification stops here, before any replacement.
        if(current() != before) return false // Never overwrite edits made while the archive was being written.
        replace(after)
        return true
    }
}
