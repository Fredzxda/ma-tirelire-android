package org.matirelire.android

import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject
import java.math.BigDecimal
import java.time.LocalDate
import java.util.Locale

class ValueDatesTest {
    private val friday = "2026-12-11"
    private fun draft(income: Boolean = false) = EntryDraft(0, income=income, payment="Card", date=friday)
    private fun settings(days: Int, working: Boolean = false) = ValueDateSettings(listOf(ValueDateRule("Card",false,days,working)))
    private fun model() = DemoViewModel().apply {
        initialize(listOf(DemoTransaction(1,0,"Saved",BigDecimal("-1.00"),"Food","Card",friday)))
    }
    @Test fun noRuleRemainsEmptyAndDirectionsAreIndependent() {
        assertNull(ValueDates.propose(draft(),ValueDateSettings()))
        assertNull(ValueDates.propose(draft(true),settings(2)))
        assertEquals("2026-12-13",ValueDates.propose(draft(),settings(2)))
        assertEquals("2026-12-09",ValueDates.propose(draft(),settings(-2)))
        assertEquals(friday,ValueDates.propose(draft(),settings(0,true)))
    }
    @Test fun workingCalendarSkipsWeekendsAndLocalExceptionsInBothDirections() {
        assertEquals("2026-12-15",ValueDates.propose(draft(),settings(1,true).copy(closedDates=setOf("2026-12-14"))))
        assertEquals("2026-12-10",ValueDates.propose(draft().copy(date="2026-12-14"),settings(-1,true).copy(closedDates=setOf(friday))))
        assertEquals("2026-12-12",ValueDates.propose(draft(),settings(1,true).copy(closedWeekdays=emptySet())))
        assertEquals("2026-12-12",ValueDates.propose(draft(),settings(1).copy(closedDates=setOf("2026-12-12"))))
        assertEquals("2028-02-29",ValueDates.propose(draft().copy(date="2028-02-28"),settings(1)))
    }
    @Test fun limitsRejectInvalidRulesAndCalendar() {
        fun invalid(value: ValueDateSettings) = assertTrue(runCatching { value.validate(listOf("Card")) }.isFailure)
        invalid(settings(366)); invalid(settings(-366)); invalid(settings(0).copy(closedWeekdays=(1..7).toSet()))
        invalid(settings(0).copy(closedDates=setOf("2026-02-30")))
        invalid(settings(0).copy(closedDates=setOf("03/02/2026")))
        invalid(settings(0).copy(closedDates=setOf("3 Feb 2026")))
        assertTrue(runCatching { ValueDateSettings.decode(settings(1,true).copy(closedDates=setOf("03/02/2026")).encode(),listOf("Card")) }.isFailure)
        invalid(settings(0).copy(rules=settings(0).rules+settings(1).rules))
        invalid(settings(0).copy(rules=listOf(ValueDateRule("Unknown",false,0))))
        assertEquals("2027-12-11",ValueDates.propose(draft(),settings(365)))
        assertEquals("2025-12-11",ValueDates.propose(draft(),settings(-365)))
        assertNull(ValueDates.propose(draft().copy(date="9999-12-31"),settings(1)))
    }
    @Test fun proposalsNeverOverwriteManualDatesAndSettingsNeverRewriteHistory() {
        val m=model(); val before=m.transactions.toList()
        m.beginEntry(LocalDate.parse(friday)); m.updateDraft(m.draft!!.copy(payment="Card"))
        m.setValueDateSettings(settings(2))
        assertEquals("",m.draft!!.bank.valueDate)
        assertTrue(m.acceptValueDateProposal()); assertEquals("2026-12-13",m.draft!!.bank.valueDate)
        m.setValueDateSettings(settings(5)); assertFalse(m.acceptValueDateProposal())
        assertEquals("2026-12-13",m.draft!!.bank.valueDate); assertEquals(before,m.transactions.toList())
        m.updateDraft(m.draft!!.copy(bank=BankDetails(valueDate="2026-12-20"),date="2026-12-21",income=true))
        assertFalse(m.acceptValueDateProposal()); assertEquals("2026-12-20",m.draft!!.bank.valueDate)
        m.cancelEntry();m.editEntry(1,Locale.US);m.setValueDateSettings(settings(1))
        assertEquals(before,m.transactions.toList())
        assertNull(ValueDates.propose(draft().copy(transferTarget=1),settings(1)))
    }
    @Test fun version21RoundTripAndLegacyDefaultsAndEncryptedStateLifecycle() {
        val m=model(); m.setValueDateSettings(settings(3,true).copy(closedDates=setOf("2026-12-14")))
        m.beginEntry(LocalDate.parse(friday));m.updateDraft(m.draft!!.copy(payment="Card"));m.acceptValueDateProposal()
        val bytes=SnapshotCodec.encode(m.exportData());assertEquals(21,JSONObject(String(bytes,Charsets.UTF_8)).getInt("schema"))
        val reopened=SnapshotCodec.decode(bytes);assertEquals(m.exportData(),reopened)
        val restored=DemoViewModel();restored.restoreData(reopened)
        assertEquals(m.valueDateSettings,restored.valueDateSettings);assertEquals(m.draft,restored.draft)
        restored.clearSensitive();assertEquals(ValueDateSettings(),restored.valueDateSettings)
        val legacy=JSONObject(String(SnapshotCodec.encode(model().exportData()),Charsets.UTF_8))
        legacy.put("schema",20).remove("valueDateSettings")
        assertEquals(ValueDateSettings(),SnapshotCodec.decode(legacy.toString().toByteArray(Charsets.UTF_8)).valueDateSettings)
        val bad=JSONObject(String(bytes,Charsets.UTF_8));bad.getJSONObject("valueDateSettings").getJSONArray("rules").getJSONObject(0).put("days",366)
        assertTrue(runCatching { SnapshotCodec.decode(bad.toString().toByteArray(Charsets.UTF_8)) }.isFailure)
    }
    @Test fun paymentRenameAndRemovalPreserveUsableRules() {
        val m=model();m.setValueDateSettings(settings(2))
        assertTrue(m.saveReference(false,"Card","Debit",ReferenceOptions()))
        assertEquals("Debit",m.valueDateSettings.rules.single().payment)
        m.addPayment("Cash");assertTrue(m.removeReference(false,"Debit","Cash"))
        assertEquals("Cash",m.valueDateSettings.rules.single().payment)
        SnapshotCodec.encode(m.exportData())
    }
}
