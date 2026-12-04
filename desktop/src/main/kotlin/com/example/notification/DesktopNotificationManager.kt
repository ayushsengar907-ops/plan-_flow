package com.example.notification

import com.example.data.repository.DesktopSettingsStore
import java.awt.Image
import java.awt.SystemTray
import java.awt.Toolkit
import java.awt.TrayIcon
import java.util.Calendar
import java.util.Date
import java.util.Timer
import java.util.TimerTask
import javax.imageio.ImageIO

enum class NotificationType(
    val title: String,
    val message: String,
    val id: Int,
    val prefKey: String
) {
    DAILY_9PM(
        title = "Evening Planner Review",
        message = "It's 9:00 PM! Review your accomplishments today and prepare tomorrow's columns.",
        id = 1001,
        prefKey = "daily_reminder"
    ),
    WEEKLY_THURSDAY(
        title = "Thursday Momentum Check",
        message = "Thursday check-in! Review your weekly chart and finish your top priorities strong.",
        id = 1002,
        prefKey = "thursday_reminder"
    ),
    MONTHLY_21ST(
        title = "Monthly Milestone (21st)",
        message = "21st of the month! Check your monthly pie chart and celebrate your productivity progress.",
        id = 1003,
        prefKey = "monthly21_reminder"
    )
}

object DesktopNotificationManager {
    private val timer = Timer("PlanFlowReminderTimer", true)
    private val scheduledTasks = mutableMapOf<NotificationType, TimerTask>()
    private var trayIcon: TrayIcon? = null

    var onBannerNotify: ((title: String, message: String) -> Unit)? = null

    fun isReminderEnabled(type: NotificationType): Boolean {
        return DesktopSettingsStore.getBoolean(type.prefKey, true)
    }

    fun setReminderEnabled(type: NotificationType, enabled: Boolean) {
        DesktopSettingsStore.putBoolean(type.prefKey, enabled)
        if (enabled) {
            scheduleReminder(type)
        } else {
            cancelReminder(type)
        }
    }

    fun scheduleAllReminders() {
        NotificationType.entries.forEach { type ->
            if (isReminderEnabled(type)) {
                scheduleReminder(type)
            } else {
                cancelReminder(type)
            }
        }
    }

    @Synchronized
    fun scheduleReminder(type: NotificationType) {
        cancelReminder(type)
        val nextTriggerMillis = computeNextTriggerMillis(type, System.currentTimeMillis())
        val task = object : TimerTask() {
            override fun run() {
                if (isReminderEnabled(type)) {
                    showNotification(type)
                    scheduleReminder(type)
                }
            }
        }
        scheduledTasks[type] = task
        timer.schedule(task, Date(nextTriggerMillis))
    }

    @Synchronized
    fun cancelReminder(type: NotificationType) {
        scheduledTasks.remove(type)?.cancel()
    }

    fun showNotification(type: NotificationType): Boolean {
        onBannerNotify?.invoke(type.title, type.message)
        return try {
            if (SystemTray.isSupported()) {
                val icon = ensureTrayIcon()
                if (icon != null) {
                    icon.displayMessage(type.title, type.message, TrayIcon.MessageType.INFO)
                    return true
                }
            }
            false
        } catch (_: Exception) {
            false
        }
    }

    @Synchronized
    private fun ensureTrayIcon(): TrayIcon? {
        trayIcon?.let { return it }
        if (!SystemTray.isSupported()) return null
        return runCatching {
            val tray = SystemTray.getSystemTray()
            val image: Image = Thread.currentThread().contextClassLoader
                .getResourceAsStream("icon/planflow.png")
                ?.use { ImageIO.read(it) }
                ?: Toolkit.getDefaultToolkit().createImage(ByteArray(0))
            val icon = TrayIcon(image, "PlanFlow").apply {
                isImageAutoSize = true
            }
            tray.add(icon)
            trayIcon = icon
            icon
        }.getOrNull()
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
