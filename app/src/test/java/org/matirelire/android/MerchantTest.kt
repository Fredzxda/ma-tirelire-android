package org.matirelire.android

import java.math.BigDecimal
import java.time.LocalDate
import java.util.Locale
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class MerchantTest {
    private val today = LocalDate.of(2026, 12, 5)
    private fun model() = DemoViewModel().apply {
        initialize(listOf(
            DemoTransaction(1, 0, "Courses", BigDecimal("-10.00"), "Food", "Card", "2026-12-01", merchant = "Old shop"),
            DemoTransaction(2, 0, "Courses", BigDecimal("-12.00"), "Food", "Card", "2026-12-02", merchant = "Latest shop")))
        ensureAccountNames(listOf("Current", "Savings"))
        beginEntry(today)
    }
    @Test fun selectedDescriptionFillsLatestMerchantButPreservesExplicitChoice() {
        val m=model();m.changeDescription("Cour");m.selectDescription(2)
        assertEquals("Latest shop",m.draft!!.merchant)
        m.updateDraft(m.draft!!.copy(merchant="My shop",merchantEdited=true))
        m.selectDescription(2);assertEquals("My shop",m.draft!!.merchant)
        m.updateDraft(m.draft!!.copy(merchant="",merchantEdited=true,amount="15"))
        assertTrue(m.saveEntry(Locale.US,today.toString()))
        assertEquals("",m.transactions.last().merchant)
    }
    @Test fun exactTypedDescriptionAlsoFillsMerchantAndEditCanRemoveIt() {
        val m=model();m.changeDescription("Courses");m.updateDraft(m.draft!!.copy(amount="15"))
        assertTrue(m.saveEntry(Locale.US,today.toString()))
        val row=m.transactions.last();assertEquals("Latest shop",row.merchant)
        m.editEntry(row.id,Locale.US);assertEquals("Latest shop",m.draft!!.merchant)
        m.updateDraft(m.draft!!.copy(merchant="",merchantEdited=true))
        assertTrue(m.saveEntry(Locale.US,today.toString()))
        assertEquals("",m.transactions.last().merchant)
    }
    @Test fun backupRoundTripKeepsDraftSeriesAndDeferredMerchantsAndReadsOldSchema() {
        val m=model();val legacy=m.exportData().copy(transactions=m.transactions.map { it.copy(merchant="") })
        val oldBytes=SnapshotCodec.encode(legacy)
        assertTrue(JSONObject(oldBytes.toString(Charsets.UTF_8)).getInt("schema")<19)
        assertTrue(SnapshotCodec.decode(oldBytes).transactions.all { it.merchant.isEmpty() })
        m.updateDraft(m.draft!!.copy(description="Subscription",merchant="  Shop  ",amount="20",category="Food",payment="Card",repeatFrequency=RepeatFrequency.MONTH))
        assertTrue(m.saveEntry(Locale.US,today.toString()))
        m.beginEntry(today);m.updateDraft(m.draft!!.copy(merchant="Draft shop",merchantEdited=true))
        val forecast=m.transactions.last().copy(id=20,occurrence=1,date="2027-01-05",amountConfirmed=false)
        val data=m.exportData().copy(rules=m.rules.map { it.copy(next=2) },deferredForecasts=listOf(forecast))
        val bytes=SnapshotCodec.encode(data)
        assertEquals(19,JSONObject(bytes.toString(Charsets.UTF_8)).getInt("schema"))
        val restored=SnapshotCodec.decode(bytes)
        assertEquals(data,restored)
        assertEquals("Shop",restored.rules.single().merchant)
        m.clearSensitive();assertNull(m.draft);assertTrue(m.transactions.isEmpty())
    }
    @Test fun seriesMerchantEditLeavesExistingOccurrencesAloneAndChangesFutureGeneration() {
        val m=model()
        m.updateDraft(m.draft!!.copy(description="Subscription",merchant="First",amount="20",category="Food",payment="Card",repeatFrequency=RepeatFrequency.MONTH))
        assertTrue(m.saveEntry(Locale.US,today.toString()))
        val first=m.transactions.last()
        val generated=Recurrences.generate(m.exportData(),LocalDate.of(2027,1,5)).data
        m.restoreData(generated);val previous=m.transactions.last()
        m.editEntry(first.id,Locale.US);m.updateDraft(m.draft!!.copy(merchant="Next",merchantEdited=true))
        assertTrue(m.needsSeriesScope(Locale.US))
        assertTrue(m.saveEntry(Locale.US,today.toString(),SeriesEditScope.SERIES,today))
        assertEquals(previous,m.transactions.first { it.id==previous.id })
        assertEquals("Next",m.rules.single().merchant)
        val next=Recurrences.generate(m.exportData(),LocalDate.of(2027,2,5)).data
        assertEquals("Next",next.transactions.last().merchant)
    }
    @Test fun internalTransferCopiesMerchantAndRejectsOversizedInputWithoutChangingLedger() {
        val m=model();m.ensureTransferPayment("Transfer")
        m.updateDraft(m.draft!!.copy(description="Transfer",amount="5",payment="Transfer",transferTarget=1,merchant="Linked"))
        assertTrue(m.saveEntry(Locale.US,today.toString()))
        assertEquals(listOf("Linked","Linked"),m.transactions.takeLast(2).map { it.merchant })
        val before=m.transactions.toList();m.beginEntry(today)
        m.updateDraft(m.draft!!.copy(description="Bad",amount="5",category="Food",payment="Card",merchant="x".repeat(101)))
        assertFalse(m.saveEntry(Locale.US,today.toString()));assertEquals(before,m.transactions.toList())
    }
}
