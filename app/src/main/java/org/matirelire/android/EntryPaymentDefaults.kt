package org.matirelire.android

/** New entries reuse a recorded payment, without copying a cheque, forecast or transfer target. */
internal object EntryPaymentDefaults {
    fun latest(rows: List<DemoTransaction>, allowed: List<String>, account: Int, income: Boolean): String =
        rows.asSequence().filter {
            it.account == account && (it.amount.signum() > 0) == income && it.amount.signum() != 0 &&
                it.peerId == null && (it.seriesId == null || it.amountConfirmed) &&
                it.payment.isNotBlank() && it.payment in allowed
        }.maxByOrNull { it.id }?.payment.orEmpty()
}
