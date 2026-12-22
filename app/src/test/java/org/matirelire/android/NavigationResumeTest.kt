package org.matirelire.android

import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject
import java.time.YearMonth

class NavigationResumeTest {
    private class Store {
        var bytes: ByteArray? = null
        var passed: ByteArray? = null
        fun put(value: ByteArray) { passed = value; bytes = value.copyOf() }
        fun get() = bytes?.copyOf()
    }
    private fun newModel() = DemoViewModel().apply { initialize(emptyList()) }

    @Test fun unavailableScrollCannotPreventLockOrRestoreAnOldAccount() {
        val model=newModel();val data=model.exportData();val resume=NavigationResume()
        model.account.intValue=1;model.destination.intValue=1
        model.operationsScrollPosition={throw IllegalStateException("disposed fixture")}
        var wrote=false;var read=false
        resume.capture(model) { wrote=true }
        assertFalse(wrote)
        model.clearSensitive();model.restoreData(data)
        resume.restore(model) { read=true;null }
        assertFalse(read);assertEquals(1,model.account.intValue);assertEquals(1,model.destination.intValue)
    }
    @Test fun navigationSurvivesSensitiveClearAndModelRestore() {
        val model = newModel()
        val data = model.exportData()
        val navigation = NavigationResume(); val store = Store()
        val period = AccountPeriod(YearMonth.of(2024, 2), PeriodScope.RANGE, false,
            java.time.LocalDate.of(2024, 2, 1), java.time.LocalDate.of(2024, 2, 29))
        val advanced = AdvancedSearch(logic = SearchLogic.NONE, cheque = "0012", payment = "Card")
        model.advancedSearch = advanced
        model.beginAdvancedSearch(java.util.Locale.US)
        model.account.intValue = 1; model.destination.intValue = 1
        model.accountPeriod = period; model.searchQuery = "Fixture query"
        model.operationsMenu = OperationsMenu.SEARCH; model.clearingFilter = ClearingFilter.UNCLEARED
        model.operationsScrollPosition = { 12 to 34 }
        navigation.capture(model, store::put)
        assertTrue(store.passed!!.all { it == 0.toByte() })
        model.clearSensitive()
        assertEquals("", model.searchQuery)
        assertEquals(AdvancedSearch(), model.advancedSearch)
        assertNull(model.advancedSearchDraft)
        assertNull(model.operationsScrollPosition)
        assertNull(model.pendingOperationsScroll)
        model.restoreData(data)
        navigation.restore(model, store::get)
        assertEquals(1, model.account.intValue); assertEquals(1, model.destination.intValue)
        assertEquals(period, model.accountPeriod); assertEquals("Fixture query", model.searchQuery)
        assertEquals(advanced, model.advancedSearch)
        assertNull(model.advancedSearchDraft)
        assertEquals(OperationsMenu.SEARCH, model.operationsMenu)
        assertEquals(ClearingFilter.UNCLEARED, model.clearingFilter)
        assertEquals(12 to 34, model.pendingOperationsScroll)
    }
    @Test fun draftAccountTakesPriorityOverSavedSelection() {
        val model = newModel(); val store = Store(); val navigation = NavigationResume()
        model.account.intValue = 1
        navigation.capture(model, store::put)
        val data = model.exportData().copy(draft = EntryDraft(account = 0))
        model.clearSensitive(); model.restoreData(data); navigation.restore(model, store::get)
        assertEquals(0, model.account.intValue)
        assertEquals(0, model.draft!!.account)
    }
    @Test fun failedWriteNeverLoadsAnOlderAccountOrSensitiveCriteria() {
        val model = newModel(); val store = Store(); val navigation = NavigationResume()
        navigation.capture(model, store::put)
        model.account.intValue = 1; model.destination.intValue = 1; model.searchQuery = "New fixture"
        navigation.capture(model) { throw IllegalStateException() }
        val data = model.exportData(); model.clearSensitive(); model.restoreData(data)
        navigation.restore(model) { fail("Must not read obsolete navigation"); store.get() }
        assertEquals(1, model.account.intValue); assertEquals(1, model.destination.intValue)
        assertEquals("", model.searchQuery)
    }
    @Test fun malformedAndInvalidNavigationFallBackWithoutPartialFilters() {
        val store = Store(); val source = newModel()
        NavigationResume().capture(source, store::put)
        val valid = store.bytes!!.copyOf()
        for (invalid in listOf("broken".toByteArray(), JSONObject(valid.toString(Charsets.UTF_8)).put("account", 99).toString().toByteArray(),
            JSONObject(valid.toString(Charsets.UTF_8)).put("index", -1).toString().toByteArray())) {
            val target = newModel()
            NavigationResume().restore(target) { invalid.copyOf() }
            assertEquals(0, target.account.intValue); assertEquals("", target.searchQuery)
            assertNull(target.pendingOperationsScroll)
        }
    }
    @Test fun oldNavigationWithoutAdvancedCriteriaStillRestores() {
        val store = Store(); val source = newModel()
        source.searchQuery = "Old fixture"
        NavigationResume().capture(source, store::put)
        val old = JSONObject(store.bytes!!.toString(Charsets.UTF_8))
        old.remove("advanced"); old.remove("from"); old.remove("until")
        val target = newModel()
        NavigationResume().restore(target) { old.toString().toByteArray() }
        assertEquals("Old fixture", target.searchQuery)
        assertEquals(AdvancedSearch(), target.advancedSearch)
    }

    @Test fun malformedAdvancedCriteriaCannotPartiallyRestoreNavigation() {
        val store = Store(); val source = newModel()
        source.searchQuery = "Private fixture"
        NavigationResume().capture(source, store::put)
        val bad = JSONObject(store.bytes!!.toString(Charsets.UTF_8))
        bad.getJSONObject("advanced").put("cheque", "x".repeat(41))
        val target = newModel()
        NavigationResume().restore(target) { bad.toString().toByteArray() }
        assertEquals("", target.searchQuery)
        assertEquals(AdvancedSearch(), target.advancedSearch)
        assertNull(target.pendingOperationsScroll)
    }

    @Test fun resetDropsPreviousVaultNavigation() {
        val model = newModel(); val store = Store(); val navigation = NavigationResume()
        model.account.intValue = 1; model.searchQuery = "Fixture"
        navigation.capture(model, store::put)
        navigation.reset(store::put)
        model.clearSensitive(); model.restoreData(newModel().exportData())
        navigation.restore(model, store::get)
        assertEquals(0, model.account.intValue); assertEquals("", model.searchQuery)
        assertEquals(0, store.bytes!!.size)
    }
}
