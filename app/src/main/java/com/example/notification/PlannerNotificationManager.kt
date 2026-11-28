package com.example.notification

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import java.util.Calendar

enum class NotificationType(
    val title: String,
    val message: String,
    val id: Int,
    val prefKey: String,
    val action: String
) {
    DAILY_9PM(
        title = "Evening Planner Review \uD83C\uDF19",
        message = "It's 9:00 PM! Review your accomplishments today and prepare tomorrow's columns.",
        id = 1001,
        prefKey = "daily_reminder",
        action = "com.aistudio.planner.ACTION_DAILY_9PM"
    ),
    WEEKLY_THURSDAY(
        title = "Thursday Momentum Check \uD83D\uDCCA",
        message = "Thursday check-in! Review your weekly chart and finish your top priorities strong.",
        id = 1002,
        prefKey = "thursday_reminder",
        action = "com.aistudio.planner.ACTION_WEEKLY_THURSDAY"
    ),
    MONTHLY_21ST(
        title = "Monthly Milestone (21st) \uD83D\uDCC5",
        message = "21st of the month! Check your monthly pie chart and celebrate your productivity progress.",
        id = 1003,
        prefKey = "monthly21_reminder",
        action = "com.aistudio.planner.ACTION_MONTHLY_21ST"
    )
}

class PlannerNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val typeName = intent?.getStringExtra("NOTIFICATION_TYPE")
        val type = when {
            typeName != null -> runCatching { NotificationType.valueOf(typeName) }.getOrNull()
            intent?.action != null -> NotificationType.entries.firstOrNull { it.action == intent.action }
            else -> null
        } ?: NotificationType.DAILY_9PM

        if (!PlannerNotificationManager.isReminderEnabled(context, type)) {
            PlannerNotificationManager.cancelReminder(context, type)
            return
        }

        PlannerNotificationManager.showNotification(context, type)

        // Reschedule monthly 21st reminder for next month's exact 21st calendar date
        if (type == NotificationType.MONTHLY_21ST) {
            PlannerNotificationManager.scheduleReminder(context, NotificationType.MONTHLY_21ST)
        }
    }
}

object PlannerNotificationManager {
    const val CHANNEL_ID = "planflow_reminders_channel"
    const val SETTINGS_PREFS_NAME = "planflow_settings"
    private const val CHANNEL_NAME = "PlanFlow Reminders"
    private const val TAG = "NotificationManager"

    fun isReminderEnabled(context: Context, type: NotificationType): Boolean {
        val prefs = context.getSharedPreferences(SETTINGS_PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(type.prefKey, true)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Daily, weekly and monthly productivity notifications"
                enableVibration(true)
            }
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    @SuppressLint("MissingPermission")
    fun showNotification(context: Context, type: NotificationType): Boolean {
        createNotificationChannel(context)
        if (!hasNotificationPermission(context)) {
            Log.w(TAG, "Skipping notification ${type.name}: notification permission is not granted")
            return false
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            type.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(type.title)
            .setContentText(type.message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(type.message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(type.id, notification)
            Log.d(TAG, "Notification posted: ${type.title}")
            true
        } catch (e: SecurityException) {
            Log.w(TAG, "SecurityException posting notification: ${e.message}")
            false
        }
    }

    fun scheduleAllReminders(context: Context) {
        createNotificationChannel(context)
        NotificationType.entries.forEach { type ->
            if (isReminderEnabled(context, type)) {
                scheduleReminder(context, type)
            } else {
                cancelReminder(context, type)
            }
        }
    }

    fun scheduleReminder(context: Context, type: NotificationType) {
        createNotificationChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildReminderPendingIntent(context, type)
        val triggerAtMillis = computeNextTriggerMillis(type, System.currentTimeMillis())

        try {
            when (type) {
                NotificationType.DAILY_9PM -> {
                    alarmManager.setInexactRepeating(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        AlarmManager.INTERVAL_DAY,
                        pendingIntent
                    )
                }
                NotificationType.WEEKLY_THURSDAY -> {
                    alarmManager.setInexactRepeating(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        AlarmManager.INTERVAL_DAY * 7,
                        pendingIntent
                    )
                }
                NotificationType.MONTHLY_21ST -> {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                }
            }
            Log.d(TAG, "Scheduled ${type.name} for $triggerAtMillis")
        } catch (e: Exception) {
            Log.w(TAG, "Could not schedule ${type.name}: ${e.message}")
        }
    }

    fun cancelReminder(context: Context, type: NotificationType) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildReminderPendingIntent(context, type)
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
        Log.d(TAG, "Cancelled alarm for ${type.name}")
    }

    private fun buildReminderPendingIntent(context: Context, type: NotificationType): PendingIntent {
        val intent = Intent(context, PlannerNotificationReceiver::class.java).apply {
            action = type.action
            putExtra("NOTIFICATION_TYPE", type.name)
        }
        return PendingIntent.getBroadcast(
            context,
            type.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    internal fun computeNextTriggerMillis(type: NotificationType, nowMillis: Long): Long {
        val target = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        when (type) {
            NotificationType.DAILY_9PM -> {
                target.set(Calendar.HOUR_OF_DAY, 21)
                target.set(Calendar.MINUTE, 0)
                if (target.timeInMillis <= nowMillis) {
                    target.add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            NotificationType.WEEKLY_THURSDAY -> {
                target.set(Calendar.DAY_OF_WEEK, Calendar.THURSDAY)
                target.set(Calendar.HOUR_OF_DAY, 10)
                target.set(Calendar.MINUTE, 0)
                if (target.timeInMillis <= nowMillis) {
                    target.add(Calendar.WEEK_OF_YEAR, 1)
                }
            }
            NotificationType.MONTHLY_21ST -> {
                target.set(Calendar.DAY_OF_MONTH, 21)
                target.set(Calendar.HOUR_OF_DAY, 10)
                target.set(Calendar.MINUTE, 0)
                if (target.timeInMillis <= nowMillis) {
                    target.add(Calendar.MONTH, 1)
                    target.set(Calendar.DAY_OF_MONTH, 21)
                }
            }
        }
        return target.timeInMillis
    }
}
