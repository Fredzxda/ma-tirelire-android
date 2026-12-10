package org.matirelire.android

import java.math.BigDecimal
import java.time.LocalDate
import java.util.Locale
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class ChequebooksTest {
    private val today=LocalDate.of(2026,12,7)
    private fun model(withCheque: Boolean = true)=DemoViewModel().apply {
        initialize(listOf(DemoTransaction(1,0,"Fixture",BigDecimal("-1.00"),"Food","Card",today.toString())))
        ensureAccountNames(listOf("Current","Savings"));if(withCheque) addPayment("Chèque")
    }
    private fun entry(m: DemoViewModel) {
        m.beginEntry(today);m.selectDraftPayment("Chèque")
        m.updateDraft(m.draft!!.copy(description="Cheque",amount="10",category="Food"))
    }
    @Test fun cancelConsumesNothingSavePreservesZerosAndDeleteDoesNotRewind() {
        val m=model();assertTrue(m.addChequebook(0,"Book","0001","0003"))
        entry(m);assertEquals("0001",m.draft!!.bank.chequeNumber);assertEquals(1L,m.chequebooks.single().next)
        m.cancelEntry();entry(m);assertEquals("0001",m.draft!!.bank.chequeNumber)
        assertTrue(m.saveEntry(Locale.US,today.toString()));val first=m.transactions.last()
        assertEquals(2L,m.chequebooks.single().next);assertEquals("0001",first.bank.chequeNumber)
        m.deleteEntry(first.id);entry(m);assertEquals("0002",m.draft!!.bank.chequeNumber)
        m.updateDraft(m.draft!!.copy(bank=m.draft!!.bank.copy(chequebookId=null,chequeNumber="0001")))
        assertFalse(m.saveEntry(Locale.US,today.toString()));assertTrue(m.chequeProblem)
        assertEquals(2L,m.chequebooks.single().next)
        m.cancelEntry();assertFalse(m.chequeProblem)
        m.beginEntry(today);assertFalse(m.chequeProblem)
    }
    @Test fun exhaustionAndSwitchingBooksAreExplicitAndRangesCannotOverlap() {
        val m=model();assertTrue(m.addChequebook(0,"First","0001","0001"));val first=m.chequebooks.single()
        entry(m);assertTrue(m.saveEntry(Locale.US,today.toString()))
        entry(m);assertEquals("",m.draft!!.bank.chequeNumber);assertFalse(m.saveEntry(Locale.US,today.toString()))
        assertTrue(m.chequeProblem);m.cancelEntry()
        assertFalse(m.addChequebook(0,"Overlap","0001","0002"))
        assertTrue(m.addChequebook(0,"Second","0010","0011"))
        entry(m);assertEquals("0010",m.draft!!.bank.chequeNumber)
        m.cancelEntry();m.activateChequebook(first.id)
        assertNull(Chequebooks.nextNumber(m.chequebooks.first(),m.transactions))
    }
    @Test fun editingSameChequeIsAllowedButChangingToAnotherReservedNumberIsNot() {
        val m=model();m.addChequebook(0,"Book","0001","0003")
        entry(m);assertTrue(m.saveEntry(Locale.US,today.toString()));val first=m.transactions.last().id
        entry(m);assertTrue(m.saveEntry(Locale.US,today.toString()))
        m.editEntry(first,Locale.US);m.updateDraft(m.draft!!.copy(description="Edited"))
        assertTrue(m.saveEntry(Locale.US,today.toString()));assertEquals(3L,m.chequebooks.single().next)
        m.editEntry(first,Locale.US);m.updateDraft(m.draft!!.copy(bank=m.draft!!.bank.copy(chequeNumber="0002")))
        assertFalse(m.saveEntry(Locale.US,today.toString()));assertEquals(3L,m.chequebooks.single().next)
    }
    @Test fun historicalManualNumbersAreSkippedAndHigherNumbersReserveSkippedRange() {
        val m=model();entry(m);m.updateDraft(m.draft!!.copy(bank=BankDetails(chequeNumber="0001")))
        assertTrue(m.saveEntry(Locale.US,today.toString()))
        val historical=m.transactions.last().id
        assertTrue(m.addChequebook(0,"Book","0001","0005"));assertEquals(2L,m.chequebooks.single().next)
        m.deleteEntry(historical)
        entry(m);assertEquals("0002",m.draft!!.bank.chequeNumber)
        m.updateDraft(m.draft!!.copy(bank=m.draft!!.bank.copy(chequeNumber="0004")))
        assertTrue(m.saveEntry(Locale.US,today.toString()));assertEquals(5L,m.chequebooks.single().next)
        entry(m);m.updateDraft(m.draft!!.copy(bank=BankDetails(chequeNumber="0000000000000003")))
        assertFalse(m.saveEntry(Locale.US,today.toString()))
    }
    @Test fun exactDescriptionDefaultAlsoProposesTheActiveChequebookOnSave() {
        val m=model();entry(m);m.updateDraft(m.draft!!.copy(description="History cheque",bank=BankDetails(chequeNumber="0099")))
        assertTrue(m.saveEntry(Locale.US,today.toString()));assertTrue(m.addChequebook(0,"Book","0001","0003"))
        m.beginEntry(today);m.updateDraft(m.draft!!.copy(description="History cheque",amount="10"))
        assertTrue(m.saveEntry(Locale.US,today.toString()));assertEquals("0001",m.transactions.last().bank.chequeNumber)
        assertEquals(2L,m.chequebooks.single().next)
    }
    @Test fun receivedChequesAndRecurringForecastsConsumeNoPersonalNumber() {
        val m=model();m.addChequebook(0,"Book","0001","0003")
        m.beginEntry(today);m.updateDraft(m.draft!!.copy(income=true));m.selectDraftPayment("Chèque")
        assertNull(m.draft!!.bank.chequebookId)
        m.updateDraft(m.draft!!.copy(description="Received",amount="10",category="Food",bank=BankDetails(chequeNumber="0001")))
        assertTrue(m.saveEntry(Locale.US,today.toString()));assertEquals(1L,m.chequebooks.single().next)
        entry(m);m.updateDraft(m.draft!!.copy(repeatFrequency=RepeatFrequency.MONTH))
        assertTrue(m.saveEntry(Locale.US,today.toString()))
        val next=Recurrences.generate(m.exportData(),today.plusMonths(1)).data
        assertEquals(BankDetails(),next.transactions.last().bank);assertEquals(2L,next.chequebooks.single().next)
    }
    @Test fun schema20BackupRoundTripPreservesCursorAndDraftAndLegacyRemainsReadable() {
        val m=model();val legacy=m.exportData();assertEquals(legacy,SnapshotCodec.decode(SnapshotCodec.encode(legacy)))
        m.addChequebook(0,"Book","0001","0003");entry(m);assertTrue(m.saveEntry(Locale.US,today.toString()));entry(m)
        val data=m.exportData();val bytes=SnapshotCodec.encode(data)
        assertEquals(20,JSONObject(bytes.toString(Charsets.UTF_8)).getInt("schema"))
        assertEquals(data,SnapshotCodec.decode(bytes));m.clearSensitive();assertTrue(m.chequebooks.isEmpty())
        m.restoreData(SnapshotCodec.decode(bytes));assertEquals("0002",m.draft!!.bank.chequeNumber);assertEquals(2L,m.chequebooks.single().next)
    }
    @Test fun invalidCursorCrossAccountReferenceAndDuplicateSnapshotAreRejected() {
        val m=model();m.addChequebook(0,"Book","0001","0003");entry(m);assertTrue(m.saveEntry(Locale.US,today.toString()))
        val data=m.exportData()
        for(bad in listOf(data.copy(chequebooks=data.chequebooks.map { it.copy(next=0) }),
            data.copy(chequebooks=data.chequebooks.map { it.copy(account=1) }),
            data.copy(transactions=data.transactions+data.transactions.last().copy(id=99)))) {
            try { SnapshotCodec.encode(bad);fail("Invalid book snapshot accepted") } catch(_:IllegalArgumentException) { }
        }
    }
    @Test fun accountDeletionReindexesSurvivingChequebooksAndArchivingPreservesThem() {
        val m=model();m.addChequebook(0,"Removed","1","3");m.addChequebook(1,"Kept","10","12")
        assertTrue(m.deleteAccount(0));assertEquals("Kept",m.chequebooks.single().name);assertEquals(0,m.chequebooks.single().account)
        assertEquals(m.exportData(),SnapshotCodec.decode(SnapshotCodec.encode(m.exportData())))
    }
    @Test fun creatingBookWithoutChequeCreatesOneSelectablePaymentAtomically() {
        val m=model(false);val rows=m.transactions.toList();var saves=0;m.onChange={saves++}
        assertTrue(m.addChequebook(0,"Book","0001","0003"))
        assertEquals(1,saves);assertEquals(1,m.payments.count(::isChequePayment))
        assertTrue("Chèque" in m.referenceChoices(false,0,false))
        assertEquals(rows,m.transactions.toList());assertEquals(1L,m.chequebooks.single().next)
        assertTrue(m.addChequebook(0,"Other","0010","0011"));assertEquals(1,m.payments.count(::isChequePayment))
        entry(m);assertEquals("0010",m.draft!!.bank.chequeNumber)
    }
    @Test fun existingChequeAliasesAreReusedAndCreationEnablesTheBookAccount() {
        val m=model(false);m.addPayment("Check")
        m.referenceOptions[ReferenceCatalog.key(false,"Check")]=ReferenceOptions(kind=ReferenceKind.INCOME,hidden=true,accounts=setOf(1))
        assertTrue(m.addChequebook(0,"Book","0001","0003","Cheque"))
        assertEquals(listOf("Check"),m.payments.filter(::isChequePayment))
        assertTrue("Check" in m.referenceChoices(false,0,false))
        assertTrue("Check" in m.referenceChoices(false,1,true))
        SnapshotCodec.encode(m.exportData()).fill(0)
    }
    @Test fun legacyBookRepairAddsPaymentOnceWithoutChangingNumbersOrHistory() {
        val original=model(false);assertTrue(original.addChequebook(0,"Book","0001","0003"))
        val legacy=original.exportData().copy(payments=listOf("Card"))
        val m=DemoViewModel();m.restoreData(SnapshotCodec.decode(SnapshotCodec.encode(legacy)))
        var saves=0;m.onChange={saves++};m.ensureChequebookPayment("Cheque")
        assertEquals(1,saves);assertTrue("Cheque" in m.referenceChoices(false,0,false))
        assertEquals(legacy.transactions,m.transactions.toList());assertEquals(legacy.chequebooks,m.chequebooks.toList())
        m.ensureChequebookPayment("Chèque");assertEquals(1,saves);assertEquals(1,m.payments.count(::isChequePayment))
        assertEquals(m.exportData(),SnapshotCodec.decode(SnapshotCodec.encode(m.exportData())))
    }
    @Test fun legacyRepairDoesNotUndoExplicitHidingWhenChequeAlreadyExists() {
        val m=model();m.addChequebook(0,"Book","0001","0003")
        val hidden=ReferenceOptions(hidden=true);m.referenceOptions[ReferenceCatalog.key(false,"Chèque")]=hidden
        var saves=0;m.onChange={saves++};m.ensureChequebookPayment("Cheque")
        assertEquals(0,saves);assertEquals(hidden,m.referenceOptions[ReferenceCatalog.key(false,"Chèque")])
    }
    @Test fun rejectedCreationNeverAddsAPaymentOrBook() {
        val m=model(false);assertFalse(m.addChequebook(0,"","0001","0003"))
        assertEquals(listOf("Card"),m.payments.toList());assertTrue(m.chequebooks.isEmpty())
        repeat(499) { m.addPayment("Method $it") };val before=m.exportData()
        assertFalse(m.addChequebook(0,"Book","0001","0003"));assertEquals(before,m.exportData());assertTrue(m.limitReached)
    }

}
