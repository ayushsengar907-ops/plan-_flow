package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.ViewWeek
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.PlannerRepository
import com.example.notification.PlannerNotificationManager
import com.example.ui.components.GlassBackdrop
import com.example.ui.components.GlassTier
import com.example.ui.components.glassSurface
import com.example.ui.screens.DayPlannerScreen
import com.example.ui.screens.MonthPlannerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WeekPlannerScreen
import com.example.ui.screens.YearlyAnalyticsScreen
import com.example.ui.theme.AppearanceSettings
import com.example.ui.theme.AppearanceStore
import com.example.ui.theme.PlanFlowTheme
import com.example.ui.viewmodel.PlannerViewModel

enum class PlannerTab(val title: String, val icon: ImageVector) {
    DAY("Day", Icons.Default.Today),
    WEEK("Week", Icons.Default.ViewWeek),
    MONTH("Month", Icons.Default.CalendarMonth),
    YEAR("Year", Icons.AutoMirrored.Filled.ShowChart),
    SETTINGS("Settings", Icons.Default.Settings)
}

class MainActivity : ComponentActivity() {

    private lateinit var repository: PlannerRepository
    private lateinit var viewModel: PlannerViewModel
    private lateinit var appearanceStore: AppearanceStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize repository, appearance preferences, and ViewModel
        repository = PlannerRepository(this)
        appearanceStore = AppearanceStore(this)
        viewModel = PlannerViewModel(repository)

        // Schedule automated notifications (9PM daily, Thursday weekly, 21st monthly)
        PlannerNotificationManager.scheduleAllReminders(this)

        setContent {
            val appearance by appearanceStore.settings.collectAsState()
            PlanFlowTheme(appearance = appearance) {
                PlanFlowApp(
                    viewModel = viewModel,
                    appearance = appearance,
                    onUpdateAppearance = { appearanceStore.update(it) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanFlowApp(
    viewModel: PlannerViewModel,
    appearance: AppearanceSettings = AppearanceSettings(),
    onUpdateAppearance: (AppearanceSettings) -> Unit = {}
) {
    var currentTab by remember { mutableStateOf(PlannerTab.DAY) }

    // Handle system back navigation: return to Day tab if on another screen
    BackHandler(enabled = currentTab != PlannerTab.DAY) {
        currentTab = PlannerTab.DAY
    }

    val displayDateStr by viewModel.displayDateStr.collectAsState()

    GlassBackdrop {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassSurface(
                            shape = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp),
                            cornerRadiusDp = 22.dp,
                            tier = GlassTier.CHROME,
                            shadowElevation = 8.dp
                        )
                ) {
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .background(
                                            brush = Brush.linearGradient(
                                                colors = listOf(
                                                    MaterialTheme.colorScheme.primary,
                                                    MaterialTheme.colorScheme.secondary
                                                )
                                            ),
                                            shape = RoundedCornerShape(10.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.DateRange,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "PlanFlow",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = displayDateStr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        },
                        actions = {
                            Box(
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .glassSurface(
                                        shape = CircleShape,
                                        cornerRadiusDp = 24.dp,
                                        tier = if (currentTab == PlannerTab.SETTINGS) GlassTier.ACCENT else GlassTier.NESTED,
                                        isSelected = currentTab == PlannerTab.SETTINGS,
                                        shadowElevation = 2.dp
                                    )
                            ) {
                                IconButton(
                                    onClick = { currentTab = PlannerTab.SETTINGS },
                                    modifier = Modifier.testTag("action_settings")
                                ) {
                                    Icon(
                                        Icons.Default.Settings,
                                        contentDescription = "Settings",
                                        tint = if (currentTab == PlannerTab.SETTINGS) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent,
                            scrolledContainerColor = Color.Transparent
                        )
                    )
                }
            },
            bottomBar = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassSurface(
                            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                            cornerRadiusDp = 24.dp,
                            tier = GlassTier.CHROME,
                            shadowElevation = 12.dp
                        )
                ) {
                    NavigationBar(
                        containerColor = Color.Transparent,
                        tonalElevation = 0.dp
                    ) {
                        PlannerTab.entries.forEach { tab ->
                            val isSelected = currentTab == tab
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        tab.icon,
                                        contentDescription = tab.title,
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        letterSpacing = 0.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                ),
                                modifier = Modifier.testTag("tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding()
            ) {
                when (currentTab) {
                    PlannerTab.DAY -> DayPlannerScreen(viewModel = viewModel)
                    PlannerTab.WEEK -> WeekPlannerScreen(viewModel = viewModel)
                    PlannerTab.MONTH -> MonthPlannerScreen(viewModel = viewModel)
                    PlannerTab.YEAR -> YearlyAnalyticsScreen(viewModel = viewModel)
                    PlannerTab.SETTINGS -> SettingsScreen(
                        appearance = appearance,
                        onUpdateAppearance = onUpdateAppearance
                    )
                }
            }
        }
    }
}
