package org.matirelire.android

import java.math.BigDecimal
import java.util.Locale
import org.junit.Assert.*
import org.junit.Test

class LedgerCsvExportTest {
    private fun entry() = DemoTransaction(1, 0, "Courses", BigDecimal("-12.345"),
        "Alimentation", "Carte", "2026-12-28")
    private fun data(rows: List<DemoTransaction> = listOf(entry())) = LedgerData(
        rows, listOf("Alimentation"), listOf("Carte"), listOf(BigDecimal.ZERO), null,
        accountNames = listOf("Compte"), accountCurrencies = listOf("KWD"))
    private fun parse(bytes: ByteArray): List<List<String>> {
        val text = bytes.toString(Charsets.UTF_8)
        assertTrue(text.startsWith("\uFEFF"))
        assertTrue(text.endsWith("\r\n"))
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val cell = StringBuilder()
        var quoted = false
        var i = 1
        while (i < text.length) {
            val c = text[i]
            when {
                c == '"' && quoted && text.getOrNull(i + 1) == '"' -> { cell.append('"'); i++ }
                c == '"' -> quoted = !quoted
                c == ';' && !quoted -> { row.add(cell.toString()); cell.setLength(0) }
                c == '\r' && !quoted && text.getOrNull(i + 1) == '\n' -> {
                    row.add(cell.toString()); cell.setLength(0); rows.add(row); row = mutableListOf(); i++
                }
                else -> cell.append(c)
            }
            i++
        }
        assertFalse(quoted)
        return rows
    }

    @Test fun frenchNumbersDatesCurrencyAndBom() {
        val table = parse(LedgerCsvExport.operations(data(), listOf(entry()), Locale.FRANCE))
        assertEquals("Compte", table[0][0])
        assertEquals("28/12/2026", table[1][1])
        assertEquals("-12,345", table[1][6])
        assertEquals("KWD", table[1][7])
        assertEquals("Non", table[1][8])
    }

    @Test fun usNumbersAndDatesAreLocalizedWithoutGroupingOrRounding() {
        val row = entry().copy(amount = BigDecimal("1234567.8900"))
        val table = parse(LedgerCsvExport.operations(data(), listOf(row), Locale.US))
        assertEquals("Account", table[0][0])
        assertEquals("12/28/26", table[1][1])
        assertEquals("1234567.8900", table[1][6])
    }

    @Test fun quotesSeparatorsAndMultilineTextRoundTrip() {
        val row = entry().copy(description = "Courses;\"marché\"\r\nSuite")
        val table = parse(LedgerCsvExport.operations(data(), listOf(row), Locale.FRANCE))
        assertEquals(2, table.size)
        assertEquals(row.description, table[1][2])
    }

    @Test fun spreadsheetFormulaTextIsNeutralizedButNegativeAmountsAreNumeric() {
        listOf("=SUM(1)", "+cmd", "-2+3", "@SUM(1)", "  =1", "\t=1", "\r=1", "\uFEFF=1").forEach { value ->
            val row = entry().copy(description = value, merchant = value, category = value, payment = value,
                bank = BankDetails(chequeNumber = value))
            val d = data().copy(accountNames = listOf(value))
            val exported = parse(LedgerCsvExport.operations(d, listOf(row), Locale.US))[1]
            listOf(0, 2, 3, 4, 5, 11).forEach { assertEquals("'$value", exported[it]) }
            assertEquals("-12.345", exported[6])
        }
    }

    @Test fun operationsRetainSuppliedForecastsTransfersAndOrder() {
        val rows = listOf(entry().copy(id = 9, peerId = 10, seriesId = "series", amountConfirmed = false),
            entry().copy(id = 10, peerId = 9, cleared = true, amount = BigDecimal("12.345")))
        val table = parse(LedgerCsvExport.operations(data(), rows, Locale.US, java.time.LocalDate.of(2026, 12, 1)))
        assertEquals(3, table.size)
        assertEquals("Forecast", table[1][9])
        assertEquals("10", table[1][15])
        assertEquals("9", table[1][16])
        assertEquals("Yes", table[2][8])
    }

    @Test fun recurringStatesMatchDateAndExplicitConfirmation() {
        val today = java.time.LocalDate.of(2026, 12, 28)
        val pending = entry().copy(seriesId = "series", amountConfirmed = false)
        val rows = listOf(pending, pending.copy(date = "2026-12-29"),
            pending.copy(date = "2026-12-29", readyToConfirm = true), pending.copy(amountConfirmed = true))
        val table = parse(LedgerCsvExport.operations(data(), rows, Locale.FRANCE, today))
        assertEquals(listOf("À confirmer", "Prévision", "À confirmer", "Confirmée"),
            table.drop(1).map { it[9] })
    }

    @Test fun splitsAndOriginalAmountsRetainPrecisionAndInvalidDateRemainsVisible() {
        val row = entry().copy(date = "legacy date", originalAmount = BigDecimal("10.1234"), originalCurrency = "USD",
            splits = listOf(OperationSplit("A", "first", BigDecimal("10.000")), OperationSplit("B", "", BigDecimal("2.345"))))
        val table = parse(LedgerCsvExport.operations(data(), listOf(row), Locale.FRANCE))[1]
        assertEquals("legacy date", table[1])
        assertEquals("A + B", table[4])
        assertEquals("A: 10,000 (first) | B: 2,345 ()", table[12])
        assertEquals("10,1234", table[13])
        assertEquals("USD", table[14])
    }

    @Test fun statisticsExportDisjointBucketsAndTotalRatherThanHierarchySubtotals() {
        val result = StatisticsResult("EUR", BigDecimal("100.00"), BigDecimal("40.00"), listOf(
            StatisticsRow("A", BigDecimal("100.00"), BigDecimal("10.00"), "Parent › A"),
            StatisticsRow("B", BigDecimal.ZERO, BigDecimal("30.00"), "Parent › B")))
        val table = parse(LedgerCsvExport.statistics(data(), result,
            StatisticsPreferences(from = "2026-12-01", until = "2026-12-31"), Locale.FRANCE))
        assertEquals(5, table.size)
        assertEquals("01/12/2026", table[0][1])
        assertEquals("Parent › A", table[2][0])
        assertEquals(listOf("Total", "100,00", "40,00", "60,00", "EUR"), table.last())
    }

    @Test fun statisticsAccountNamesAndPeriodLabelsAreHumanReadable() {
        val result = StatisticsResult("KWD", rows = listOf(StatisticsRow("0", BigDecimal.ZERO, BigDecimal.ZERO)))
        val account = parse(LedgerCsvExport.statistics(data(), result,
            StatisticsPreferences(group = StatisticsGroup.ACCOUNT), Locale.US))
        assertEquals("Compte", account[2][0])
        val period = parse(LedgerCsvExport.statistics(data(), result.copy(rows = listOf(
            StatisticsRow("2026-12-28", BigDecimal.ZERO, BigDecimal.ZERO))),
            StatisticsPreferences(group = StatisticsGroup.PERIOD), Locale.FRANCE))
        assertEquals("28/12/2026", period[2][0])
    }

    @Test(expected = IllegalArgumentException::class)
    fun unavailableStatisticsCannotBeExportedAsZeroes() {
        LedgerCsvExport.statistics(data(), StatisticsResult("EUR", issue = StatisticsIssue.MISSING_RATE),
            StatisticsPreferences(), Locale.FRANCE)
    }
}
