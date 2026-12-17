package org.matirelire.android

import java.math.BigDecimal
import java.time.LocalDate
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class AlertsIntegrationTest {
    private fun model()=DemoViewModel().apply {
        initialize(listOf(DemoTransaction(1,0,"Fixture",BigDecimal("-1.00"),"Food","Card",LocalDate.of(2026,12,17).toString())))
        ensureAccountNames(listOf("Current","Savings"))
    }
    @Test fun encryptedSnapshotRoundTripDefaultsAndMalformedSettings() {
        val m=model()
        val settings=AlertSettings(enabled=true,leadDays=7,hour=20,minute=15,thresholds=mapOf(0 to "-50.5"))
        assertTrue(m.setAlertSettings(settings))
        val bytes=SnapshotCodec.encode(m.exportData())
        assertEquals(23,JSONObject(String(bytes)).getInt("schema"))
        val restored=SnapshotCodec.decode(bytes)
        assertEquals(settings,restored.alertSettings)
        m.restoreData(restored);assertEquals(settings,m.alertSettings)
        val json=JSONObject(String(bytes));json.getJSONObject("alertSettings").put("thresholds",JSONObject().put("5","1"))
        assertTrue(runCatching {SnapshotCodec.decode(json.toString().toByteArray())}.isFailure)
        val old=SnapshotCodec.encode(m.exportData().copy(alertSettings=AlertSettings()))
        assertEquals(AlertSettings(),SnapshotCodec.decode(old).alertSettings)
        m.clearSensitive();assertEquals(AlertSettings(),m.alertSettings)
    }
    @Test fun accountDeletionRemapsThresholdsAndArchiveRetainsTheirConfiguration() {
        val m=model();val settings=AlertSettings(enabled=true,thresholds=mapOf(0 to "10",1 to "20"))
        assertTrue(m.setAlertSettings(settings));assertTrue(m.archiveAccount(1))
        assertEquals(settings,m.alertSettings);assertTrue(m.unarchiveAccount(1))
        assertTrue(m.deleteAccount(0));assertEquals(mapOf(0 to "20"),m.alertSettings.thresholds)
        SnapshotCodec.encode(m.exportData())
        var changes=0;m.onChange={changes++}
        assertFalse(m.setAlertSettings(m.alertSettings.copy(thresholds=mapOf(3 to "0"))))
        assertEquals(0,changes);assertEquals(mapOf(0 to "20"),m.alertSettings.thresholds)
    }
}
