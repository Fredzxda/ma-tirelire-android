package org.matirelire.android

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal
import java.util.Locale

class BankDetailsTest {
    private fun sample(bank: BankDetails = BankDetails()) = LedgerData(
        listOf(DemoTransaction(1, 0, "Expense", BigDecimal("-12.00"), "Food", "Card", "2026-11-09", bank = bank)),
        listOf("Food"), listOf("Card"), listOf(BigDecimal("100.00"), BigDecimal("100.00")), null)

    @Test fun emptyMetadataIsOmittedWithoutLosingPopulatedRows() {
        val source=sample(BankDetails(chequeNumber="0073"))
        val data=source.copy(transactions=source.transactions+source.transactions.first().copy(id=2,bank=BankDetails()))
        val bytes=SnapshotCodec.encode(data)
        val json=JSONObject(bytes.toString(Charsets.UTF_8))
        assertFalse(json.getJSONArray("transactions").getJSONObject(1).has("bank"))
        assertEquals(data.transactions,SnapshotCodec.decode(bytes).transactions)
    }
    @Test fun chequeFieldMatchesOnlyChequePaymentNames() {
        for(name in listOf("Chèque","CHEQUE","Chèques","Cheque","Check","Chèque personnel")) assertTrue(isChequePayment(name))
        for(name in listOf("Carte","Virement","Cash","","Chéquier")) assertFalse(isChequePayment(name))
    }
    @Test fun finalValuesAreStrictAndDraftAllowsIntermediateInput() {
        assertTrue(BankDetails("23:59", "2028-02-29", "A-12", "R 20").valid())
        for (bad in listOf(BankDetails("24:00"), BankDetails("1:00"), BankDetails("12:60"),
            BankDetails(valueDate = "2026-02-29"), BankDetails(chequeNumber = "x".repeat(41)),
            BankDetails(statementNumber = "a\nb"))) assertFalse(bad.valid())
        val partial = BankDetails("2:", "2026-0", " 123 ")
        assertTrue(partial.valid(draft = true)); assertFalse(partial.valid())
        assertEquals("123", partial.normalized().chequeNumber)
        assertFalse(BankDetails(time = "123456").valid(draft = true))
        assertFalse(BankDetails(valueDate = "x".repeat(11)).valid(draft = true))
    }

    @Test fun schema18RoundTripsOperationsAndPartialDraft() {
        val bank = BankDetails("08:09", "2026-11-10", "C1", "S1")
        val data = sample(bank).copy(draft = EntryDraft(0, bank = BankDetails("1:", "2026-", " ch ")))
        val encoded = SnapshotCodec.encode(data)
        assertEquals(18, JSONObject(encoded.toString(Charsets.UTF_8)).getInt("schema"))
        assertEquals(data, SnapshotCodec.decode(encoded))
        for (schema in 1..17) {
            val root = JSONObject(SnapshotCodec.encode(sample()).toString(Charsets.UTF_8))
            // The encoder supplies all optional fields, allowing each historic version to be read.
            root.put("schema", schema)
            if (schema == 2) root.put("accountNames", org.json.JSONArray(listOf("Current", "Savings")))
            if (schema == 11) root.put("dateMigrationVersion", 1)
            assertEquals(BankDetails(), SnapshotCodec.decode(root.toString().toByteArray()).transactions.single().bank)
        }
    }

    @Test fun editingPersistsNormalizedBankAndTransferPreservesOwnReferences() {
        val model = DemoViewModel()
        val source = sample().transactions.single().copy(peerId = 2, bank = BankDetails("08:00", "2026-11-10", "A", "X"))
        val peer = source.copy(id = 2, account = 1, amount = BigDecimal("12.00"), peerId = 1,
            bank = BankDetails("08:00", "2026-11-11", "B", "Y"))
        model.restoreData(sample().copy(transactions = listOf(source, peer)))
        model.editEntry(1, Locale.US)
        assertEquals(source.bank, model.draft!!.bank)
        model.updateDraft(model.draft!!.copy(bank = BankDetails("09:15", "2026-11-12", " C ", " Z ")))
        assertTrue(model.operationFieldsChanged(Locale.US))
        assertFalse(model.operationFieldsChanged(Locale.US, includeBank = false))
        assertTrue(model.saveEntry(Locale.US, "2026-11-09"))
        assertEquals(BankDetails("09:15", "2026-11-12", "C", "Z"), model.transactions.first().bank)
        assertEquals(peer.bank.copy(time = "09:15"), model.transactions.last().bank)
        val encoded = SnapshotCodec.encode(model.exportData())
        assertEquals(model.exportData(), SnapshotCodec.decode(encoded))
        val root = JSONObject(encoded.toString(Charsets.UTF_8))
        root.getJSONArray("transactions").getJSONObject(1).getJSONObject("bank").put("time", "10:15")
        assertThrows(IllegalArgumentException::class.java) { SnapshotCodec.decode(root.toString().toByteArray()) }
    }

    @Test fun recurringMetadataStaysOnEditedOperationAndNotFutureOccurrences() {
        val model = DemoViewModel(); model.restoreData(sample())
        model.editEntry(1, Locale.US)
        model.updateDraft(model.draft!!.copy(repeatFrequency = RepeatFrequency.MONTH,
            bank = BankDetails("11:12", "2026-11-10", "C", "S")))
        assertTrue(model.saveEntry(Locale.US, "2026-11-09"))
        model.editEntry(1, Locale.US)
        model.updateDraft(model.draft!!.copy(bank = model.draft!!.bank.copy(statementNumber = "Updated"), repeatCount = "2"))
        assertTrue(model.operationFieldsChanged(Locale.US))
        assertFalse(model.needsSeriesScope(Locale.US))
        assertFalse(model.seriesOnlyEdit(Locale.US))
        assertTrue(model.seriesOnlyEdit(Locale.US, includeBank = false))
        assertTrue(model.saveEntry(Locale.US, "2026-11-09"))
        assertEquals(3, model.rules.single().count)
        assertTrue(model.generateDue(java.time.LocalDate.of(2026, 12, 9)))
        assertEquals("Updated", model.transactions.first().bank.statementNumber)
        assertTrue(model.transactions.filter { it.id != 1L }.all { it.bank == BankDetails() })
    }

    @Test fun invalidBankCannotSaveAndDraftBoundsCannotBeImported() {
        val model = DemoViewModel(); model.restoreData(sample())
        model.editEntry(1, Locale.US)
        model.updateDraft(model.draft!!.copy(bank = BankDetails("29:00")))
        assertFalse(model.saveEntry(Locale.US, "2026-11-09"))
        val data = sample().copy(draft = EntryDraft(0, bank = BankDetails(chequeNumber = "x".repeat(41))))
        assertThrows(IllegalArgumentException::class.java) { SnapshotCodec.encode(data) }
    }
}
