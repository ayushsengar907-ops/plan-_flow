package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.notification.NotificationType
import com.example.notification.PlannerNotificationManager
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
    val context = LocalContext.current

    val settingsPrefs = remember { context.getSharedPreferences("planflow_settings", Context.MODE_PRIVATE) }
    var dailyNotificationEnabled by remember { mutableStateOf(settingsPrefs.getBoolean("daily_reminder", true)) }
    var thursdayNotificationEnabled by remember { mutableStateOf(settingsPrefs.getBoolean("thursday_reminder", true)) }
    var monthly21NotificationEnabled by remember { mutableStateOf(settingsPrefs.getBoolean("monthly21_reminder", true)) }

    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted ->
            hasNotificationPermission = isGranted
            if (isGranted) {
                Toast.makeText(context, "Notification permission granted!", Toast.LENGTH_SHORT).show()
                PlannerNotificationManager.scheduleAllReminders(context)
            } else {
                Toast.makeText(context, "Notifications won't appear without permission", Toast.LENGTH_SHORT).show()
            }
        }
    )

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
                        text = "Personalize appearance, automated notifications, and local storage",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Customize Appearance Card
        item {
            CustomizeAppearanceCard(
                appearance = appearance,
                onUpdateAppearance = onUpdateAppearance
            )
        }

        // On-Device Local Storage Card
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
                                text = "Local On-Device Storage",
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
                        text = "All your planner slots, weekly tasks, day plans, and productivity remarks are saved directly onto your device. Checking and unchecking tasks occurs instantly with zero network delay and full reliability.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Automated Reminders Card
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
                                text = "Automated Reminders",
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

                    // Permission check button if needed
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                        Button(
                            onClick = {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            },
                            modifier = Modifier.fillMaxWidth().testTag("grant_notification_perm_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                        ) {
                            Text("Enable Notification Permission")
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    // Notification 1: Daily 9 PM
                    NotificationItemRow(
                        title = "Day's Task Review (9:00 PM)",
                        description = "Reminds you every evening at 9 PM to review your tasks and status remarks.",
                        checked = dailyNotificationEnabled,
                        switchTestTag = "switch_daily_reminder",
                        onCheckedChange = { enabled ->
                            dailyNotificationEnabled = enabled
                            settingsPrefs.edit().putBoolean(NotificationType.DAILY_9PM.prefKey, enabled).apply()
                            if (enabled) {
                                PlannerNotificationManager.scheduleReminder(context, NotificationType.DAILY_9PM)
                            } else {
                                PlannerNotificationManager.cancelReminder(context, NotificationType.DAILY_9PM)
                            }
                        },
                        onTestTrigger = {
                            if (PlannerNotificationManager.showNotification(context, NotificationType.DAILY_9PM)) {
                                Toast.makeText(context, "Sent Daily 9 PM notification!", Toast.LENGTH_SHORT).show()
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            ) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                Toast.makeText(context, "Please enable notifications in system settings", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Notification 2: Thursday Weekly Reminder
                    NotificationItemRow(
                        title = "Weekly Reminder (Every Thursday)",
                        description = "Triggers a weekly productivity check-in to review your weekly bar chart.",
                        checked = thursdayNotificationEnabled,
                        switchTestTag = "switch_thursday_reminder",
                        onCheckedChange = { enabled ->
                            thursdayNotificationEnabled = enabled
                            settingsPrefs.edit().putBoolean(NotificationType.WEEKLY_THURSDAY.prefKey, enabled).apply()
                            if (enabled) {
                                PlannerNotificationManager.scheduleReminder(context, NotificationType.WEEKLY_THURSDAY)
                            } else {
                                PlannerNotificationManager.cancelReminder(context, NotificationType.WEEKLY_THURSDAY)
                            }
                        },
                        onTestTrigger = {
                            if (PlannerNotificationManager.showNotification(context, NotificationType.WEEKLY_THURSDAY)) {
                                Toast.makeText(context, "Sent Thursday reminder notification!", Toast.LENGTH_SHORT).show()
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            ) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                Toast.makeText(context, "Please enable notifications in system settings", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Notification 3: Monthly 21st Date
                    NotificationItemRow(
                        title = "Monthly Milestone (21st Date)",
                        description = "Notifies on the 21st of every month to inspect your monthly pie chart.",
                        checked = monthly21NotificationEnabled,
                        switchTestTag = "switch_monthly21_reminder",
                        onCheckedChange = { enabled ->
                            monthly21NotificationEnabled = enabled
                            settingsPrefs.edit().putBoolean(NotificationType.MONTHLY_21ST.prefKey, enabled).apply()
                            if (enabled) {
                                PlannerNotificationManager.scheduleReminder(context, NotificationType.MONTHLY_21ST)
                            } else {
                                PlannerNotificationManager.cancelReminder(context, NotificationType.MONTHLY_21ST)
                            }
                        },
                        onTestTrigger = {
                            if (PlannerNotificationManager.showNotification(context, NotificationType.MONTHLY_21ST)) {
                                Toast.makeText(context, "Sent 21st date notification!", Toast.LENGTH_SHORT).show()
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            ) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                Toast.makeText(context, "Please enable notifications in system settings", Toast.LENGTH_SHORT).show()
                            }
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
                tier = GlassTier.NESTED,
                shadowElevation = 1.dp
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
