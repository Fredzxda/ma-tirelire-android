package org.matirelire.android

import java.math.BigDecimal
import java.time.LocalDate
import java.util.Locale
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class EntryTemplatesTest {
    private val today = LocalDate.of(2026, 12, 14)
    private fun model() = DemoViewModel().apply {
        initialize(listOf(DemoTransaction(1,0,"Fixture",BigDecimal("-1.00"),"Food","Card",today.toString())))
        ensureAccountNames(listOf("Current","Savings"))
        beginEntry(today)
        updateDraft(draft!!.copy(amount="25,75", description="Lunch", category="Food", payment="Card", merchant="Cafe"))
        templateUi = TemplateUi(open=true, saving=true, name="Lunch", shortcut="L")
    }
    @Test fun searchSeedsOnlyNameAndShortCodeErrorsAreSpecific() {
        val query = "A long template name searched before remembering the transaction"
        val state = TemplateUi(open = true, query = query).startSaving()
        assertEquals(query.take(60),state.name);assertEquals("",state.shortcut)
        assertEquals(query,state.query)
        assertEquals("Chosen name",state.copy(name="Chosen name",saving=false).startSaving().name)
        assertEquals(TemplateShortcutProblem.FORMAT,state.copy(shortcut="123456789").shortcutProblem(emptyList()))
        assertEquals(TemplateShortcutProblem.FORMAT,state.copy(shortcut="A-B").shortcutProblem(emptyList()))
        val m=model();assertTrue(m.saveTemplate(Locale.FRANCE))
        assertEquals(TemplateShortcutProblem.DUPLICATE,state.copy(shortcut="l").shortcutProblem(m.entryTemplates))
        assertNull(state.copy(name="Lunch",shortcut="l").shortcutProblem(m.entryTemplates))
        assertNull(state.shortcutProblem(emptyList()))
    }
    @Test fun reusableFieldsAreLocalisedAndDateBankRecurrenceAndEditIdentityAreNotCopied() {
        val m=model()
        m.updateDraft(m.draft!!.copy(date="2026-01-02",repeatFrequency=RepeatFrequency.MONTH,
            repeatCount="5",bank=BankDetails(valueDate="2026-01-04",chequeNumber="123")))
        assertTrue(m.saveTemplate(Locale.FRANCE));val id=m.entryTemplates.single().id
        m.cancelEntry();m.beginEntry(today.plusDays(2))
        assertTrue(m.applyTemplate(id,Locale.US,today.plusDays(2)))
        assertEquals("25.75",m.draft!!.amount);assertEquals("Cafe",m.draft!!.merchant)
        assertEquals(today.plusDays(2).toString(),m.draft!!.date)
        assertEquals(RepeatFrequency.NONE,m.draft!!.repeatFrequency);assertEquals(BankDetails(),m.draft!!.bank)
        assertNull(m.draft!!.editingId);assertEquals(1,m.transactions.size)
    }
    @Test fun backupRoundTripAndLegacySnapshots() {
        val m=model();assertTrue(m.saveTemplate(Locale.FRANCE))
        val data=m.exportData();val bytes=SnapshotCodec.encode(data)
        assertEquals(22,JSONObject(String(bytes)).getInt("schema"))
        assertEquals(data.entryTemplates,SnapshotCodec.decode(bytes).entryTemplates)
        val restored=DemoViewModel();restored.restoreData(SnapshotCodec.decode(bytes))
        assertEquals(m.entryTemplates.toList(),restored.entryTemplates.toList())
        val old=SnapshotCodec.encode(data.copy(entryTemplates=emptyList()))
        assertTrue(SnapshotCodec.decode(old).entryTemplates.isEmpty())
        restored.clearSensitive();assertTrue(restored.entryTemplates.isEmpty());assertFalse(restored.templateUi.open)
    }
    @Test fun malformedTemplateAndDuplicateCodeAreRejectedWithoutMutation() {
        val m=model();assertTrue(m.saveTemplate(Locale.FRANCE))
        m.templateUi=TemplateUi(name="Other",shortcut="l")
        assertFalse(m.saveTemplate(Locale.FRANCE));assertEquals(1,m.entryTemplates.size)
        val json=JSONObject(String(SnapshotCodec.encode(m.exportData())))
        json.getJSONArray("entryTemplates").getJSONObject(0).put("account",99)
        assertTrue(runCatching { SnapshotCodec.decode(json.toString().toByteArray()) }.isFailure)
    }
    @Test fun partialTemplatesAndSplitAmountsSurviveLocaleChanges() {
        val m=model()
        m.updateDraft(m.draft!!.copy(amount="",description="",splits=listOf(SplitDraft("Food","Meal","12,50"))))
        assertTrue(m.saveTemplate(Locale.FRANCE));val id=m.entryTemplates.single().id
        assertEquals("12.50",m.entryTemplates.single().splits.single().amount)
        val data=SnapshotCodec.decode(SnapshotCodec.encode(m.exportData()));m.restoreData(data)
        assertTrue(m.applyTemplate(id,Locale.US,today));assertEquals("",m.draft!!.amount)
        assertEquals("12.50",m.draft!!.splits.single().amount)
        assertEquals(1,m.transactions.size)
    }
    @Test fun replacementDoesNotCreateAnOperationOrChangeItsIdentity() {
        val m=model();assertTrue(m.saveTemplate(Locale.FRANCE));val id=m.entryTemplates.single().id
        m.updateDraft(m.draft!!.copy(amount="33"));m.templateUi=TemplateUi(name="Lunch",shortcut="L")
        assertFalse(m.saveTemplate(Locale.FRANCE));assertTrue(m.saveTemplate(Locale.FRANCE,id))
        assertEquals(id,m.entryTemplates.single().id);assertEquals("33.00",m.entryTemplates.single().amount)
        assertEquals(1,m.transactions.size)
    }
    @Test fun automaticSaveUsesNormalValidationAndLeavesInvalidDraftOpen() {
        val m=model();m.templateUi=m.templateUi.copy(autoSave=true)
        assertTrue(m.saveTemplate(Locale.FRANCE));val t=m.entryTemplates.single()
        assertTrue(m.applyTemplate(t.id,Locale.US,today));assertNull(m.draft)
        assertEquals(2,m.transactions.size);assertFalse(m.transactions.last().cleared)
        // A valid foreign-currency template may lack a locally available conversion rate at use.
        m.entryTemplates[0]=t.copy(currency="USD",rate="")
        m.cancelEntry();m.beginEntry(today);assertTrue(m.applyTemplate(t.id,Locale.US,today))
        assertNotNull(m.draft);assertTrue(m.draft!!.attempted)
    }
    @Test fun transferTemplateCreatesAtomicPairWithoutPartyOrChequeMetadata() {
        val m=model();m.ensureTransferPayment("Transfer");val transfer=m.transferPayment!!
        m.updateDraft(m.draft!!.copy(payment=transfer,transferTarget=1,merchant="ignored"))
        assertTrue(m.saveTemplate(Locale.FRANCE));val t=m.entryTemplates.single()
        assertEquals("",t.merchant);assertEquals(1,t.target)
        m.cancelEntry();m.beginEntry(today);assertTrue(m.applyTemplate(t.id,Locale.US,today))
        assertTrue(m.saveEntry(Locale.US,today.toString()))
        val pair=m.transactions.filter { it.peerId!=null }
        assertEquals(2,pair.size);assertEquals(BigDecimal("0.00"),pair.sumOf { it.amount })
    }
    @Test fun archivalDisablesAndAccountDeletionRemapsOrRemovesTemplates() {
        val m=model();assertTrue(m.saveTemplate(Locale.FRANCE));val t=m.entryTemplates.single()
        m.cancelEntry();assertTrue(m.archiveAccount(0));assertFalse(m.applyTemplate(t.id,Locale.US,today))
        assertTrue(m.unarchiveAccount(0));m.beginEntry(today);assertTrue(m.applyTemplate(t.id,Locale.US,today))
        m.entryTemplates.add(t.copy(id=java.util.UUID.randomUUID().toString(),name="Savings",account=1,shortcut="S"))
        m.cancelEntry();assertTrue(m.deleteAccount(0));assertEquals("Savings",m.entryTemplates.single().name)
        assertEquals(0,m.entryTemplates.single().account);SnapshotCodec.encode(m.exportData())
    }
    @Test fun referenceRenameAndRemovalPreserveTemplateIntegrity() {
        val m=model();assertTrue(m.saveTemplate(Locale.FRANCE));m.cancelEntry()
        assertTrue(m.saveReference(true,"Food","Meals",ReferenceOptions()))
        assertEquals("Meals",m.entryTemplates.single().category)
        m.addCategory("Other");assertFalse(m.removeReference(true,"Meals",null))
        assertTrue(m.removeReference(true,"Meals","Other"));assertEquals("Other",m.entryTemplates.single().category)
        SnapshotCodec.encode(m.exportData())
    }
    @Test fun templatesCannotOverwriteExistingTransactionsAndChequesAreProposedAtUse() {
        val m=model();assertTrue(m.addChequebook(0,"Book","0001","0002"))
        m.selectDraftPayment(m.payments.first(::isChequePayment))
        assertTrue(m.saveTemplate(Locale.FRANCE));val id=m.entryTemplates.single().id
        m.cancelEntry();m.editEntry(1,Locale.US);assertFalse(m.applyTemplate(id,Locale.US,today))
        m.cancelEntry();m.beginEntry(today);assertTrue(m.applyTemplate(id,Locale.US,today))
        assertEquals("0001",m.draft!!.bank.chequeNumber);assertEquals(1L,m.chequebooks.single().next)
    }
}
