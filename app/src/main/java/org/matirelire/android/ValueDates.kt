package org.matirelire.android

import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject

internal data class ValueDateRule(val payment: String, val income: Boolean, val days: Int, val workingDays: Boolean = false)
internal data class ValueDateSettings(
    val rules: List<ValueDateRule> = emptyList(),
    val closedWeekdays: Set<Int> = setOf(6, 7),
    val closedDates: Set<String> = emptySet(),
) {
    fun validate(payments: List<String>) {
        require(rules.size <= 1000 && rules.map { it.payment to it.income }.distinct().size == rules.size)
        require(rules.all { it.payment in payments && it.days in -365..365 })
        require(closedWeekdays.size <= 6 && closedWeekdays.all { it in 1..7 })
        require(closedDates.size <= 1000 && closedDates.all { it.length == 10 && OperationDates.parse(it)?.toString() == it })
    }
    fun encode() = JSONObject().put("rules", JSONArray(rules.map {
        JSONObject().put("payment", it.payment).put("income", it.income).put("days", it.days).put("working", it.workingDays)
    })).put("weekdays", JSONArray(closedWeekdays.sorted())).put("dates", JSONArray(closedDates.sorted()))
    companion object {
        fun decode(json: JSONObject, payments: List<String>): ValueDateSettings {
            val rules = json.getJSONArray("rules"); val weekdays = json.getJSONArray("weekdays"); val dates = json.getJSONArray("dates")
            require(rules.length() <= 1000 && weekdays.length() <= 6 && dates.length() <= 1000)
            val week = (0 until weekdays.length()).map { weekdays.getInt(it) }
            val excluded = (0 until dates.length()).map { dates.getString(it) }
            require(week.distinct().size == week.size && excluded.distinct().size == excluded.size)
            return ValueDateSettings((0 until rules.length()).map { i -> rules.getJSONObject(i).let {
                ValueDateRule(it.getString("payment"), it.getBoolean("income"), it.getInt("days"), it.getBoolean("working"))
            } }, week.toSet(), excluded.toSet()).also { it.validate(payments) }
        }
    }
}
internal object ValueDates {
    /** Zero means the operation day, even when closed. The starting day is never counted. */
    fun propose(draft: EntryDraft, settings: ValueDateSettings): String? {
        if (draft.bank.valueDate.isNotEmpty() || draft.transferTarget != null) return null
        val rule = settings.rules.singleOrNull { it.payment == draft.payment && it.income == draft.income } ?: return null
        if (rule.days !in -365..365 || settings.closedWeekdays.size > 6 || settings.closedDates.size > 1000) return null
        var date = OperationDates.parse(draft.date) ?: return null
        var remaining = kotlin.math.abs(rule.days)
        val step = if (rule.days < 0) -1L else 1L
        // At most six closed weekdays and 1000 exclusions: a finite defensive bound.
        repeat(10000) {
            if (remaining == 0) return date.toString().takeIf { OperationDates.parse(it) != null }
            date = runCatching { date.plusDays(step) }.getOrNull() ?: return null
            if (!rule.workingDays || (date.dayOfWeek.value !in settings.closedWeekdays && date.toString() !in settings.closedDates)) remaining--
        }
        return null
    }
}
internal fun DemoViewModel.setValueDateSettings(value: ValueDateSettings) {
    value.validate(payments)
    SnapshotCodec.encode(exportData().copy(valueDateSettings = value)).fill(0)
    valueDateSettings = value
    onChange?.invoke()
}
internal fun DemoViewModel.acceptValueDateProposal(): Boolean {
    val current = draft ?: return false
    val proposal = ValueDates.propose(current, valueDateSettings) ?: return false
    updateDraft(current.copy(bank = current.bank.copy(valueDate = proposal)))
    return true
}
