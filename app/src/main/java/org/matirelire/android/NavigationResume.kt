package org.matirelire.android

import org.json.JSONObject
import java.time.YearMonth

/** Persist sensitive navigation only inside the encrypted vault. */
internal class NavigationResume {
    private var fallback: Pair<Int, Int>? = null
    private var failedWrite = false
    fun capture(model: DemoViewModel, put: (ByteArray) -> Unit) {
        fallback = model.account.intValue to model.destination.intValue
        failedWrite = true
        var bytes: ByteArray? = null
        try {
            val scroll = model.operationsScrollPosition?.invoke() ?: model.pendingOperationsScroll ?: (0 to 0)
            val payload = JSONObject().put("version", 2).put("account", model.account.intValue)
                .put("destination", model.destination.intValue).put("month", model.accountPeriod.month.toString())
                .put("scope", model.accountPeriod.scope.name).put("current", model.accountPeriod.followsCurrent)
                .put("from", model.accountPeriod.from?.toString()).put("until", model.accountPeriod.until?.toString())
                .put("advanced", model.advancedSearch.encode())
                .put("clearing", model.clearingFilter.name).put("query", model.searchQuery.take(200)).put("menu", model.operationsMenu.name)
                .put("index", scroll.first.coerceIn(0, MAX_POSITION)).put("offset", scroll.second.coerceIn(0, MAX_POSITION))
                .toString().toByteArray(Charsets.UTF_8)
            bytes = payload
            put(payload); failedWrite = false
        } catch (_: Exception) { /* Navigation must never prevent locking and clearing the ledger. */ }
        finally { bytes?.fill(0) }
    }
    fun restore(model: DemoViewModel, get: () -> ByteArray?) {
        var account = fallback?.first ?: 0
        var destination = fallback?.second ?: 0
        if (!failedWrite) {
            val bytes = runCatching { get() }.getOrNull()
            try {
                if (bytes != null && bytes.size in 1..8192) {
                    val state = JSONObject(bytes.toString(Charsets.UTF_8))
                    val version = state.getInt("version"); require(version in 1..2)
                    val selected = state.getInt("account"); val savedScreen = state.getInt("destination")
                    require(selected in model.openings.indices && savedScreen in 0..(if (version == 1) 2 else 3))
                    val screen = if (version == 1 && savedScreen == 2) 3 else savedScreen
                    val month = YearMonth.parse(state.getString("month")); require(month.year in 1..9999)
                    val period = AccountPeriod(month, PeriodScope.valueOf(state.getString("scope")), state.getBoolean("current"),
                        state.optString("from").takeIf { it.isNotEmpty() }?.let(java.time.LocalDate::parse),
                        state.optString("until").takeIf { it.isNotEmpty() }?.let(java.time.LocalDate::parse))
                    val advanced = AdvancedSearch.decode(state.optJSONObject("advanced"))
                    val query = state.getString("query"); require(query.length <= 200)
                    val clearing = ClearingFilter.valueOf(state.optString("clearing", "ANY"))
                    val menu = OperationsMenu.valueOf(state.getString("menu"))
                    val index = state.getInt("index"); val offset = state.getInt("offset")
                    require(index in 0..MAX_POSITION && offset in 0..MAX_POSITION)
                    account = selected; destination = screen
                    model.accountPeriod = period; model.searchQuery = query; model.operationsMenu = menu; model.clearingFilter = clearing
                    model.advancedSearch = advanced; model.advancedSearchDraft = null
                    model.pendingOperationsScroll = index to offset
                }
            } catch (_: Exception) { /* Malformed navigation cannot prevent opening the ledger. */ }
            finally { bytes?.fill(0) }
        }
        model.account.intValue = (model.draft?.account ?: account).takeIf { it in model.openings.indices } ?: 0
        model.destination.intValue = destination.takeIf { it in 0..3 } ?: 0
        if (model.destination.intValue == 2) model.openStatistics()
    }
    fun reset(put: (ByteArray) -> Unit) {
        fallback = null; failedWrite = true
        put(ByteArray(0))
        failedWrite = false
    }
    private companion object { const val MAX_POSITION = 1_000_000 }
}
