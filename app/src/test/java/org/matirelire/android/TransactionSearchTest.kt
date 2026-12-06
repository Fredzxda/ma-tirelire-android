package org.matirelire.android

import java.math.BigDecimal
import org.junit.Assert.*
import org.junit.Test

class TransactionSearchTest {
    private val rows = listOf(
        DemoTransaction(1, 0, "Électricité été", BigDecimal("-42.50"), "Maison", "Carte", "2026-11-11"),
        DemoTransaction(2, 0, "Courses", BigDecimal("-10.00"), "Alimentation", "Carte", "2026-11-11"),
        DemoTransaction(3, 0, "Salaire", BigDecimal("100.00"), "Revenus", "Virement", "2026-11-11"))

    @Test fun splitSearchUsesActualCategoriesRatherThanHiddenLegacyCategory() {
        val row = rows[0].copy(category = "Hidden legacy", splits = listOf(
            OperationSplit("Food", "Groceries", BigDecimal("20.00")),
            OperationSplit("Transport", "Bus", BigDecimal("22.50"))))
        assertEquals(listOf(row), TransactionSearch.filter(listOf(row), "food bus"))
        assertTrue(TransactionSearch.filter(listOf(row), "Hidden legacy").isEmpty())
    }
    @Test fun amountSearchAcceptsDecimalSeparatorsSignAndTextCombination() {
        assertEquals(listOf(rows[0]),TransactionSearch.filter(rows,"42,50"))
        assertEquals(listOf(rows[0]),TransactionSearch.filter(rows,"-42.5 €"))
        assertEquals(listOf(rows[0]),TransactionSearch.filter(rows,"electricite 42.50"))
        assertTrue(TransactionSearch.filter(rows,"+42.50").isEmpty())
        assertEquals(listOf(rows[2]),TransactionSearch.filter(rows,"+100"))
        assertEquals(listOf(rows[0]),TransactionSearch.filter(rows,"42"))
    }
    @Test fun groupedAndOriginalAmountsAreSearchable() {
        val row=rows[0].copy(amount=BigDecimal("-1234.56"),originalAmount=BigDecimal("-1500.00"))
        for(query in listOf("1 234,56","1 234,56 €","1 234,56 €","1,234.56","1.234,56","1500"))
            assertEquals(listOf(row),TransactionSearch.filter(listOf(row),query))
    }
    @Test fun ignoresAccentsCaseAndWhitespace() {
        assertEquals(listOf(rows[0]), TransactionSearch.filter(rows, "  ELECTRICITE   ETE  "))
    }
    @Test fun allWordsMayMatchDifferentFields() {
        assertEquals(listOf(rows[0]), TransactionSearch.filter(rows, "maison carte"))
        assertTrue(TransactionSearch.filter(rows, "maison virement").isEmpty())
    }
    @Test fun blankRestoresAllInSameOrder() {
        assertEquals(rows, TransactionSearch.filter(rows, "  "))
        assertEquals(listOf(rows[0], rows[1]), TransactionSearch.filter(rows, "carte"))
    }
    @Test fun queryIsLiteralAndDoesNotMutateRows() {
        assertTrue(TransactionSearch.filter(rows, ".*").isEmpty())
        assertEquals(BigDecimal("47.50"), rows.fold(BigDecimal.ZERO) { sum, row -> sum + row.amount })
    }
    @Test fun lockingClearsSearchWithoutPersistingIt() {
        val model = DemoViewModel().apply { initialize(rows) }
        model.searchQuery = "Confidential"
        assertFalse(SnapshotCodec.encode(model.exportData()).toString(Charsets.UTF_8).contains("Confidential"))
        model.clearSensitive()
        assertEquals("", model.searchQuery)
    }
}
