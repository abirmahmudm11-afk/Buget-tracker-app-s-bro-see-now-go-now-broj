package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import java.util.Calendar

object SpendlyNotificationHelper {
    const val CHANNEL_BUDGET_ALERTS = "spendly_budget_alerts"
    const val CHANNEL_REMINDERS = "spendly_daily_reminders"
    private const val REMINDER_REQUEST_CODE = 4012
    private const val WEEKLY_DIGEST_NOTIFICATION_ID = 9003
    private const val DAILY_REMINDER_NOTIFICATION_ID = 9002
    private const val PREFS_NAME = "spendly_notification_prefs"
    private const val KEY_BUDGET_ALERTS = "budget_alerts_enabled"
    private const val KEY_WEEKLY_DIGEST = "weekly_digest_enabled"
    private const val KEY_DAILY_REMINDER = "daily_reminder_enabled"
    private const val KEY_POSTED_BUDGET_ALERT_IDS = "posted_budget_alert_ids"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isBudgetAlertsEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_BUDGET_ALERTS, true)

    fun isWeeklyDigestEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_WEEKLY_DIGEST, true)

    fun isDailyReminderEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_DAILY_REMINDER, false)

    fun setBudgetAlertsEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_BUDGET_ALERTS, enabled).apply()
        if (!enabled) {
            clearBudgetAlerts(context)
        }
    }

    fun setWeeklyDigestEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_WEEKLY_DIGEST, enabled).apply()
        if (!enabled) {
            runCatching { NotificationManagerCompat.from(context.applicationContext).cancel(WEEKLY_DIGEST_NOTIFICATION_ID) }
        }
    }

    fun syncPreferences(
        context: Context,
        budgetAlertsEnabled: Boolean,
        weeklyDigestEnabled: Boolean,
        dailyReminderEnabled: Boolean,
    ) {
        setBudgetAlertsEnabled(context, budgetAlertsEnabled)
        setWeeklyDigestEnabled(context, weeklyDigestEnabled)
        updateDailyReminderSchedule(context, dailyReminderEnabled)
    }

    fun clearBudgetAlerts(context: Context) {
        val p = prefs(context)
        val ids = p.getStringSet(KEY_POSTED_BUDGET_ALERT_IDS, emptySet()).orEmpty()
        val manager = NotificationManagerCompat.from(context.applicationContext)
        ids.forEach { rawId ->
            rawId.toIntOrNull()?.let { id ->
                runCatching { manager.cancel(id) }
            }
        }
        p.edit().remove(KEY_POSTED_BUDGET_ALERT_IDS).apply()
    }

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val alertChannel = NotificationChannel(
                CHANNEL_BUDGET_ALERTS,
                "Budget Alerts",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Alerts when monthly or category spending approaches or exceeds your budget."
            }

            val reminderChannel = NotificationChannel(
                CHANNEL_REMINDERS,
                "Daily & Weekly Reminders",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Gentle reminders to log daily expenses and review weekly cash flow."
            }

            manager.createNotificationChannel(alertChannel)
            manager.createNotificationChannel(reminderChannel)
        }
    }

    fun hasPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showBudgetAlertNotification(
        context: Context,
        title: String,
        body: String,
        notificationId: Int = (System.currentTimeMillis() % 100000).toInt(),
    ): Boolean {
        if (!isBudgetAlertsEnabled(context) || !hasPermission(context)) return false
        createChannels(context)

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_BUDGET_ALERTS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            val existingIds = prefs(context).getStringSet(KEY_POSTED_BUDGET_ALERT_IDS, emptySet()).orEmpty()
            val updatedIds = (existingIds + notificationId.toString()).toList().takeLast(30).toSet()
            prefs(context).edit().putStringSet(KEY_POSTED_BUDGET_ALERT_IDS, updatedIds).apply()
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun showReminderNotification(
        context: Context,
        title: String,
        body: String,
        notificationId: Int = 9001,
    ): Boolean {
        if (notificationId == DAILY_REMINDER_NOTIFICATION_ID && !isDailyReminderEnabled(context)) {
            return false
        }
        if (notificationId == WEEKLY_DIGEST_NOTIFICATION_ID && !isWeeklyDigestEnabled(context)) {
            return false
        }
        if (!hasPermission(context)) return false
        createChannels(context)

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun updateDailyReminderSchedule(context: Context, enabled: Boolean) {
        val appCtx = context.applicationContext
        prefs(appCtx).edit().putBoolean(KEY_DAILY_REMINDER, enabled).apply()
        val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(appCtx, SpendlyReminderReceiver::class.java)

        if (!enabled) {
            PendingIntent.getBroadcast(
                appCtx,
                REMINDER_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
            )?.let { existingPi ->
                alarmManager.cancel(existingPi)
                existingPi.cancel()
            }
            val cancelFallback = PendingIntent.getBroadcast(
                appCtx,
                REMINDER_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            alarmManager.cancel(cancelFallback)
            cancelFallback.cancel()
            runCatching { NotificationManagerCompat.from(appCtx).cancel(DAILY_REMINDER_NOTIFICATION_ID) }
            return
        }

        val pendingIntent = PendingIntent.getBroadcast(
            appCtx,
            REMINDER_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 20)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent,
        )
    }
}

class SpendlyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (!SpendlyNotificationHelper.isDailyReminderEnabled(context)) {
            SpendlyNotificationHelper.updateDailyReminderSchedule(context, false)
            return
        }
        SpendlyNotificationHelper.showReminderNotification(
            context = context,
            title = "Daily Check-In",
            body = "Take a quick moment to log today's expenses and keep your ledger current.",
            notificationId = 9002,
        )
    }
}
