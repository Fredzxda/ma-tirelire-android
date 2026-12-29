package org.matirelire.android

import java.math.BigDecimal
import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.*
import org.junit.Test

class PartiesTest {
    private val date=LocalDate.of(2026,12,6)
    private fun row(id: Long, name: String, income: Boolean = false) = DemoTransaction(id,0,"History",BigDecimal(if(income) "25.75" else "-25.75"),"Food","Card",date.toString(),merchant=name)
    private fun model()=DemoViewModel().apply {
        initialize(listOf(row(1,"Employeur",true),row(2,"Épicerie"),row(3,"épicerie")))
        ensureAccountNames(listOf("Current","Savings"));ensureTransferPayment("Transfer");beginEntry(date)
    }
    @Test fun partySuggestionsAreIndependentDeduplicatedAndAcceptIncomeSources() {
        val m=model();m.changeParty("em")
        assertEquals(listOf("Employeur"),PartySuggestions.find(m.transactions,m.draft!!))
        val before=m.draft!!;m.selectParty("Employeur")
        assertEquals(before.copy(merchant="Employeur",merchantEdited=true),m.draft)
        assertEquals("",m.draft!!.description);assertEquals("",m.draft!!.category);assertEquals("Card",m.draft!!.payment)
        m.changeParty("epi");assertEquals(listOf("épicerie"),PartySuggestions.find(m.transactions,m.draft!!))
        m.changeParty("");assertTrue(PartySuggestions.find(m.transactions,m.draft!!).isEmpty())
    }
    @Test fun internalTransferCannotCopyAThirdPartyOrGenerateOne() {
        val m=model();m.updateDraft(m.draft!!.copy(description="Internal",merchant="Ignore",amount="5",payment="Transfer",transferTarget=1,repeatFrequency=RepeatFrequency.MONTH))
        assertEquals("",m.draft!!.merchant)
        assertTrue(PartySuggestions.find(m.transactions,m.draft!!).isEmpty())
        assertTrue(m.saveEntry(Locale.US,date.toString()))
        assertTrue(m.transactions.takeLast(2).all { it.merchant.isEmpty() })
        assertEquals("",m.rules.single().merchant)
        val next=Recurrences.generate(m.exportData(),date.plusMonths(1)).data
        assertTrue(next.transactions.takeLast(2).all { it.merchant.isEmpty() })
    }
    @Test fun legacyInternalPartyStaysEncryptedButIsNotExposedOrSuggested() {
        val m=model();m.updateDraft(m.draft!!.copy(description="Internal",amount="5",payment="Transfer",transferTarget=1))
        assertTrue(m.saveEntry(Locale.US,date.toString()))
        val legacy=m.exportData().copy(transactions=m.transactions.map { if(it.peerId!=null) it.copy(merchant="Legacy hidden") else it })
        m.restoreData(SnapshotCodec.decode(SnapshotCodec.encode(legacy)))
        val row=m.transactions.last();m.editEntry(row.id,Locale.US)
        assertEquals("",m.draft!!.merchant)
        m.changeDescription("History");m.selectDescription(3);assertEquals("",m.draft!!.merchant)
        m.updateDraft(m.draft!!.copy(amount="7"));assertTrue(m.saveEntry(Locale.US,date.toString()))
        assertTrue(m.transactions.takeLast(2).all { it.merchant=="Legacy hidden" })
        assertTrue(TransactionSearch.filter(m.transactions,"Legacy hidden").isEmpty())
        m.beginEntry(date);m.changeParty("Legacy");assertTrue(PartySuggestions.find(m.transactions,m.draft!!).isEmpty())
    }
    @Test fun searchAmountPrefixesAndClearingStatusCombineWithoutChangingRows() {
        val rows=listOf(row(1,"Employeur",true).copy(cleared=true),row(2,"Shop"),row(3,"Other").copy(amount=BigDecimal("-250.00")))
        assertEquals(rows,TransactionSearch.filter(rows,"25"))
        assertEquals(rows.take(2),TransactionSearch.filter(rows,"25,7"))
        assertEquals(rows.drop(1),TransactionSearch.filter(rows,"-25"))
        assertEquals(rows.take(1),TransactionSearch.filter(rows,"+25"))
        assertEquals(rows.take(1),TransactionSearch.filter(rows,"25",ClearingFilter.CLEARED))
        assertEquals(rows.drop(1),TransactionSearch.filter(rows,"",ClearingFilter.UNCLEARED))
        assertEquals(listOf(rows[1]),TransactionSearch.filter(rows,"Shop 25",ClearingFilter.UNCLEARED))
        assertEquals(BigDecimal("-250.00"),rows.last().amount)
    }
}
