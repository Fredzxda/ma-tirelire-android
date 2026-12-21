package org.matirelire.android

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.net.Uri
import java.time.LocalDate
import java.time.ZonedDateTime

/** No vault access, financial extras or application preferences in the background. */
internal object ReminderDelivery {
    const val OPEN = "org.matirelire.android.OPEN_REMINDERS"
    fun openTarget(intent: Intent?): String? = intent?.takeIf { it.action == OPEN }?.data
        ?.takeIf { it.scheme == "matirelire-reminder" && it.host == "open" }?.lastPathSegment
    fun openIntent(context: Context, target: String) = Intent(context, MainActivity::class.java)
        .setAction(OPEN).setData(Uri.parse("matirelire-reminder://open/$target"))
        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    private const val CHANNEL = "private-reminders"
    private const val ACTION = "org.matirelire.android.PRIVATE_REMINDER"
    private const val FIRST_REQUEST = 8100
    private const val NOTIFICATION = 8100
    fun channel(context: Context) {
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.alert_channel), NotificationManager.IMPORTANCE_DEFAULT)
                .apply { lockscreenVisibility = Notification.VISIBILITY_SECRET })
    }
    fun available(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java)
        return (Build.VERSION.SDK_INT < 33 || context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            manager.areNotificationsEnabled() && manager.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
    }
    fun notification(context: Context, target: String = LocalDate.now().toString()): Notification {
        val open = PendingIntent.getActivity(context, NOTIFICATION,
            openIntent(context, target),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(context, CHANNEL).setSmallIcon(R.drawable.ic_reminder)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(context.getString(R.string.alert_notification))
            .setVisibility(Notification.VISIBILITY_SECRET).setCategory(Notification.CATEGORY_REMINDER)
            .setAutoCancel(true).setOnlyAlertOnce(true).setContentIntent(open).build()
    }
    private const val GATE = "org.matirelire.android.REMINDER_DAY_DELIVERED"
    private fun gateIntent(context: Context, day: LocalDate) = Intent(context, ReminderReceiver::class.java)
        .setAction(GATE).setData(Uri.parse("matirelire-reminder://delivered/$day"))
    fun deliveredToday(context: Context, day: LocalDate = LocalDate.now()): Boolean =
        PendingIntent.getBroadcast(context, NOTIFICATION, gateIntent(context, day), PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE) != null
    fun rememberDelivery(context: Context, day: LocalDate = LocalDate.now()) {
        val token = PendingIntent.getBroadcast(context, NOTIFICATION, gateIntent(context, day), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        context.getSystemService(AlarmManager::class.java).set(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + 48L * 60 * 60 * 1000, token)
    }
    fun post(context: Context, scheduled: Boolean = false, target: String = LocalDate.now().toString()) {
        channel(context)
        if (!available(context)) return
        if (scheduled && deliveredToday(context)) return
        try {
            context.getSystemService(NotificationManager::class.java).notify(NOTIFICATION, notification(context, target))
            if (scheduled) {
                // Generic delivery-day latch held by Android, not a financial cache or a vault key.
                rememberDelivery(context)
            }
        }
        catch (_: SecurityException) { /* Permission can be revoked between the check and delivery. */ }
    }
    fun releaseDay(context: Context, intent: Intent) {
        PendingIntent.getBroadcast(context, NOTIFICATION, intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)?.let {
            context.getSystemService(AlarmManager::class.java).cancel(it); it.cancel()
        }
    }
    fun cancelSchedule(context: Context) { cancel(context); clearNotification(context) }
    private fun intent(context: Context) = Intent(context, ReminderReceiver::class.java).setAction(ACTION)
    fun clearNotification(context: Context) { context.getSystemService(NotificationManager::class.java).cancel(NOTIFICATION) }
    private fun cancel(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        repeat(30) { slot ->
            PendingIntent.getBroadcast(context, FIRST_REQUEST + slot, intent(context), PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)?.let {
                alarms.cancel(it); it.cancel()
            }
        }
    }
    fun replace(context: Context, days: List<LocalDate>, settings: AlertSettings, now: ZonedDateTime = ZonedDateTime.now()) {
        require(days.size <= 30 && days.distinct().size == days.size)
        cancel(context)
        if (!settings.enabled || days.isEmpty() || !available(context)) { clearNotification(context); return }
        channel(context)
        val alarms = context.getSystemService(AlarmManager::class.java)
        try {
            days.forEachIndexed { index, day ->
                if (deliveredToday(context, day)) return@forEachIndexed
                // Never re-send today after its preferred time on every unlock. In-app review remains available.
                val preferred = day.atTime(settings.hour, settings.minute).atZone(now.zone)
                if (preferred <= now) return@forEachIndexed
                val instant = preferred
                val pending = PendingIntent.getBroadcast(context, FIRST_REQUEST + index,
                    intent(context).putExtra("reminderDay", day.toString()), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, instant.toInstant().toEpochMilli(), pending)
            }
        } catch (e: RuntimeException) { cancel(context); throw e }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            "org.matirelire.android.PRIVATE_REMINDER" -> ReminderDelivery.post(context, scheduled = true,
                target = intent.getStringExtra("reminderDay") ?: LocalDate.now().toString())
            "org.matirelire.android.REMINDER_DAY_DELIVERED" -> ReminderDelivery.releaseDay(context, intent)
        }
    }
}
