package org.matirelire.android

import java.text.Normalizer
import java.util.Locale

internal fun isChequePayment(payment: String): Boolean {
    val name = Normalizer.normalize(payment.trim(), Normalizer.Form.NFD)
        .replace(Regex("""\p{M}+"""), "").lowercase(Locale.ROOT)
    return Regex("""^(cheques?|checks?)(?:\b.*)?$""").matches(name)
}
