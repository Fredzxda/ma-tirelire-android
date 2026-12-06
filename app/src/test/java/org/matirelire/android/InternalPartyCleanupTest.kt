package org.matirelire.android

import java.math.BigDecimal
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class InternalPartyCleanupTest {
    private fun data(): LedgerData {
        val first=DemoTransaction(1,0,"Transfer",BigDecimal("-5.00"),"Food","Transfer","2026-12-06",peerId=2,merchant="Legacy")
        return LedgerData(listOf(first,first.copy(id=2,account=1,amount=BigDecimal("5.00"),peerId=1),
            first.copy(id=3,peerId=null,merchant="Employer")),listOf("Food"),listOf("Transfer"),listOf(BigDecimal.ZERO,BigDecimal.ZERO),null)
    }
    @Test fun cleanupBacksUpOriginalThenReplacesOnlyInternalParties() = runBlocking {
        val before=data();var stored=before;var backedUp=false
        assertTrue(InternalPartyCleanup.execute(before,backup={ assertEquals(before,stored);backedUp=true },current={stored},replace={assertTrue(backedUp);stored=it}))
        assertEquals(before.transactions.map { it.amount },stored.transactions.map { it.amount })
        assertTrue(stored.transactions.take(2).all { it.merchant.isEmpty() })
        assertEquals("Employer",stored.transactions.last().merchant)
        assertFalse(InternalPartyCleanup.pending(stored))
    }
    @Test fun failedBackupOrVerificationNeverReplacesData() = runBlocking {
        val before=data();var replaced=false
        try { InternalPartyCleanup.execute(before,backup={throw IllegalStateException("fixture verification")},current={before},replace={replaced=true});fail() }
        catch (_:IllegalStateException) { }
        assertFalse(replaced);assertEquals("Legacy",before.transactions.first().merchant)
    }
    @Test fun editsDuringBackupAreNeverOverwritten() = runBlocking {
        val before=data();val changed=before.copy(transactions=before.transactions.dropLast(1));var replaced=false
        assertFalse(InternalPartyCleanup.execute(before,backup={},current={changed},replace={replaced=true}))
        assertFalse(replaced)
    }
    @Test fun cleanupIsIdempotentAndCoversDeferredRulesAndDraft() = runBlocking {
        val before=data();val rule=RecurringRule(java.util.UUID.randomUUID().toString(),"2026-12-06",RepeatFrequency.MONTH,0,1,BigDecimal("-5.00"),"Transfer","Food","Transfer",merchant="Rule")
        val all=before.copy(deferredForecasts=before.transactions.take(2),rules=listOf(rule),draft=EntryDraft(0,transferTarget=1,merchant="Draft",merchantEdited=true))
        val clean=InternalPartyCleanup.clean(all)
        assertTrue(clean.deferredForecasts.all { it.merchant.isEmpty() });assertEquals("",clean.rules.single().merchant);assertEquals("",clean.draft!!.merchant)
        assertFalse(InternalPartyCleanup.execute(clean,backup={fail("No repeat backup")},current={clean},replace={fail("No repeat write")}))
    }
}
