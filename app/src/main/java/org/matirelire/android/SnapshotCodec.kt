package org.matirelire.android

import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal

/** Versioned exchange representation. No device keys or backup passwords. */
internal data class LedgerData(
    val transactions: List<DemoTransaction>, val categories: List<String>,
    val payments: List<String>, val openings: List<BigDecimal>, val draft: EntryDraft?,
    val accountNames: List<String> = emptyList(),
    val transferPayment: String? = null,
    val rules: List<RecurringRule> = emptyList(),
    val anticipation: Anticipation = Anticipation.DUE,
    val transactionOrder: TransactionOrder = TransactionOrder.ORIGINAL,
    val dateMigrationVersion: Int = 0,
    val referenceOptions: Map<String, ReferenceOptions> = emptyMap(),
    val accountCurrencies: List<String> = emptyList(),
    val localRates: Map<String, String> = emptyMap(),
    val archivedAccounts: Set<Int> = emptySet(),
    val deferredForecasts: List<DemoTransaction> = emptyList(),
    val showCategoryIcons: Boolean = true,
    val chequebooks: List<Chequebook> = emptyList(),
    val valueDateSettings: ValueDateSettings = ValueDateSettings(),
    val entryTemplates: List<EntryTemplate> = emptyList(),
    val alertSettings: AlertSettings = AlertSettings(),
    val statisticsPreferences: StatisticsPreferences? = null,
    val accountProjectionDate: String? = null,
    val csvImportState: CsvImportState = CsvImportState(),
)

internal object SnapshotCodec {
    const val MAX_BYTES = LedgerLimits.MAX_SNAPSHOT_BYTES

    fun encode(data: LedgerData): ByteArray {
        fun encodeRows(values: List<DemoTransaction>): JSONArray {
        val rows = JSONArray()
        values.forEach { t -> rows.put(JSONObject().put("id", t.id).put("account", t.account)
            .apply { if (t.marked) put("marked", true) }
            .apply { if (t.merchant.isNotEmpty()) put("merchant", t.merchant) }.put("description", t.description).put("amount", t.amount.toPlainString())
            .put("exchangeAmount", t.exchangeAmount?.toPlainString() ?: JSONObject.NULL)
            .put("originalCurrency", t.originalCurrency ?: JSONObject.NULL).put("originalAmount", t.originalAmount?.toPlainString() ?: JSONObject.NULL)
            .apply { if (t.bank != BankDetails()) put("bank", t.bank.encode()) }.put("fxRate", t.fxRate?.toPlainString() ?: JSONObject.NULL).put("splits", Splits.encode(t.splits))
            .put("category", t.category).put("payment", t.payment).put("date", t.date).put("cleared", t.cleared).put("peerId", t.peerId ?: JSONObject.NULL).put("seriesId", t.seriesId ?: JSONObject.NULL).put("occurrence", t.occurrence ?: JSONObject.NULL).put("amountConfirmed", t.amountConfirmed).put("readyToConfirm", t.readyToConfirm)) }
        return rows
        }
        val rows = encodeRows(data.transactions)
        val d = data.draft?.let { draft -> JSONObject().put("account", draft.account).put("income", draft.income)
            .apply { if (draft.bank != BankDetails()) put("bank", draft.bank.encode()) }.put("inputCurrency", draft.inputCurrency).put("fxRate", draft.fxRate)
            .put("merchantEdited", draft.merchantEdited).apply { if (draft.merchant.isNotEmpty()) put("merchant", draft.merchant) }.put("splits", Splits.encodeDraft(draft.splits)).put("amount", draft.amount).put("description", draft.description).put("category", draft.category)
            .put("payment", draft.payment).put("addingCategory", draft.addingCategory).put("addingPayment", draft.addingPayment)
            .put("newCategory", draft.newCategory).put("newPayment", draft.newPayment)
            .put("editingId", draft.editingId ?: JSONObject.NULL).put("date", draft.date).put("transferTarget", draft.transferTarget ?: JSONObject.NULL)
            .put("repeatFrequency", draft.repeatFrequency.name).put("repeatUntil", draft.repeatUntil)
            .put("repeatCount", draft.repeatCount).put("applyToSeries", draft.applyToSeries) }
        val result = JSONObject().put("schema", if (data.csvImportState != CsvImportState()) 27 else if (data.statisticsPreferences != null || data.accountProjectionDate != null) 26 else if ((data.transactions + data.deferredForecasts).any { it.marked }) 24 else if (data.alertSettings != AlertSettings()) 23 else if (data.entryTemplates.isNotEmpty()) 22 else if (data.valueDateSettings != ValueDateSettings()) 21 else if (data.chequebooks.isNotEmpty()) 20 else if ((data.transactions + data.deferredForecasts).any { it.merchant.isNotEmpty() } || data.rules.any { it.merchant.isNotEmpty() } || data.draft?.let { it.merchant.isNotEmpty() || it.merchantEdited } == true) 19 else if ((data.transactions + data.deferredForecasts).any { it.bank != BankDetails() } || data.draft?.bank?.let { it != BankDetails() } == true) 18 else if (!data.showCategoryIcons || data.referenceOptions.values.any { it.icon != null || it.inheritIcon }) 17 else if (data.deferredForecasts.isNotEmpty()) 16 else if (data.transactions.any { it.splits.isNotEmpty() } || data.rules.any { it.splits.isNotEmpty() } || data.draft?.splits?.isNotEmpty() == true) 15 else if (data.archivedAccounts.isNotEmpty()) 14 else if (data.accountCurrencies.isNotEmpty() || data.localRates.isNotEmpty() || data.transactions.any { it.originalCurrency != null || it.exchangeAmount != null } || data.rules.any { it.targetAmount != null || it.originalCurrency != null } || data.draft?.let { it.inputCurrency.isNotBlank() || it.fxRate.isNotBlank() } == true) 13 else if (data.referenceOptions.isNotEmpty()) 12 else if (data.dateMigrationVersion > 0) 11 else if (data.transactionOrder != TransactionOrder.ORIGINAL) 10 else if (data.anticipation != Anticipation.DUE) 9 else if (data.rules.isNotEmpty() || data.draft?.repeatFrequency?.let { it != RepeatFrequency.NONE } == true) 9 else if (data.transferPayment != null) 4 else if (data.transactions.any { it.peerId != null } || data.draft?.transferTarget != null) 3 else if (data.accountNames.isEmpty()) 1 else 2)
            .put("dateMigrationVersion", data.dateMigrationVersion).put("transactionOrder", data.transactionOrder.name).put("anticipation", data.anticipation.name).put("rules", JSONArray(data.rules.map(RecurrenceCodec::encode))).put("transferPayment", data.transferPayment ?: JSONObject.NULL).put("accountNames", JSONArray(data.accountNames)).put("transactions", rows)
            .put("alertSettings", data.alertSettings.encode()).put("entryTemplates", EntryTemplates.encode(data.entryTemplates)).put("valueDateSettings", data.valueDateSettings.encode()).put("chequebooks", Chequebooks.encode(data.chequebooks)).put("showCategoryIcons", data.showCategoryIcons)
            .apply { data.statisticsPreferences?.let { StatisticsPreferencesCodec.validate(it, data.openings.indices); put("statisticsPreferences", StatisticsPreferencesCodec.encode(it)) } }
            .apply { data.accountProjectionDate?.let { require(OperationDates.parse(it) != null); put("accountProjectionDate", it) } }
            .put("csvImportState", CsvImportCodec.encode(data.csvImportState))
            .put("deferredForecasts", encodeRows(data.deferredForecasts))
            .put("archivedAccounts", JSONArray(data.archivedAccounts.sorted()))
            .put("accountCurrencies", JSONArray(data.accountCurrencies)).put("localRates", JSONObject(data.localRates))
            .put("referenceOptions", ReferenceCatalog.encode(data.referenceOptions))
            .put("categories", JSONArray(data.categories)).put("payments", JSONArray(data.payments))
            .put("openings", JSONArray(data.openings.map { it.toPlainString() })).put("draft", d ?: JSONObject.NULL)
            .toString().toByteArray(Charsets.UTF_8)
        require(result.size <= MAX_BYTES)
        decode(result) // never persist a state that this version cannot reopen
        return result
    }

    fun decode(bytes: ByteArray): LedgerData {
        require(bytes.size in 1..MAX_BYTES)
        val text = Charsets.UTF_8.newDecoder().onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
            .decode(java.nio.ByteBuffer.wrap(bytes)).toString()
        var quoted = false
        var escaped = false
        var depth = 0
        text.forEach { ch ->
            if (quoted) {
                if (escaped) escaped = false else if (ch == '\\') escaped = true else if (ch == '"') quoted = false
            } else when (ch) {
                '"' -> quoted = true
                '{', '[' -> { depth++; require(depth <= 32) }
                '}', ']' -> { depth--; require(depth >= 0) }
            }
        }
        require(!quoted && depth == 0)
        val root = JSONObject(text)
        val schema = root.getInt("schema")
        require(schema in 1..27)
        fun names(key: String): List<String> {
            val list = root.getJSONArray(key)
            require(list.length() in 1..500)
            return (0 until list.length()).map { i -> list.getString(i).also {
                require(it.isNotBlank() && it.length <= 60 && it == it.trim())
            } }.also { values -> require(values.map { it.lowercase(java.util.Locale.ROOT) }.distinct().size == values.size) }
        }
        val categories = names("categories")
        val payments = names("payments")
        val transferPayment = if (schema >= 4 && !root.isNull("transferPayment")) root.getString("transferPayment").also { require(it in payments) } else null
        val openingsJson = root.getJSONArray("openings")
        require(openingsJson.length() in 1..50)
        val currencyJson = if (schema >= 13) root.getJSONArray("accountCurrencies") else JSONArray()
        require(currencyJson.length() == 0 || currencyJson.length() == openingsJson.length())
        val currencies = (0 until currencyJson.length()).map { currencyJson.getString(it).also { code -> require(Fx.valid(code)) } }
        fun code(index: Int): String { require(index in 0 until openingsJson.length()); return currencies.getOrNull(index) ?: "EUR" }
        fun amount(text: String, currency: String = "EUR"): BigDecimal {
            require(Regex("-?[0-9]{1,12}([.][0-9]{1,3})?").matches(text))
            return text.toBigDecimal().also { require(Fx.validAmount(it, currency)) }.setScale(Fx.digits(currency))
        }
        val ratesJson = if (schema >= 13) root.getJSONObject("localRates") else JSONObject()
        require(ratesJson.length() <= 300)
        val rates = ratesJson.keys().asSequence().associateWith { key -> ratesJson.getString(key).also {
            require(Fx.valid(key) && key != "EUR" && Fx.rate(it, java.util.Locale.US) != null)
        } }
        val openings = (0 until openingsJson.length()).map { amount(openingsJson.getString(it), code(it)) }
        val accountNames = if (schema == 1 || (schema >= 3 && root.getJSONArray("accountNames").length() == 0)) {
            require(openings.size == 2)
            emptyList()
        } else names("accountNames").also { require(it.size == openings.size) }
        val archivedJson = if (schema >= 14) root.getJSONArray("archivedAccounts") else JSONArray()
        require(archivedJson.length() <= openings.size)
        val archivedList = (0 until archivedJson.length()).map { archivedJson.getInt(it).also { index -> require(index in openings.indices) } }
        require(archivedList.distinct().size == archivedList.size)
        val archived = archivedList.toSet()
        val liveEntries = root.getJSONArray("transactions")
        val deferredEntries = if (schema >= 16) root.getJSONArray("deferredForecasts") else JSONArray()
        val entries = JSONArray()
        (0 until liveEntries.length()).forEach { entries.put(liveEntries.getJSONObject(it)) }
        (0 until deferredEntries.length()).forEach { entries.put(deferredEntries.getJSONObject(it)) }
        require(entries.length() <= LedgerLimits.MAX_TRANSACTIONS)
        val parsedRows = (0 until entries.length()).map { i ->
            val t = entries.getJSONObject(i)
            DemoTransaction(t.getLong("id"), t.getInt("account"), t.getString("description"),
                amount(t.getString("amount"), code(t.getInt("account"))), t.getString("category"), t.getString("payment"),
                t.getString("date"), t.getBoolean("cleared"),
                if (t.isNull("peerId")) null else t.getLong("peerId"),
                if (t.isNull("seriesId")) null else t.getString("seriesId"),
                if (t.isNull("occurrence")) null else t.getInt("occurrence"),
                if (schema >= 6) t.getBoolean("amountConfirmed") else
                    (t.isNull("seriesId") || t.optInt("occurrence") == 0 || t.getBoolean("cleared")),
                if (schema >= 9) t.getBoolean("readyToConfirm") else false,
                exchangeAmount = if (schema >= 13 && !t.isNull("exchangeAmount")) t.getString("exchangeAmount").toBigDecimal().also { require(it.precision() <= 16 && it.scale() in 0..3) } else null,
                originalCurrency = if (schema >= 13 && !t.isNull("originalCurrency")) t.getString("originalCurrency").also { require(Fx.valid(it)) } else null,
                originalAmount = if (schema >= 13 && !t.isNull("originalAmount")) amount(t.getString("originalAmount"), t.getString("originalCurrency")) else null,
                fxRate = if (schema >= 13 && !t.isNull("fxRate")) requireNotNull(Fx.rate(t.getString("fxRate"), java.util.Locale.US)) else null,
                splits = if (schema >= 15) Splits.decode(t.optJSONArray("splits")) else emptyList(),
                bank = if (schema >= 18 && t.has("bank")) BankDetails.decode(t.optJSONObject("bank")) else BankDetails(), merchant = if (schema >= 19) t.optString("merchant") else "",
                marked = if (schema >= 24 && t.has("marked")) requireNotNull(t.opt("marked") as? Boolean) else false).also {
                require(!t.has("marked") || schema >= 24)
                require(it.id > 0 && it.id < Long.MAX_VALUE && it.account in openings.indices)
                require(it.merchant.length <= 100)
                require(it.description.isNotBlank() && it.description.length <= 100 && it.date.length <= 80)
                require(it.category in categories && it.payment in payments)
                require(Splits.valid(it.splits, it.amount, code(it.account), categories) && (it.peerId == null || it.splits.isEmpty()))
            }
        }
        val legacyById = parsedRows.associateBy { it.id }
        val rows = if (schema < 6) parsedRows.map { row ->
            if (row.seriesId != null && row.peerId != null) row.copy(amountConfirmed = row.amountConfirmed || legacyById[row.peerId]?.amountConfirmed == true)
            else row
        } else parsedRows
        require(rows.map { it.id }.distinct().size == rows.size)
        val byId = rows.associateBy { it.id }
        rows.forEach { row ->
            row.peerId?.let { id ->
                require(schema >= 3)
                if (transferPayment != null) require(row.payment == transferPayment)
                val peer = requireNotNull(byId[id])
                require(peer.id != row.id && peer.peerId == row.id && peer.account != row.account)
                require(row.amount.signum() != 0 && peer.amount.signum() == -row.amount.signum())
                if (code(row.account) == code(peer.account)) {
                    require(row.amount.add(peer.amount).signum() == 0 && row.exchangeAmount == null && peer.exchangeAmount == null)
                } else require(schema >= 13 && row.exchangeAmount == peer.amount && peer.exchangeAmount == row.amount)
                if (schema >= 18) require(row.bank.time == peer.bank.time)
                if (schema >= 19) require(row.merchant == peer.merchant)
                require(row.marked == peer.marked)
                require(row.date == peer.date && row.description == peer.description &&
                    row.category == peer.category && row.payment == peer.payment &&
                    row.seriesId == peer.seriesId && row.occurrence == peer.occurrence && row.amountConfirmed == peer.amountConfirmed && row.readyToConfirm == peer.readyToConfirm)
            }
        }
        rows.forEach { row ->
            if (row.peerId == null) require(row.exchangeAmount == null)
            if (row.originalCurrency == null) require(row.originalAmount == null && row.fxRate == null)
            else {
                require(row.peerId == null && row.originalCurrency != code(row.account))
                val original = requireNotNull(row.originalAmount); val rate = requireNotNull(row.fxRate)
                require(original.signum() == row.amount.signum() && Fx.convert(original, rate, code(row.account)) == row.amount)
            }
        }
        val d = root.optJSONObject("draft")?.let {
            EntryDraft(it.getInt("account"), it.getBoolean("income"), it.getString("amount"),
                it.getString("description"), it.getString("category"), it.getString("payment"),
                addingCategory = it.optBoolean("addingCategory"), addingPayment = it.optBoolean("addingPayment"),
                newCategory = it.optString("newCategory"), newPayment = it.optString("newPayment"),
                editingId = if (it.isNull("editingId")) null else it.getLong("editingId"),
                date = it.optString("date"),
                transferTarget = if (it.isNull("transferTarget")) null else it.getInt("transferTarget"),
                repeatFrequency = RepeatFrequency.valueOf(it.optString("repeatFrequency", "NONE")),
                repeatUntil = it.optString("repeatUntil"), repeatCount = it.optString("repeatCount"),
                applyToSeries = it.optBoolean("applyToSeries"),
                inputCurrency = if (schema >= 13) it.optString("inputCurrency") else "",
                fxRate = if (schema >= 13) it.optString("fxRate") else "",
                splits = if (schema >= 15) Splits.decodeDraft(it.optJSONArray("splits")) else emptyList(),
                bank = if (schema >= 18 && it.has("bank")) BankDetails.decode(it.optJSONObject("bank"), draft = true) else BankDetails(), merchant = if (schema >= 19) it.optString("merchant") else "", merchantEdited = schema >= 19 && it.optBoolean("merchantEdited")).also { draft ->
                require((draft.inputCurrency.isBlank() || Fx.valid(draft.inputCurrency)) && draft.fxRate.length <= 48)
                require(draft.merchant.length <= 100)
                require(draft.account in openings.indices && draft.amount.length <= 30 && draft.description.length <= 100)
                require((draft.category.isEmpty() || draft.category in categories) && (draft.payment.isEmpty() || draft.payment in payments))
                require(draft.editingId == null || rows.any { row -> row.id == draft.editingId })
                draft.transferTarget?.let { target ->
                    require(schema >= 3 && target in openings.indices && target != draft.account)
                    if (transferPayment != null) require(draft.payment == transferPayment)
                }
                draft.editingId?.let { id ->
                    val edited = requireNotNull(byId[id])
                    if (edited.peerId != null) require(draft.transferTarget != null)
                    if (edited.peerId != null) require(draft.account == edited.account &&
                        draft.transferTarget == byId[edited.peerId]?.account && draft.income == (edited.amount.signum() > 0))
                }
                require(draft.date.isEmpty() || OperationDates.parse(draft.date) != null)
                require(draft.repeatUntil.length <= 10 && draft.repeatCount.length <= 5)
                require(draft.newCategory.length <= 60 && draft.newPayment.length <= 60)
                require(draft.splits.size <= Splits.MAX_LINES && draft.splits.all { line ->
                    (line.category.isEmpty() || line.category in categories) && line.description.length <= 100 && line.amount.length <= 30
                })
            }
        }
        val rulesJson = if (schema >= 5) root.getJSONArray("rules") else JSONArray()
        require(rulesJson.length() <= 500)
        val rules = (0 until rulesJson.length()).map {
            val j = rulesJson.getJSONObject(it)
            val rule = RecurrenceCodec.decode(j)
            if (schema < 6) rule.copy(confirmedThrough = rows.filter { row -> row.seriesId == rule.id && row.amountConfirmed }
                .maxOfOrNull { row -> requireNotNull(row.occurrence) } ?: 0) else rule
        }
        val result = LedgerData(rows.take(liveEntries.length()), categories, payments, openings, d, accountNames, transferPayment, rules,
            if (schema >= 8) Anticipation.valueOf(root.getString("anticipation")) else Anticipation.DUE,
            if (schema >= 10) TransactionOrder.valueOf(root.getString("transactionOrder")) else TransactionOrder.ORIGINAL,
            if (schema >= 11) root.getInt("dateMigrationVersion").also { require(it == 1 || (schema >= 12 && it == 0)) } else 0,
            if (schema >= 12) ReferenceCatalog.decode(root.getJSONObject("referenceOptions"), categories, payments, openings.indices, transferPayment, includeIcons = schema >= 17) else emptyMap(), currencies, rates, archived, rows.drop(liveEntries.length()),
            showCategoryIcons = if (schema >= 17) root.getBoolean("showCategoryIcons") else true,
            chequebooks = if (schema >= 20) Chequebooks.decode(root.getJSONArray("chequebooks")) else emptyList(),
            valueDateSettings = if (schema >= 21) ValueDateSettings.decode(root.getJSONObject("valueDateSettings"), payments) else ValueDateSettings(),
            entryTemplates = if (schema >= 22) EntryTemplates.decode(root.getJSONArray("entryTemplates"), openings.indices, categories, payments, transferPayment) else emptyList(),
            alertSettings = if (schema >= 23) AlertSettings.decode(root.getJSONObject("alertSettings"), openings.indices, ::code) else AlertSettings(),
            statisticsPreferences = if (schema == 25 || (schema >= 26 && root.has("statisticsPreferences")))
                StatisticsPreferencesCodec.decode(root.getJSONObject("statisticsPreferences"), openings.indices) else null,
            accountProjectionDate = if (schema >= 26 && root.has("accountProjectionDate"))
                requireNotNull(root.get("accountProjectionDate") as? String).also { require(OperationDates.parse(it) != null) } else null,
            csvImportState = if (schema >= 27) CsvImportCodec.decode(root.getJSONObject("csvImportState"), openings.indices) else CsvImportState())
        require(result.rules.none { it.active && (it.account in archived || it.target in archived) })
        require(result.draft == null || (result.draft.account !in archived && result.draft.transferTarget !in archived))
        val liveIds = result.transactions.map { it.id }.toSet()
        require(rows.all { it.peerId == null || ((it.id in liveIds) == (it.peerId in liveIds)) })
        require(rows.filter { it.seriesId != null }.groupBy { it.seriesId to it.occurrence }.values.all { group ->
            group.all { it.id in liveIds } || group.none { it.id in liveIds }
        })
        require(result.deferredForecasts.all { it.seriesId != null && !it.amountConfirmed && !it.cleared && !it.readyToConfirm && OperationDates.parse(it.date) != null })
        require(result.draft?.editingId == null || result.transactions.any { it.id == result.draft.editingId })
        result.valueDateSettings.validate(payments)
        Chequebooks.validate(result)
        RecurrenceCodec.validate(result.copy(transactions = rows), schema)
        val normalized = Pointing.confirmCleared(normalizeArchivedTransferTemplates(result))
        RecurrenceCodec.validate(normalized.copy(transactions = normalized.transactions + normalized.deferredForecasts), schema)
        return normalized
    }
}
