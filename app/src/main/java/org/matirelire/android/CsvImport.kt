package org.matirelire.android

import java.math.BigDecimal
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.security.MessageDigest
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import org.json.JSONArray
import org.json.JSONObject

internal data class CsvImportProfile(
    val name: String = "CSV", val separator: String = ";", val encoding: String = "UTF-8",
    val decimal: String = ",", val datePattern: String = "dd/MM/uuuu",
    val header: Boolean = true, val date: Int = 0, val description: Int = 1,
    val amount: Int = 2, val debit: Int = -1, val credit: Int = -1,
    val valueDate: Int = -1, val reference: Int = -1,
) {
    fun validate() {
        require(name.isNotBlank() && name.length <= 60)
        require(separator in listOf(";", ",", "\t") && decimal in listOf(",", "."))
        require(encoding in listOf("UTF-8", "windows-1252", "ISO-8859-1"))
        require(datePattern in listOf("dd/MM/uuuu", "MM/dd/uuuu", "uuuu-MM-dd", "dd.MM.uuuu"))
        require(date in 0..99 && description in 0..99)
        require(listOf(amount, debit, credit, valueDate, reference).all { it in -1..99 })
        require((amount >= 0 && debit == -1 && credit == -1) || (amount == -1 && debit >= 0 && credit >= 0))
        val selected = listOf(date, description, amount, debit, credit, valueDate, reference).filter { it >= 0 }
        require(selected.distinct().size == selected.size)
    }
}
internal data class CsvImportReceipt(val account: Int, val source: String, val key: String, val transactionId: Long?)
internal data class CsvImportState(val profiles: List<CsvImportProfile> = emptyList(), val receipts: List<CsvImportReceipt> = emptyList())
internal data class CsvImportLine(val index: Int, val date: LocalDate?, val description: String,
    val amount: BigDecimal?, val valueDate: String, val reference: String, val key: String,
    val error: Boolean, val outside: Boolean, val already: Boolean, val candidates: List<DemoTransaction>, val candidateCount: Int = candidates.size)
internal enum class CsvImportAction { ADD, IGNORE, ASSOCIATE }
internal data class CsvImportDecision(val action: CsvImportAction, val transactionId: Long? = null,
    val category: String = "", val payment: String = "")
internal data class CsvImportPlan(val before: LedgerData, val profile: CsvImportProfile, val account: Int,
    val source: String, val lines: List<CsvImportLine>, val start: LocalDate, val end: LocalDate?)
internal data class CsvImportResult(val data: LedgerData, val added: Int, val associated: Int, val ignored: Int, val rejected: Int, val outside: Int)

internal object CsvImport {
    const val MAX_BYTES = 4 * 1024 * 1024
    const val MAX_ROWS = 10000
    fun choices(data: LedgerData, account: Int, income: Boolean, category: Boolean): List<String> =
        (if (category) data.categories else data.payments).filter { name ->
            val options = data.referenceOptions[ReferenceCatalog.key(category, name)] ?: ReferenceOptions()
            (category || name != data.transferPayment) && !options.hidden &&
                (options.accounts.isEmpty() || account in options.accounts) &&
                (options.kind == ReferenceKind.ANY || (options.kind == ReferenceKind.INCOME) == income)
        }
    fun rows(bytes: ByteArray, profile: CsvImportProfile, checkActive: () -> Unit = {}): List<List<String>> {
        profile.validate(); require(bytes.size in 1..MAX_BYTES)
        val text = Charset.forName(profile.encoding).newDecoder().onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString().removePrefix("\uFEFF")
        val rows = mutableListOf<List<String>>(); val cells = mutableListOf<String>(); val cell = StringBuilder()
        var quoted = false; var endedQuote = false; var start = true; var i = 0
        fun endCell() { require(cell.length <= 4096); cells += cell.toString(); cell.setLength(0); start = true; endedQuote = false; require(cells.size <= 100) }
        fun endRow() { endCell(); if (cells.any { it.isNotBlank() }) rows += cells.toList(); cells.clear(); require(rows.size <= MAX_ROWS + 1) }
        while (i < text.length) {
            if (i % 1024 == 0) checkActive()
            val ch = text[i]
            if (quoted) {
                if (ch == '"') { if (i + 1 < text.length && text[i + 1] == '"') { cell.append('"'); i++ } else { quoted = false; endedQuote = true } }
                else cell.append(ch)
            } else when {
                ch == '"' -> { require(start && !endedQuote); quoted = true; start = false }
                ch == profile.separator[0] -> endCell()
                ch == '\r' || ch == '\n' -> { endRow(); if (ch == '\r' && i + 1 < text.length && text[i + 1] == '\n') i++ }
                else -> { require(!endedQuote); cell.append(ch); start = false }
            }
            require(cell.length <= 4096); i++
        }
        require(!quoted)
        if (cell.isNotEmpty() || cells.isNotEmpty() || endedQuote) endRow()
        require(rows.isNotEmpty())
        val width = rows.first().size; require(rows.all { it.size == width })
        return rows
    }
    private fun hash(text: String): String = MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }
    fun preview(bytes: ByteArray, profile: CsvImportProfile, before: LedgerData, account: Int,
        start: LocalDate, end: LocalDate? = null, checkActive: () -> Unit = {}): CsvImportPlan {
        require(account in before.openings.indices && account !in before.archivedAccounts && (end == null || end >= start))
        val rows = rows(bytes, profile, checkActive).let { if (profile.header) it.drop(1) else it }
        val currency = before.accountCurrencies.getOrNull(account) ?: "EUR"
        val formatter = DateTimeFormatter.ofPattern(profile.datePattern).withResolverStyle(ResolverStyle.STRICT)
        val source = profile.name
        val multiplicity = mutableMapOf<String, Int>()
        val references = mutableSetOf<String>()
        val fileKey = java.util.Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-256").digest(bytes))
        val receipts = before.csvImportState.receipts.filter { it.account == account && it.source == source }.map { it.key }.toHashSet()
        val candidateIndex = (before.transactions + before.deferredForecasts).filter { it.account == account }
            .mapNotNull { row -> OperationDates.parse(row.date)?.let { (row.amount.stripTrailingZeros().toPlainString() to it) to row } }
            .groupBy({ it.first }, { it.second })
        val lines = rows.mapIndexed { index, cells ->
            checkActive()
            fun at(column: Int) = if (column < 0) "" else cells.getOrNull(column)?.trim() ?: error("Column")
            var date: LocalDate? = null; var amount: BigDecimal? = null; var description = ""; var valueDate = ""; var reference = ""
            var error = runCatching {
                date = LocalDate.parse(at(profile.date), formatter)
                description = at(profile.description); require(description.isNotBlank() && description.length <= 100 && description.none { Character.isISOControl(it) })
                fun number(column: Int): BigDecimal {
                    val raw = at(column).replace("\u00a0", "").replace("\u202f", "").replace(" ", "")
                    if (raw.isEmpty() && profile.amount < 0) return BigDecimal.ZERO
                    val normalized = if (profile.decimal == ",") raw.replace(',', '.') else raw
                    require(Regex("[-+]?[0-9]{1,12}([.][0-9]{1,3})?").matches(normalized))
                    return normalized.toBigDecimal().also { require(Fx.validAmount(it, currency)) }.setScale(Fx.digits(currency))
                }
                amount = if (profile.amount >= 0) number(profile.amount) else {
                    val debit = number(profile.debit); val credit = number(profile.credit)
                    require(debit.signum() >= 0 && credit.signum() >= 0 && (debit.signum() == 0 || credit.signum() == 0))
                    credit.subtract(debit)
                }
                require(amount!!.signum() != 0)
                valueDate = at(profile.valueDate).takeIf { it.isNotEmpty() }?.let { LocalDate.parse(it, formatter).toString() } ?: ""
                reference = at(profile.reference); require(reference.length <= 200 && reference.none { Character.isISOControl(it) })
            }.isFailure
            if (reference.isNotEmpty() && !references.add(reference)) error = true
            val canonical = listOf(date.toString(), description, amount?.toPlainString(), valueDate, reference).joinToString("\u001f")
            val occurrence = multiplicity.getOrDefault(canonical, 0); multiplicity[canonical] = occurrence + 1
            val key = hash(if (reference.isNotEmpty()) "reference:$reference:$occurrence" else "$fileKey:$canonical:$occurrence")
            val outside = date?.let { it < start || (end != null && it > end) } ?: false
            val already = key in receipts
            val groups = if (error || outside || already) emptyList() else (-7L..7L).map { offset ->
                candidateIndex[requireNotNull(amount).stripTrailingZeros().toPlainString() to requireNotNull(date).plusDays(offset)] ?: emptyList()
            }
            val candidates = groups.asSequence().flatten().take(100).toList()
            CsvImportLine(index, date, description, amount, valueDate, reference, key, error, outside, already, candidates, groups.sumOf { it.size })
        }
        return CsvImportPlan(before, profile, account, source, lines, start, end)
    }
    /** Produces one replacement snapshot; persistence must store it before changing live state. */
    fun apply(plan: CsvImportPlan, current: LedgerData, decisions: Map<Int, CsvImportDecision>): CsvImportResult {
        require(current == plan.before) { "Stale preview" }
        val rows = current.transactions.toMutableList(); val receipts = current.csvImportState.receipts.toMutableList()
        val used = mutableSetOf<Long>(); var next = (current.transactions + current.deferredForecasts).maxOfOrNull { it.id } ?: 0L
        var added = 0; var associated = 0; var ignored = 0
        plan.lines.filter { !it.error && !it.outside && !it.already }.forEach { line ->
            val decision = requireNotNull(decisions[line.index])
            val id = when (decision.action) {
                CsvImportAction.ADD -> {
                    val income = requireNotNull(line.amount).signum() > 0
                    require(decision.category in choices(current, plan.account, income, true))
                    require(decision.payment in choices(current, plan.account, income, false))
                    require(++next in 1 until Long.MAX_VALUE)
                    rows += DemoTransaction(next, plan.account, line.description, requireNotNull(line.amount),
                        decision.category, decision.payment,
                        requireNotNull(line.date).toString(), false, bank = BankDetails(valueDate = line.valueDate))
                    added++; next
                }
                CsvImportAction.ASSOCIATE -> {
                    val candidate = requireNotNull(line.candidates.find { it.id == decision.transactionId })
                    require(used.add(candidate.id)); associated++; candidate.id
                }
                CsvImportAction.IGNORE -> { ignored++; null }
            }
            receipts += CsvImportReceipt(plan.account, plan.source, line.key, id)
        }
        require(rows.size + current.deferredForecasts.size <= LedgerLimits.MAX_TRANSACTIONS && receipts.size <= 50000)
        val profiles = current.csvImportState.profiles.filter { it.name != plan.profile.name } + plan.profile
        require(profiles.size <= 50)
        val result = current.copy(transactions = rows, csvImportState = CsvImportState(profiles, receipts))
        return CsvImportResult(result, added, associated, ignored + plan.lines.count { it.already },
            plan.lines.count { it.error }, plan.lines.count { it.outside })
    }
}

internal object CsvImportCodec {
    fun encode(state: CsvImportState): JSONObject = JSONObject()
        .put("profiles", JSONArray(state.profiles.map { p -> JSONObject().put("name", p.name).put("separator", p.separator)
            .put("encoding", p.encoding).put("decimal", p.decimal).put("datePattern", p.datePattern).put("header", p.header)
            .put("date", p.date).put("description", p.description).put("amount", p.amount).put("debit", p.debit)
            .put("credit", p.credit).put("valueDate", p.valueDate).put("reference", p.reference) }))
        .put("receipts", JSONArray(state.receipts.map { JSONObject().put("account", it.account).put("source", it.source)
            .put("key", it.key).put("id", it.transactionId ?: JSONObject.NULL) }))
    fun decode(json: JSONObject, accounts: IntRange): CsvImportState {
        val profiles = json.getJSONArray("profiles"); val receipts = json.getJSONArray("receipts")
        require(profiles.length() <= 50 && receipts.length() <= 50000)
        return CsvImportState((0 until profiles.length()).map { i -> profiles.getJSONObject(i).let { p ->
            CsvImportProfile(p.getString("name"), p.getString("separator"), p.getString("encoding"), p.getString("decimal"),
                p.getString("datePattern"), p.getBoolean("header"), p.getInt("date"), p.getInt("description"),
                p.getInt("amount"), p.getInt("debit"), p.getInt("credit"), p.getInt("valueDate"), p.getInt("reference")).also { it.validate() }
        } }.also { require(it.map { p -> p.name }.distinct().size == it.size) },
        (0 until receipts.length()).map { i -> receipts.getJSONObject(i).let { r ->
            CsvImportReceipt(r.getInt("account"), r.getString("source"), r.getString("key"), if (r.isNull("id")) null else r.getLong("id")).also {
                require(it.account in accounts && it.source.isNotBlank() && it.source.length <= 60 && Regex("[a-f0-9]{64}").matches(it.key))
                require(it.transactionId == null || it.transactionId > 0)
            }
        } }.also { require(it.distinctBy { r -> Triple(r.account, r.source, r.key) }.size == it.size) })
    }
}
