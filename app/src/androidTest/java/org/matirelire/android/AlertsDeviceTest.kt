package org.matirelire.android

import android.app.Notification
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import java.math.BigDecimal
import java.time.LocalDate
import org.junit.*
import org.junit.Assert.*

class AlertsDeviceTest {
    @get:Rule val ui=createAndroidComposeRule<androidx.activity.ComponentActivity>()
    @Test fun notificationListIsScopedAndShowsHandledDeletedAndMissingStates() {
        val m=DemoViewModel().apply {
            initialize(listOf(
                DemoTransaction(1,0,"Linked fixture",BigDecimal("-1.00"),"Food","Card",LocalDate.now().toString()),
                DemoTransaction(2,0,"Unrelated fixture",BigDecimal("-2.00"),"Food","Card",LocalDate.now().toString()),
                DemoTransaction(3,0,"Already cleared fixture",BigDecimal("-3.00"),"Food","Card",LocalDate.now().toString(),cleared=true)))
            ensureAccountNames(listOf("Current","Savings"))
        }
        var target by androidx.compose.runtime.mutableStateOf<List<ReminderLink>?>(listOf(ReminderLink(id=1),ReminderLink(id=99),ReminderLink(id=3)))
        var opened=0
        ui.runOnUiThread {ui.activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)}
        ui.setContent {MaterialTheme {NotificationReminders(m,target,{}, {opened++})}}
        ui.onNodeWithText("Unrelated fixture",substring=true).assertDoesNotExist()
        ui.onNodeWithText("Already cleared fixture",substring=true).assertDoesNotExist()
        ui.onNodeWithText(ui.activity.getString(R.string.reminder_unclear)).assertDoesNotExist()
        ui.onNodeWithText(ui.activity.getString(R.string.reminder_deleted)).performScrollTo().assertIsDisplayed()
        ui.onNodeWithTag("reminder-open-0").performScrollTo().performClick()
        ui.runOnIdle {assertEquals(1L,m.draft?.editingId);assertEquals(1,opened);m.cancelEntry();target=listOf(ReminderLink(id=1),ReminderLink(id=3))}
        ui.onNodeWithTag("reminder-clear-0").performScrollTo().performClick()
        ui.onNodeWithText(ui.activity.getString(R.string.reminder_nothing_to_do)).performScrollTo().assertIsDisplayed()
        ui.onNodeWithTag("reminder-open-0").assertDoesNotExist()
        ui.onNodeWithText(ui.activity.getString(R.string.reminder_unclear)).assertDoesNotExist()
        ui.runOnIdle {
            assertFalse(m.transactions.single {it.id==2L}.cleared)
            val first=ReminderDelivery.openIntent(ui.activity,"2026-12-19")
            val second=ReminderDelivery.openIntent(ui.activity,"2026-12-20")
            assertEquals("2026-12-19",ReminderDelivery.openTarget(first))
            assertEquals("2026-12-20",ReminderDelivery.openTarget(second))
            assertFalse(first.filterEquals(second));assertNull(first.extras)
            assertNull(ReminderDelivery.openTarget(android.content.Intent()))
            m.deleteEntry(1);target=null
        }
        ui.onNodeWithText(ui.activity.getString(R.string.reminder_unavailable)).performScrollTo().assertIsDisplayed()
    }
    @Test fun manualEntryCanUnclearWithoutExposingThatActionInReminders() {
        val m=DemoViewModel().apply {
            initialize(listOf(DemoTransaction(1,0,"Cleared fixture",BigDecimal("-1.00"),"Food","Card",LocalDate.now().toString(),cleared=true)))
            ensureAccountNames(listOf("Current","Savings"));editEntry(1,java.util.Locale.US)
        }
        ui.runOnUiThread {ui.activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)}
        ui.setContent {MaterialTheme {Column {m.draft?.let {EntryBankFields(m,it)}}}}
        ui.onNodeWithTag("entry-unclear").performClick()
        ui.runOnIdle {assertFalse(m.transactions.single().cleared);assertEquals(1L,m.draft?.editingId)}
        ui.onNodeWithTag("entry-unclear").assertDoesNotExist()
    }
    @Test fun settingsStayReachableAndNotificationContainsNoFinancialData() {
        val old=ui.activity
        if(old.resources.configuration.orientation!=Configuration.ORIENTATION_LANDSCAPE) {
            ui.runOnUiThread { old.requestedOrientation=ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
            ui.waitUntil(10000) { ui.activity !== old && ui.activity.resources.configuration.orientation==Configuration.ORIENTATION_LANDSCAPE && ui.activity.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED) }
        }
        ui.runOnUiThread {ui.activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)}
        val m=DemoViewModel().apply {
            initialize(listOf(DemoTransaction(1,0,"Private fixture",BigDecimal("-1.00"),"Food","Card",LocalDate.now().plusDays(1).toString())))
            ensureAccountNames(listOf("Private account","Savings"))
        }
        var closeCount=0
        ui.setContent {MaterialTheme {AlertsDialog(m,false,{}, {}, {},false) {closeCount++}}}
        ui.onNodeWithTag("alerts-enabled").performScrollTo().performClick()
        ui.onNodeWithTag("alerts-days").performScrollTo().performClick()
        ui.onNodeWithTag("alerts-days-7").performClick()
        ui.onNodeWithTag("alerts-threshold").performScrollTo().performTextInput("invalid")
        ui.onNodeWithTag("alerts-threshold-save").performScrollTo().performClick()
        ui.onNodeWithText(ui.activity.getString(R.string.alert_invalid_threshold)).performScrollTo().assertIsDisplayed()
        ui.onNodeWithTag("alerts-threshold").performScrollTo().performTextClearance()
        ui.onNodeWithTag("alerts-threshold").performTextInput("-10")
        ui.onNodeWithTag("alerts-threshold-save").performScrollTo().performClick()
        ui.onNodeWithTag("alerts-close").performScrollTo().assertIsDisplayed()
        ui.runOnIdle {
            assertTrue(m.alertSettings.enabled);assertEquals(7,m.alertSettings.leadDays)
            assertEquals("-10",m.alertSettings.thresholds[0])
            val n=ReminderDelivery.notification(ui.activity)
            assertEquals(Notification.VISIBILITY_SECRET,n.visibility)
            assertTrue(n.contentIntent.isImmutable)
            assertEquals(ui.activity.getString(R.string.alert_notification),n.extras.getCharSequence(Notification.EXTRA_TEXT).toString())
            assertEquals(ui.activity.getString(R.string.app_name),n.extras.getCharSequence(Notification.EXTRA_TITLE).toString())
            assertFalse(n.extras.toString().contains("Private"));assertNull(n.actions)
            // A synthetic delivery-day marker, unrelated to the user's real notification days.
            val fakeDay=LocalDate.of(2000,1,1)
            val fakeIntent=android.content.Intent(ui.activity,ReminderReceiver::class.java)
                .setAction("org.matirelire.android.REMINDER_DAY_DELIVERED")
                .setData(android.net.Uri.parse("matirelire-reminder://delivered/$fakeDay"))
            try {
                assertFalse(ReminderDelivery.deliveredToday(ui.activity,fakeDay))
                ReminderDelivery.rememberDelivery(ui.activity,fakeDay)
                assertTrue(ReminderDelivery.deliveredToday(ui.activity,fakeDay))
                assertFalse(ReminderDelivery.deliveredToday(ui.activity,fakeDay.plusDays(1)))
            } finally {ReminderDelivery.releaseDay(ui.activity,fakeIntent)}
            assertFalse(ReminderDelivery.deliveredToday(ui.activity,fakeDay))
            assertEquals(1,m.transactions.size);assertFalse(m.transactions.single().cleared)
        }
        ui.onNodeWithTag("alerts-close").performClick();ui.runOnIdle {assertEquals(1,closeCount)}
        ui.runOnUiThread {ui.activity.requestedOrientation=ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED}
    }
}
