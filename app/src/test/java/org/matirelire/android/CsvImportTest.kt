package org.matirelire.android

import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class CsvImportTest {
    private val date = LocalDate.of(2026, 12, 1)
    private fun data() = LedgerData(emptyList(), listOf("Food"), listOf("Card"), listOf(BigDecimal.ZERO), null,
        accountNames = listOf("Synthetic"))
    private fun csv(vararg rows: String) = ("Date;Description;Amount\n" + rows.joinToString("\n")).toByteArray()
    @Test fun quotedSeparatorsEscapedQuotesAndNewlinesAreParsed() {
        val parsed = CsvImport.rows("a;b;c\r\n1;\"two; \"\"quoted\"\"\";3\r\n4;\"line\nbreak\";6".toByteArray(), CsvImportProfile())
        assertEquals("two; \"quoted\"", parsed[1][1])
        assertEquals("line\nbreak", parsed[2][1])
    }
    @Test fun malformedQuotesAndEncodingFailBeforeAnyMutation() {
        listOf("a;b\n1;\"open", "a;b\n1;mid\"quote", "a;b\n1;\"end\"tail").forEach {
            assertTrue(runCatching { CsvImport.rows(it.toByteArray(), CsvImportProfile()) }.isFailure)
        }
        assertTrue(runCatching { CsvImport.rows(byteArrayOf(0xC3.toByte(), 0x28), CsvImportProfile()) }.isFailure)
    }
    @Test fun inclusiveDatesAndInvalidRowsAreExplicit() {
        val plan = CsvImport.preview(csv("01/12/2026;A;-1,25", "02/12/2026;B;3,00",
            "03/12/2026;C;1,00", "31/02/2026;Bad;-1,00", "01/12/2026;Precision;-1,001"),
            CsvImportProfile(), data(), 0, date, date.plusDays(1))
        assertFalse(plan.lines[0].outside); assertFalse(plan.lines[1].outside); assertTrue(plan.lines[2].outside)
        assertTrue(plan.lines[3].error); assertTrue(plan.lines[4].error)
        assertEquals(BigDecimal("-1.25"), plan.lines[0].amount)
    }
    @Test fun duplicatePurchasesRemainDistinctAndReimportIsRecognized() {
        val bytes = csv("01/12/2026;A;-1,25", "01/12/2026;A;-1,25")
        val plan = CsvImport.preview(bytes, CsvImportProfile(), data(), 0, date)
        assertNotEquals(plan.lines[0].key, plan.lines[1].key)
        val result = CsvImport.apply(plan, data(), mapOf(0 to CsvImportDecision(CsvImportAction.ADD, category = "Food", payment = "Card"),
            1 to CsvImportDecision(CsvImportAction.ADD, category = "Food", payment = "Card")))
        assertEquals(2, result.added); assertEquals(2, result.data.transactions.size)
        assertTrue(result.data.transactions.none { it.cleared })
        assertTrue(CsvImport.preview(bytes, CsvImportProfile(), result.data, 0, date).lines.all { it.already })
        val restored = SnapshotCodec.decode(SnapshotCodec.encode(result.data))
        assertEquals(result.data.csvImportState, restored.csvImportState)
        assertTrue(CsvImport.preview(bytes, CsvImportProfile(), restored, 0, date).lines.all { it.already })
    }
    @Test fun associationPreservesExistingFieldsAndIsOneToOne() {
        val row = DemoTransaction(9, 0, "Manual", BigDecimal("-1.25"), "Food", "Card", "2026-11-29",
            cleared = true, merchant = "Existing", marked = true)
        val before = data().copy(transactions = listOf(row))
        val plan = CsvImport.preview(csv("01/12/2026;Bank description;-1,25", "01/12/2026;Another;-1,25"),
            CsvImportProfile(), before, 0, date)
        assertEquals(row, plan.lines.first().candidates.single())
        assertTrue(runCatching { CsvImport.apply(plan, before, mapOf(
            0 to CsvImportDecision(CsvImportAction.ASSOCIATE, 9), 1 to CsvImportDecision(CsvImportAction.ASSOCIATE, 9))) }.isFailure)
        val result = CsvImport.apply(plan, before, mapOf(0 to CsvImportDecision(CsvImportAction.ASSOCIATE, 9),
            1 to CsvImportDecision(CsvImportAction.IGNORE)))
        assertEquals(listOf(row), result.data.transactions)
        assertEquals(1, result.associated); assertEquals(1, result.ignored)
        assertTrue(runCatching { CsvImport.apply(plan, before.copy(openings = listOf(BigDecimal.ONE)), emptyMap()) }.isFailure)
    }
    @Test fun debitCreditMappingAndReferenceSurviveOverlap() {
        val profile = CsvImportProfile(amount = -1, debit = 2, credit = 3, reference = 4)
        val plan = CsvImport.preview("date;label;debit;credit;ref\n01/12/2026;A;4,20;;BANK-1".toByteArray(), profile, data(), 0, date)
        assertEquals(BigDecimal("-4.20"), plan.lines.single().amount)
        val saved = CsvImport.apply(plan, data(), mapOf(0 to CsvImportDecision(CsvImportAction.ADD, category = "Food", payment = "Card"))).data
        val overlap = CsvImport.preview("date;label;debit;credit;ref\n02/12/2026;Changed label;4,20;;BANK-1".toByteArray(), profile, saved, 0, date)
        assertTrue(overlap.lines.single().already)
    }
    @Test fun differentFileWithoutReferenceNeedsAnExplicitDecision() {
        val bytes = csv("01/12/2026;A;-1,25")
        val plan = CsvImport.preview(bytes, CsvImportProfile(), data(), 0, date)
        val saved = CsvImport.apply(plan, data(), mapOf(0 to CsvImportDecision(CsvImportAction.ADD, category = "Food", payment = "Card"))).data
        val another = CsvImport.preview(csv("01/12/2026;A;-1,25", "02/12/2026;Other;-2,00"),
            CsvImportProfile(), saved, 0, date)
        assertFalse(another.lines.first().already)
        assertEquals(1, another.lines.first().candidates.size)
    }
    @Test fun repeatedReferenceIsAnExplicitRejectedLineAndCancellationPropagates() {
        val profile = CsvImportProfile(reference = 3)
        val plan = CsvImport.preview("date;label;amount;ref\n01/12/2026;A;-1,00;REF\n02/12/2026;B;-2,00;REF".toByteArray(),
            profile, data(), 0, date)
        assertFalse(plan.lines.first().error); assertTrue(plan.lines.last().error)
        assertTrue(runCatching {
            CsvImport.rows(csv("01/12/2026;A;-1,00"), CsvImportProfile()) { throw java.util.concurrent.CancellationException() }
        }.exceptionOrNull() is java.util.concurrent.CancellationException)
    }
    @Test fun addedRowsRequireExplicitReferencesAllowedForAccountAndSign() {
        val before = data().copy(referenceOptions = mapOf(ReferenceCatalog.key(true, "Food") to ReferenceOptions(kind = ReferenceKind.INCOME)))
        val plan = CsvImport.preview(csv("01/12/2026;A;-1,25"), CsvImportProfile(), before, 0, date)
        assertTrue(CsvImport.choices(before, 0, false, true).isEmpty())
        assertTrue(runCatching { CsvImport.apply(plan, before, mapOf(0 to CsvImportDecision(CsvImportAction.ADD,
            category = "Food", payment = "Card"))) }.isFailure)
        assertTrue(runCatching { CsvImport.apply(plan, data(), emptyMap()) }.isFailure)
    }
    @Test fun oldSnapshotHasNoImportMetadata() {
        val original = data()
        val restored = SnapshotCodec.decode(SnapshotCodec.encode(original))
        assertEquals(CsvImportState(), restored.csvImportState)
    }
}
