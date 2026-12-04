package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.repository.DesktopAppPaths
import com.example.notification.DesktopNotificationManager
import com.example.notification.NotificationType
import com.example.ui.components.CustomizeAppearanceCard
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPill
import com.example.ui.components.GlassTier
import com.example.ui.components.glassSurface
import com.example.ui.theme.AppearanceSettings

@Composable
fun SettingsScreen(
    appearance: AppearanceSettings = AppearanceSettings(),
    onUpdateAppearance: (AppearanceSettings) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var dailyNotificationEnabled by remember {
        mutableStateOf(DesktopNotificationManager.isReminderEnabled(NotificationType.DAILY_9PM))
    }
    var thursdayNotificationEnabled by remember {
        mutableStateOf(DesktopNotificationManager.isReminderEnabled(NotificationType.WEEKLY_THURSDAY))
    }
    var monthly21NotificationEnabled by remember {
        mutableStateOf(DesktopNotificationManager.isReminderEnabled(NotificationType.MONTHLY_21ST))
    }

    val storagePath = remember { DesktopAppPaths.dataDir.absolutePath }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("settings_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                cornerRadius = 18.dp,
                tier = GlassTier.CHROME
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Text(
                        text = "Settings & Preferences",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Personalize appearance, automated desktop notifications, and local storage",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            CustomizeAppearanceCard(
                appearance = appearance,
                onUpdateAppearance = onUpdateAppearance
            )
        }

        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                cornerRadius = 18.dp,
                tier = GlassTier.CARD,
                accentColor = Color(0xFF10B981)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .glassSurface(
                                    shape = CircleShape,
                                    cornerRadiusDp = 22.dp,
                                    tier = GlassTier.ACCENT,
                                    accentColor = Color(0xFF10B981),
                                    shadowElevation = 0.dp
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF10B981)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Local Desktop Storage",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Instant 0ms responsiveness • 100% private & offline",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF10B981)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "All your planner slots, weekly tasks, day plans, and preferences are stored locally on this computer at:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    GlassPill(shape = RoundedCornerShape(10.dp)) {
                        Text(
                            text = storagePath,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                cornerRadius = 18.dp,
                tier = GlassTier.CARD,
                accentColor = MaterialTheme.colorScheme.secondary
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .glassSurface(
                                    shape = CircleShape,
                                    cornerRadiusDp = 22.dp,
                                    tier = GlassTier.ACCENT,
                                    accentColor = MaterialTheme.colorScheme.secondary,
                                    shadowElevation = 0.dp
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Automated Desktop Reminders",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Daily 9 PM, Thursday & 21st monthly reminders",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    NotificationItemRow(
                        title = "Day's Task Review (9:00 PM)",
                        description = "Reminds you every evening at 9 PM to review your tasks and status remarks.",
                        checked = dailyNotificationEnabled,
                        switchTestTag = "switch_daily_reminder",
                        onCheckedChange = { enabled ->
                            dailyNotificationEnabled = enabled
                            DesktopNotificationManager.setReminderEnabled(NotificationType.DAILY_9PM, enabled)
                        },
                        onTestTrigger = {
                            DesktopNotificationManager.showNotification(NotificationType.DAILY_9PM)
                        }
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    NotificationItemRow(
                        title = "Weekly Reminder (Every Thursday)",
                        description = "Triggers a weekly productivity check-in to review your weekly bar chart.",
                        checked = thursdayNotificationEnabled,
                        switchTestTag = "switch_thursday_reminder",
                        onCheckedChange = { enabled ->
                            thursdayNotificationEnabled = enabled
                            DesktopNotificationManager.setReminderEnabled(NotificationType.WEEKLY_THURSDAY, enabled)
                        },
                        onTestTrigger = {
                            DesktopNotificationManager.showNotification(NotificationType.WEEKLY_THURSDAY)
                        }
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    NotificationItemRow(
                        title = "Monthly Milestone (21st Date)",
                        description = "Notifies on the 21st of every month to inspect your monthly pie chart.",
                        checked = monthly21NotificationEnabled,
                        switchTestTag = "switch_monthly21_reminder",
                        onCheckedChange = { enabled ->
                            monthly21NotificationEnabled = enabled
                            DesktopNotificationManager.setReminderEnabled(NotificationType.MONTHLY_21ST, enabled)
                        },
                        onTestTrigger = {
                            DesktopNotificationManager.showNotification(NotificationType.MONTHLY_21ST)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun NotificationItemRow(
    title: String,
    description: String,
    checked: Boolean,
    switchTestTag: String,
    onCheckedChange: (Boolean) -> Unit,
    onTestTrigger: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .glassSurface(
                shape = RoundedCornerShape(14.dp),
                cornerRadiusDp = 14.dp,
                tier = GlassTier.NESTED
            )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(text = description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    modifier = Modifier.testTag(switchTestTag)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            GlassPill(
                shape = RoundedCornerShape(10.dp),
                accentColor = MaterialTheme.colorScheme.primary,
                isSelected = true,
                modifier = Modifier
                    .align(Alignment.End)
                    .minimumInteractiveComponentSize()
                    .clickable { onTestTrigger() }
                    .testTag("test_${title.take(10)}")
            ) {
                Text(
                    text = "Test Notification Now",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }
    }
}
