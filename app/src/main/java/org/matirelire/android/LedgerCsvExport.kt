package org.matirelire.android

import java.math.BigDecimal
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** Read-only documentary exports: the caller supplies the visible operations or a valid report. */
internal object LedgerCsvExport {
    private class Csv(private val locale: Locale) {
        private val output = StringBuilder("\uFEFF")
        private val french = locale.language == "fr"
        fun label(fr: String, en: String) = if (french) fr else en
        fun date(value: String): String = OperationDates.parse(value)?.format(
            DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT).withLocale(locale)) ?: value
        fun number(value: BigDecimal): String = NumberFormat.getNumberInstance(locale).apply {
            isGroupingUsed = false
            minimumFractionDigits = value.scale().coerceAtLeast(0)
            maximumFractionDigits = value.scale().coerceAtLeast(0)
        }.format(value)
        // Quoting alone does not stop spreadsheet formulas. Only typed numbers bypass this guard.
        private fun quote(value: String, numeric: Boolean = false): String {
            val first = value.dropWhile { it.isWhitespace() || it == '\uFEFF' }.firstOrNull()
            val guarded = if (!numeric && (first in listOf('=', '+', '-', '@') ||
                value.firstOrNull()?.let { Character.isISOControl(it) } == true)) "'$value" else value
            return "\"" + guarded.replace("\"", "\"\"") + "\""
        }
        fun row(vararg values: String) { output.append(values.joinToString(";") { quote(it) }).append("\r\n") }
        fun mixed(values: List<String>, numeric: Set<Int>) {
            output.append(values.mapIndexed { index, value -> quote(value, index in numeric) }.joinToString(";")).append("\r\n")
        }
        fun bytes() = output.toString().toByteArray(Charsets.UTF_8)
    }

    fun operations(data: LedgerData, rows: List<DemoTransaction>, locale: Locale,
        today: java.time.LocalDate = java.time.LocalDate.now()): ByteArray {
        val csv = Csv(locale)
        with(csv) {
            row(label("Compte", "Account"), label("Date", "Date"), label("Description", "Description"),
                label("Tiers", "Party"), label("Catégorie", "Category"), label("Moyen", "Payment"),
                label("Montant", "Amount"), label("Devise", "Currency"), label("Pointée", "Cleared"),
                label("État", "State"), label("Date de valeur", "Value date"), label("Chèque", "Cheque"),
                label("Ventilation", "Splits"), label("Montant original", "Original amount"),
                label("Devise originale", "Original currency"), label("Virement lié", "Linked transfer"),
                label("Identifiant", "Identifier"))
            rows.forEach { entry ->
                val state = when (RecurringState.of(entry, today)) {
                    null -> ""
                    RecurringState.CONFIRMED -> label("Confirmée", "Confirmed")
                    RecurringState.PENDING -> label("À confirmer", "To confirm")
                    RecurringState.FORECAST -> label("Prévision", "Forecast")
                }
                mixed(listOf(data.accountNames.getOrNull(entry.account) ?: (entry.account + 1).toString(),
                    date(entry.date), entry.description, entry.merchant, Splits.categorySummary(entry), entry.payment,
                    number(entry.amount), data.accountCurrencies.getOrNull(entry.account) ?: "EUR",
                    if (entry.cleared) label("Oui", "Yes") else label("Non", "No"), state,
                    date(entry.bank.valueDate), entry.bank.chequeNumber,
                    entry.splits.joinToString(" | ") { "${it.category}: ${number(it.amount)} (${it.description})" },
                    entry.originalAmount?.let(::number).orEmpty(), entry.originalCurrency.orEmpty(),
                    entry.peerId?.toString().orEmpty(), entry.id.toString()), setOf(6, 13, 15, 16))
            }
        }
        return csv.bytes()
    }

    fun statistics(data: LedgerData, result: StatisticsResult, preferences: StatisticsPreferences,
        locale: Locale): ByteArray {
        require(result.issue == null) { "Cannot export an unavailable report" }
        val csv = Csv(locale)
        with(csv) {
            row(label("Du", "From"), date(preferences.from), label("Au", "Until"), date(preferences.until))
            row(label("Groupe", "Group"), label("Revenus", "Income"), label("Dépenses", "Expenses"),
                label("Net", "Net"), label("Devise", "Currency"))
            // Export disjoint aggregate buckets, never the expandable presentation tree and its subtotals.
            result.rows.forEach { entry ->
                val name = when (preferences.group) {
                    StatisticsGroup.ACCOUNT -> entry.key.toIntOrNull()?.let { data.accountNames.getOrNull(it) } ?: entry.label
                    StatisticsGroup.PERIOD -> date(entry.key)
                    else -> entry.label
                }
                mixed(listOf(name, number(entry.income), number(entry.expense), number(entry.income - entry.expense),
                    result.currency), setOf(1, 2, 3))
            }
            mixed(listOf(label("Total", "Total"), number(result.income), number(result.expense),
                number(result.income - result.expense), result.currency), setOf(1, 2, 3))
        }
        return csv.bytes()
    }
}
