package org.matirelire.android

import org.json.JSONObject

/** Banking metadata belongs to one operation, never to a recurring template. */
internal data class BankDetails(
    val time: String = "",
    val valueDate: String = "",
    val chequeNumber: String = "",
    val statementNumber: String = "",
    val chequebookId: String? = null,
) {
    fun normalized() = copy(time = time.trim(), valueDate = valueDate.trim(),
        chequeNumber = chequeNumber.trim(), statementNumber = statementNumber.trim())

    fun valid(draft: Boolean = false): Boolean {
        val bounded = time.length <= 5 && valueDate.length <= 10 &&
            chequeNumber.length <= 40 && statementNumber.length <= 40 &&
            listOf(time, valueDate, chequeNumber, statementNumber).none { value -> value.any { Character.isISOControl(it) } }
        if (!bounded || (chequebookId != null && (chequebookId.length != 36 || runCatching { java.util.UUID.fromString(chequebookId).toString() == chequebookId }.getOrDefault(false).not()))) return false
        if (draft) return bounded
        return this == normalized() && (time.isEmpty() || Regex("([01][0-9]|2[0-3]):[0-5][0-9]").matches(time)) &&
            (valueDate.isEmpty() || (Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}").matches(valueDate) && OperationDates.parse(valueDate) != null))
    }

    fun encode() = JSONObject().put("time", time).put("valueDate", valueDate)
        .put("chequeNumber", chequeNumber).put("statementNumber", statementNumber)
        .apply { if (chequebookId != null) put("chequebookId", chequebookId) }

    companion object {
        fun decode(json: JSONObject?, draft: Boolean = false): BankDetails = requireNotNull(json).let {
            BankDetails(it.getString("time"), it.getString("valueDate"), it.getString("chequeNumber"), it.getString("statementNumber"), it.optString("chequebookId").takeIf(String::isNotEmpty))
                .also { bank -> require(bank.valid(draft)) }
        }
    }
}
