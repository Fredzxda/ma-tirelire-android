package org.matirelire.android

import java.math.BigDecimal
import java.time.LocalDate
import java.util.concurrent.CancellationException
import org.junit.Assert.*
import org.junit.Test

class StatisticsTest {
    @Test fun netPieUsesAbsoluteAreasButPreservesSignedAmounts() {
        val positive = StatisticsDisplayRow("a", "A", BigDecimal("70"), BigDecimal("10"))
        val negative = StatisticsDisplayRow("b", "B", BigDecimal("10"), BigDecimal("50"))
        val zero = StatisticsDisplayRow("c", "C", BigDecimal("20"), BigDecimal("20"))
        val rows = listOf(positive, negative, zero)
        assertEquals(listOf(BigDecimal("60"), BigDecimal("40"), BigDecimal.ZERO),
            rows.map { it.pieMagnitude(StatisticsMetric.NET) })
        assertEquals(BigDecimal("100"), rows.fold(BigDecimal.ZERO) { sum, row -> sum + row.pieMagnitude(StatisticsMetric.NET) })
        assertEquals(BigDecimal("20"), rows.fold(BigDecimal.ZERO) { sum, row -> sum + row.net })
        assertEquals(BigDecimal("-40"), negative.metricValue(StatisticsMetric.NET))
        assertEquals(BigDecimal("50"), negative.pieMagnitude(StatisticsMetric.EXPENSE))
        assertEquals(BigDecimal("10"), negative.pieMagnitude(StatisticsMetric.INCOME))
    }

    @Test fun expenseBarsAreNegativeWithoutChangingReportedAmounts() {
        val row = StatisticsDisplayRow("food", "Food", BigDecimal("30.00"), BigDecimal("50.00"))
        assertEquals(BigDecimal("-50.00"), row.barValue(StatisticsMetric.EXPENSE))
        assertEquals(BigDecimal("50.00"), row.metricValue(StatisticsMetric.EXPENSE))
        assertEquals(BigDecimal("30.00"), row.barValue(StatisticsMetric.INCOME))
        assertEquals(BigDecimal("-20.00"), row.barValue(StatisticsMetric.NET))
        val positive = row.copy(income = BigDecimal("70.00"))
        assertEquals(BigDecimal("20.00"), positive.barValue(StatisticsMetric.NET))
    }

    private fun row(id: Long = 1, amount: String = "-10.00", date: String = "2026-12-15", account: Int = 0) =
        DemoTransaction(id, account, "Synthetic", amount.toBigDecimal(), "Food", "Card", date)
    private fun data(rows: List<DemoTransaction> = emptyList()) = LedgerData(rows, listOf("Food", "Groceries", "Salary"),
        listOf("Card", "Cash", "Transfer"), listOf(BigDecimal.ZERO, BigDecimal.ZERO), null,
        accountNames = listOf("Current", "Savings"), transferPayment = "Transfer",
        referenceOptions = mapOf(ReferenceCatalog.key(true, "Groceries") to ReferenceOptions(parent = "Food")))
    private fun preferences() = StatisticsPreferences(setOf(0), "2026-12-01", "2026-12-31")
    private fun calculate(data: LedgerData, p: StatisticsPreferences = preferences()) =
        Statistics.calculate(data, data.transactions, p)
    private fun amount(expected: String, actual: BigDecimal) { assertEquals(0, expected.toBigDecimal().compareTo(actual)) }

    @Test fun categoriesUseSplitSharesAndHierarchyExactlyOnce() {
        val split = row().copy(splits = listOf(OperationSplit("Groceries", "", "7.00".toBigDecimal()),
            OperationSplit("Salary", "", "3.00".toBigDecimal())))
        val data = data(listOf(split, row(2, "50")))
        val result = calculate(data)
        assertNull(result.issue)
        amount("10", result.expense); amount("50", result.income)
        assertEquals(listOf("Food", "Groceries", "Salary"), result.rows.map { it.key })
        assertEquals(listOf("Food", "Food › Groceries", "Salary"), result.rows.map { it.label })
        amount("7", result.rows[1].expense)
        val root = calculate(data, preferences().copy(categoryDepth = 1))
        assertEquals(listOf("Food", "Salary"), root.rows.map { it.key })
        amount("7", root.rows[0].expense)
        for (group in StatisticsGroup.entries.filter { it != StatisticsGroup.CATEGORY }) {
            val resultByGroup = calculate(data, preferences().copy(group = group))
            amount("10", resultByGroup.expense); amount("50", resultByGroup.income)
        }
    }

    @Test fun datesAreInclusiveAndValueDateFallsBackToOperationDate() {
        val data = data(listOf(row(1, "-1", "2026-12-01"), row(2, "-2", "2026-12-31"),
            row(3, "-4", "2027-01-01"), row(4, "-8", "2026-11-30").copy(bank = BankDetails(valueDate = "2026-12-10"))))
        amount("3", calculate(data).expense)
        amount("11", calculate(data, preferences().copy(valueDates = true)).expense)
        assertEquals(StatisticsIssue.UNDATED_TRANSACTION, calculate(data(listOf(row().copy(date = "??")))).issue)
    }

    @Test fun intervalsKeepMondayWeeksAndZeroPeriodsWithoutChangingTotals() {
        val data = data(listOf(row()))
        val result = calculate(data, preferences().copy(group = StatisticsGroup.PERIOD, interval = StatisticsInterval.WEEK,
            includeZeros = true))
        assertEquals(listOf("2026-11-30", "2026-12-07", "2026-12-14", "2026-12-21", "2026-12-28"), result.rows.map { it.key })
        amount("10", result.expense)
        val quarter = calculate(data, preferences().copy(group = StatisticsGroup.PERIOD, interval = StatisticsInterval.QUARTER))
        assertEquals("2026-10-01", quarter.rows.single().key)
    }

    @Test fun zeroCatalogsAndEmptyPartyAreRetained() {
        val data = data(listOf(row()))
        assertEquals(listOf("Food", "Groceries", "Salary"),
            calculate(data, preferences().copy(includeZeros = true)).rows.map { it.key })
        assertEquals(listOf("Card", "Cash", "Transfer"), calculate(data, preferences().copy(group = StatisticsGroup.PAYMENT, includeZeros = true)).rows.map { it.key })
        assertEquals("", calculate(data, preferences().copy(group = StatisticsGroup.PARTY)).rows.single().key)
        assertEquals(listOf("0", "1"), calculate(data, preferences().copy(accounts = setOf(0, 1),
            group = StatisticsGroup.ACCOUNT, includeZeros = true)).rows.map { it.key })
    }

    @Test fun currencySelectionMissingRateAndSplitRoundingAreConsistent() {
        val split = row(amount = "-0.03", account = 1).copy(splits = listOf(
            OperationSplit("Food", "", "0.01".toBigDecimal()), OperationSplit("Groceries", "", "0.02".toBigDecimal())))
        val data = data(listOf(split)).copy(accountCurrencies = listOf("EUR", "USD"), localRates = mapOf("USD" to "0.5"))
        val p = preferences().copy(accounts = setOf(0, 1))
        val result = calculate(data, p)
        assertEquals("EUR", result.currency); amount("0.02", result.expense)
        amount("0.02", calculate(data, p.copy(group = StatisticsGroup.PAYMENT)).expense)
        assertEquals("USD", calculate(data, p.copy(accounts = setOf(1))).currency)
        val missing = calculate(data.copy(localRates = emptyMap()), p)
        assertEquals(StatisticsIssue.MISSING_RATE, missing.issue)
        assertTrue(missing.rows.isEmpty()); amount("0", missing.expense)
    }

    @Test fun boundsAndCancellationNeverReturnPartialResults() {
        val data = data(listOf(row()))
        assertEquals(StatisticsIssue.INVALID_SELECTION, calculate(data, preferences().copy(accounts = emptySet())).issue)
        assertEquals(StatisticsIssue.INVALID_SELECTION, calculate(data, preferences().copy(accounts = setOf(2))).issue)
        assertEquals(StatisticsIssue.INVALID_PERIOD, calculate(data, preferences().copy(until = "2026-11-01")).issue)
        assertEquals(StatisticsIssue.TOO_MANY_INTERVALS, calculate(data, preferences().copy(from = "2000-01-01",
            group = StatisticsGroup.PERIOD, interval = StatisticsInterval.DAY)).issue)
        try {
            Statistics.calculate(data, data.transactions, preferences()) { throw CancellationException() }
            fail("Cancellation must propagate")
        } catch (_: CancellationException) { }
    }

    @Test fun literalPathSeparatorNeverMergesDifferentCategories() {
        val data = data(listOf(row(1, "-2").copy(category = "A › B"), row(2, "-3").copy(category = "B")))
            .copy(categories = listOf("A", "B", "A › B"),
                referenceOptions = mapOf(ReferenceCatalog.key(true, "B") to ReferenceOptions(parent = "A")))
        val result = calculate(data)
        assertEquals(listOf("A › B", "B"), result.rows.map { it.key })
        assertEquals(listOf("A › B", "A › B"), result.rows.map { it.label })
        amount("2", result.rows[0].expense); amount("3", result.rows[1].expense)
        val root = calculate(data, preferences().copy(categoryDepth = 1))
        assertEquals(listOf("A", "A › B"), root.rows.map { it.key })
        amount("3", root.rows[0].expense); amount("2", root.rows[1].expense)
    }

    @Test fun dailyIntervalsAccept3660DayDifferenceInclusively() {
        val from = LocalDate.of(2010, 1, 1)
        val p = preferences().copy(from = from.toString(), until = from.plusDays(3660).toString(),
            group = StatisticsGroup.PERIOD, interval = StatisticsInterval.DAY, includeZeros = true)
        val accepted = calculate(data(), p)
        assertNull(accepted.issue)
        assertEquals(3661, accepted.rows.size)
        assertEquals(StatisticsIssue.TOO_MANY_INTERVALS,
            calculate(data(), p.copy(until = from.plusDays(3661).toString())).issue)
    }

    @Test fun categoryShareAndExactFiltersStayConsistentAcrossAllGroups() {
        val split = row().copy(merchant = "Shop", marked = true, splits = listOf(
            OperationSplit("Groceries", "", "7.00".toBigDecimal()), OperationSplit("Salary", "", "3.00".toBigDecimal())))
        val data = data(listOf(split, row(2, "-100").copy(merchant = "shop", marked = true)))
        val p = preferences().copy(category = "Food", descendants = true, payment = "Card", party = "Shop", markedOnly = true)
        for (group in StatisticsGroup.entries) amount("7", calculate(data, p.copy(group = group)).expense)
        amount("0", calculate(data, p.copy(descendants = false)).expense)
        amount("0", calculate(data, p.copy(payment = "Cash")).expense)
        amount("0", calculate(data(listOf(split.copy(marked = false))), p).expense)
        val fx = data(listOf(split.copy(account = 1))).copy(accountCurrencies = listOf("EUR", "USD"),
            localRates = mapOf("USD" to "0.5"))
        for (group in StatisticsGroup.entries)
            amount("3.50", calculate(fx, p.copy(accounts = setOf(0, 1), group = group)).expense)
    }

    @Test fun biweekUsesFourteenDaysAndFixedMondayAnchor() {
        val data = data(listOf(row(1, "-1", "1970-01-05"), row(2, "-2", "1970-01-18"), row(3, "-4", "1970-01-19")))
        val p = preferences().copy(from = "1970-01-05", until = "1970-02-01",
            group = StatisticsGroup.PERIOD, interval = StatisticsInterval.BIWEEK)
        val result = calculate(data, p)
        assertEquals(listOf("1970-01-05", "1970-01-19"), result.rows.map { it.key })
        amount("3", result.rows[0].expense); amount("4", result.rows[1].expense)
    }

    @Test fun presentationKeepsParentsStableAndDirectChildrenDoNotDoubleCountRoots() {
        val data = data(listOf(row(1, "-10"), row(2, "-7").copy(category = "Groceries"), row(3, "30").copy(category = "Salary")))
        val p = preferences()
        val calculated = calculate(data)
        val roots = StatisticsPresentation.roots(data, calculated, p)
        assertEquals(listOf("category:Food", "category:Salary"), roots.map { it.key })
        amount("17", roots[0].expense)
        val expanded = StatisticsPresentation.tree(data, calculated, p, setOf("category:Food"))
        assertEquals(listOf("category:Food", "direct:Food", "category:Groceries", "category:Salary"), expanded.map { it.key })
        assertEquals(roots[0], expanded[0])
        assertTrue(expanded[1].isDirect)
        assertEquals("category:Food", expanded[1].parent)
        assertEquals(1, expanded[1].depth)
        amount("17", expanded.filter { it.parent == "category:Food" }.fold(BigDecimal.ZERO) { sum, it -> sum + it.expense })
        amount("30", roots[1].metricValue(StatisticsMetric.NET))
        amount("-17", roots[0].net)
        val byNet = StatisticsPresentation.roots(data, calculated, p.copy(sort = StatisticsSort.NET))
        assertEquals(listOf("Salary", "Food"), byNet.map { it.label })
        val ascending = StatisticsPresentation.roots(data, calculated, p.copy(sort = StatisticsSort.NET, ascending = true))
        assertEquals(listOf("Food", "Salary"), ascending.map { it.label })
    }

    @Test fun nestedBranchesAndFlatSortUseSignedAmountsAndUniqueKeys() {
        val data = data(listOf(row(1, "-2").copy(category = "Leaf"), row(2, "-5").copy(category = "Groceries"),
            row(3, "-1").copy(category = "direct:Food"))).copy(
            referenceOptions = mapOf(ReferenceCatalog.key(true, "Groceries") to ReferenceOptions(parent = "Food"),
                ReferenceCatalog.key(true, "Leaf") to ReferenceOptions(parent = "Groceries")))
        val calculated = calculate(data)
        val rows = StatisticsPresentation.tree(data, calculated, preferences(), setOf("category:Food", "category:Groceries"))
        assertEquals(rows.size, rows.map { it.key }.distinct().size)
        assertEquals(2, rows.single { it.key == "category:Leaf" }.depth)
        amount("7", rows.single { it.key == "category:Food" }.expense)
        val flat = StatisticsResult("EUR", rows = listOf(
            StatisticsRow("a", BigDecimal.ZERO, "20".toBigDecimal()),
            StatisticsRow("b", "5".toBigDecimal(), BigDecimal.ZERO),
            StatisticsRow("c", BigDecimal.ZERO, "1".toBigDecimal())))
        val p = preferences().copy(group = StatisticsGroup.PAYMENT, sort = StatisticsSort.NET)
        assertEquals(listOf("b", "c", "a"), StatisticsPresentation.roots(data, flat, p).map { it.key })
        assertEquals(listOf("a", "c", "b"), StatisticsPresentation.roots(data, flat, p.copy(ascending = true)).map { it.key })
        assertEquals(listOf("a", "b", "c"), StatisticsPresentation.roots(data, flat,
            p.copy(sort = StatisticsSort.NAME, ascending = true)).map { it.key })
    }

    @Test fun accountPresentationUsesNamesForAlphabeticSortAndKeepsIndexKeys() {
        val data = data(listOf(row(1, "-10"), row(2, "-5", account = 1))).copy(accountNames = listOf("Z account", "A account"))
        val p = preferences().copy(group = StatisticsGroup.ACCOUNT, accounts = setOf(0, 1),
            sort = StatisticsSort.NAME, ascending = true)
        val presented = StatisticsPresentation.roots(data, calculate(data, p), p)
        assertEquals(listOf("A account", "Z account"), presented.map { it.label })
        assertEquals(listOf("1", "0"), presented.map { it.key })
        amount("5", presented.first().expense)
    }

    @Test fun reportingPerimeterExcludesLinkedPairsAndFutureUnconfirmedOnly() {
        val model = DemoViewModel()
        val today = LocalDate.of(2026, 12, 23)
        model.initialize(listOf(row(1, "-10").copy(peerId = 2),
            row(2, "10", account = 1).copy(peerId = 1),
            row(3, "-20", "2026-12-30").copy(seriesId = "future", occurrence = 1, amountConfirmed = false),
            row(4, "-30", "2026-12-30").copy(seriesId = "confirmed", occurrence = 1),
            row(5, "-40").copy(payment = "Transfer")))
        model.generateDue(today)
        val result = Statistics.calculate(model.exportData(), model.reportingTransactions(), preferences())
        amount("70", result.expense); amount("0", result.income)
        assertEquals(listOf(4L, 5L), model.reportingTransactions().map { it.id })
    }
}
