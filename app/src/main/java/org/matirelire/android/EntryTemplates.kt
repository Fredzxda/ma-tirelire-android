package org.matirelire.android

import java.time.LocalDate
import java.util.Locale
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject
import org.matirelire.android.domain.Money

/** Local, encrypted reusable input; amounts are canonical decimal strings, never locale text. */
internal data class EntryTemplate(val id: String, val name: String, val account: Int,
    val income: Boolean, val amount: String, val description: String, val category: String,
    val payment: String, val target: Int? = null, val currency: String = "", val rate: String = "",
    val merchant: String = "", val splits: List<SplitDraft> = emptyList(),
    val shortcut: String = "", val autoSave: Boolean = false)

internal data class TemplateUi(val open: Boolean = false, val saving: Boolean = false,
    val name: String = "", val shortcut: String = "", val autoSave: Boolean = false,
    val error: Boolean = false, val replaceId: String? = null, val deleteId: String? = null,
    val query: String = "") {
    fun startSaving() = copy(saving = true, name = name.ifBlank { query.trim().take(60) }, error = false, replaceId = null)
    fun shortcutProblem(templates: List<EntryTemplate>): TemplateShortcutProblem? {
        val code = shortcut.trim()
        if (code.length > 8 || code.any { !it.isLetterOrDigit() }) return TemplateShortcutProblem.FORMAT
        if (code.isNotEmpty() && templates.any { it.shortcut.equals(code, true) && !it.name.equals(name.trim(), true) })
            return TemplateShortcutProblem.DUPLICATE
        return null
    }
}
internal enum class TemplateShortcutProblem { FORMAT, DUPLICATE }

internal object EntryTemplates {
    const val MAX = 256
    fun encode(values: List<EntryTemplate>) = JSONArray(values.map { t ->
        JSONObject().put("id", t.id).put("name", t.name).put("account", t.account).put("income", t.income)
            .put("amount", t.amount).put("description", t.description).put("category", t.category)
            .put("payment", t.payment).put("target", t.target ?: JSONObject.NULL)
            .put("currency", t.currency).put("rate", t.rate).put("merchant", t.merchant)
            .put("splits", Splits.encodeDraft(t.splits)).put("shortcut", t.shortcut).put("autoSave", t.autoSave)
    })
    fun decode(json: JSONArray, accounts: IntRange, categories: List<String>, payments: List<String>, transfer: String?): List<EntryTemplate> {
        require(json.length() <= MAX)
        return (0 until json.length()).map { i ->
            val j = json.getJSONObject(i)
            EntryTemplate(j.getString("id"), j.getString("name"), j.getInt("account"), j.getBoolean("income"),
                j.getString("amount"), j.getString("description"), j.getString("category"), j.getString("payment"),
                if (j.isNull("target")) null else j.getInt("target"), j.getString("currency"), j.getString("rate"),
                j.getString("merchant"), Splits.decodeDraft(j.getJSONArray("splits")), j.getString("shortcut"), j.getBoolean("autoSave"))
                .also { t ->
                    require(UUID.fromString(t.id).toString() == t.id && t.account in accounts)
                    require(t.name.isNotBlank() && t.name == t.name.trim() && t.name.length <= 60)
                    require(t.description.length <= 100 && t.merchant.length <= 100)
                    require(t.category.isEmpty() || t.category in categories)
                    require(t.payment.isEmpty() || t.payment in payments)
                    fun decimal(s: String, max: Int) = s.isEmpty() || (s.length <= max && Regex("[0-9]+(\\.[0-9]+)?").matches(s) && s.toBigDecimal().signum() > 0)
                    require(decimal(t.amount, 30) && decimal(t.rate, 48))
                    require(t.currency.isEmpty() || Fx.valid(t.currency))
                    require(t.shortcut.length <= 8 && t.shortcut.all { it.isLetterOrDigit() })
                    require(t.target == null || (t.target in accounts && t.target != t.account && t.payment == transfer && t.merchant.isEmpty() && t.splits.isEmpty()))
                    require(t.splits.size <= Splits.MAX_LINES && t.splits.all { it.category in categories && it.description.length <= 100 && decimal(it.amount, 30) && it.amount.isNotEmpty() })
                    require(!t.autoSave || (t.amount.isNotEmpty() && t.description.isNotBlank() && t.payment.isNotEmpty() && (t.category.isNotEmpty() || t.target != null || t.splits.isNotEmpty())))
                }
        }.also { values ->
            require(values.map { it.id }.distinct().size == values.size)
            require(values.map { it.name.lowercase(Locale.ROOT) }.distinct().size == values.size)
            val codes = values.map { it.shortcut.lowercase(Locale.ROOT) }.filter { it.isNotEmpty() }
            require(codes.distinct().size == codes.size)
        }
    }
}

internal fun DemoViewModel.saveTemplate(locale: Locale, replaceId: String? = null): Boolean {
    val d = draft ?: return false
    val ui = templateUi
    val name = ui.name.trim()
    fun canonical(text: String, digits: Int): String? = if (text.isBlank()) "" else Money.parseAmount(text, locale, digits)?.toPlainString()
    if (d.inputCurrency.isNotEmpty() && !Fx.valid(d.inputCurrency)) return false
    val amount = canonical(d.amount, Fx.digits(d.inputCurrency.ifEmpty { currencyCode(d.account) }))
    val rate = if (d.fxRate.isBlank()) "" else Fx.rate(d.fxRate, locale)?.toPlainString()
    val splits = d.splits.map { line ->
        val value = canonical(line.amount, currencyDigits(d.account)) ?: return false
        line.copy(amount = value)
    }
    if (name.isEmpty() || name.length > 60 || amount == null || rate == null || d.addingCategory || d.addingPayment ||
        (replaceId == null && entryTemplates.size >= EntryTemplates.MAX) ||
        entryTemplates.any { it.id != replaceId && it.name.equals(name, true) }) return false
    val value = EntryTemplate(replaceId ?: UUID.randomUUID().toString(), name, d.account, d.income, amount,
        d.description, d.category, d.payment, d.transferTarget, d.inputCurrency, rate,
        if (d.transferTarget == null) d.merchant else "", splits, ui.shortcut.trim(), ui.autoSave)
    val next = entryTemplates.filterNot { it.id == replaceId } + value
    if (runCatching { EntryTemplates.decode(EntryTemplates.encode(next), openings.indices, categories, payments, transferPayment) }.isFailure) return false
    entryTemplates.clear(); entryTemplates.addAll(next)
    templateUi = TemplateUi(open = true)
    onChange?.invoke()
    return true
}

internal fun DemoViewModel.applyTemplate(id: String, locale: Locale, today: LocalDate = LocalDate.now()): Boolean {
    if (draft?.editingId != null) return false
    val t = entryTemplates.firstOrNull { it.id == id } ?: return false
    if (isArchived(t.account) || t.target?.let(::isArchived) == true) return false
    if ((t.category.isNotEmpty() && t.target == null && t.category !in referenceChoices(true, t.account, t.income)) ||
        (t.payment.isNotEmpty() && t.payment !in referenceChoices(false, t.account, t.income)) ||
        t.splits.any { it.category !in referenceChoices(true, t.account, t.income) }) return false
    val separator = java.text.DecimalFormatSymbols.getInstance(locale).decimalSeparator
    fun localized(value: String) = value.replace('.', separator)
    val next = EntryDraft(t.account, income = t.income, amount = localized(t.amount), description = t.description,
        category = t.category, payment = t.payment, transferTarget = t.target, date = today.toString(),
        inputCurrency = t.currency, fxRate = localized(t.rate), merchant = t.merchant, merchantEdited = t.merchant.isNotEmpty(),
        splits = t.splits.map { it.copy(amount = localized(it.amount)) })
    setTemplateDraft(Chequebooks.propose(next, chequebooks, transactions + deferredForecasts))
    templateUi = TemplateUi()
    if (t.autoSave) saveEntry(locale, today.toString(), today = today)
    return true
}
