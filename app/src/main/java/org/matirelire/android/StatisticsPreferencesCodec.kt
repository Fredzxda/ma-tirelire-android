package org.matirelire.android

import org.json.JSONArray
import org.json.JSONObject
import java.time.temporal.ChronoUnit

/** Preferences travel only inside the existing encrypted snapshot and backup. */
internal object StatisticsPreferencesCodec {
    fun validate(value: StatisticsPreferences, accounts: IntRange) {
        require(value.accounts.isNotEmpty() && value.accounts.all { it in accounts })
        val from = requireNotNull(OperationDates.parse(value.from))
        val until = requireNotNull(OperationDates.parse(value.until))
        require(from.year in 1..9999 && until.year in 1..9999)
        require(ChronoUnit.DAYS.between(from, until) in 0..3660)
        require(value.categoryDepth in 0..2)
        require(value.category.length <= 60 && value.payment.length <= 60 && value.party.length <= 100)
        require(listOf(value.category, value.payment, value.party).none { text -> text.any { Character.isISOControl(it) } })
    }

    fun encode(value: StatisticsPreferences): JSONObject = JSONObject()
        .put("accounts", JSONArray(value.accounts.sorted()))
        .put("from", value.from).put("until", value.until)
        .put("group", value.group.name).put("interval", value.interval.name)
        .put("valueDates", value.valueDates).put("categoryDepth", value.categoryDepth)
        .put("includeZeros", value.includeZeros)
        .put("metric", value.metric.name).put("view", value.view.name).put("sort", value.sort.name)
        .put("ascending", value.ascending).put("category", value.category)
        .put("descendants", value.descendants).put("payment", value.payment)
        .put("party", value.party).put("markedOnly", value.markedOnly)

    fun decode(json: JSONObject, accounts: IntRange): StatisticsPreferences {
        fun text(key: String, default: String) = if (json.has(key)) requireNotNull(json.get(key) as? String) else default
        fun boolean(key: String, default: Boolean) = if (json.has(key)) requireNotNull(json.get(key) as? Boolean) else default
        val selected = json.getJSONArray("accounts")
        require(selected.length() in 1..accounts.count())
        val indices = (0 until selected.length()).map {
            requireNotNull(selected.get(it) as? Int)
        }
        require(indices.distinct().size == indices.size)
        return StatisticsPreferences(
            accounts = indices.toSet(),
            from = requireNotNull(json.get("from") as? String),
            until = requireNotNull(json.get("until") as? String),
            group = StatisticsGroup.valueOf(requireNotNull(json.get("group") as? String)),
            interval = StatisticsInterval.valueOf(requireNotNull(json.get("interval") as? String)),
            valueDates = requireNotNull(json.get("valueDates") as? Boolean),
            categoryDepth = requireNotNull(json.get("categoryDepth") as? Int),
            includeZeros = requireNotNull(json.get("includeZeros") as? Boolean),
            metric = StatisticsMetric.valueOf(text("metric", "EXPENSE")),
            view = StatisticsView.valueOf(text("view", "PIE")),
            sort = StatisticsSort.valueOf(text("sort", "EXPENSE")),
            ascending = boolean("ascending", false),
            category = text("category", ""),
            descendants = boolean("descendants", true),
            payment = text("payment", ""),
            party = text("party", ""),
            markedOnly = boolean("markedOnly", false)
        ).also { validate(it, accounts) }
    }
}
