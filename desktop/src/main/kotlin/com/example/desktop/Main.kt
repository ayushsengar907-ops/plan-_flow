package com.example.desktop

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.NotificationsActive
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
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import java.awt.GraphicsEnvironment
import java.io.File
import com.example.data.repository.PlannerRepository
import com.example.notification.DesktopNotificationManager
import com.example.ui.components.GlassBackdrop
import com.example.ui.components.GlassCard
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
import kotlinx.coroutines.delay
import org.jetbrains.skia.Image as SkiaImage

enum class PlannerTab(val title: String, val icon: ImageVector) {
    DAY("Day", Icons.Default.Today),
    WEEK("Week", Icons.Default.ViewWeek),
    MONTH("Month", Icons.Default.CalendarMonth),
    YEAR("Year", Icons.AutoMirrored.Filled.ShowChart),
    SETTINGS("Settings", Icons.Default.Settings)
}

private data class DesktopToastBanner(
    val id: Long,
    val title: String,
    val message: String
)

private fun loadWindowIconPainter(): BitmapPainter? {
    return runCatching {
        val bytes = Thread.currentThread().contextClassLoader
            .getResourceAsStream("icon/planflow.png")
            ?.use { it.readBytes() }
            ?: return null
        val imageBitmap = SkiaImage.makeFromEncoded(bytes).toComposeImageBitmap()
        BitmapPainter(imageBitmap)
    }.getOrNull()
}

private fun isChromeOsCrostini(): Boolean {
    val osName = System.getProperty("os.name").orEmpty().lowercase()
    if (!osName.contains("linux")) return false
    return !System.getenv("SOMMELIER_VERSION").isNullOrBlank() ||
        !System.getenv("CROS_USER_ID_HASH").isNullOrBlank() ||
        File("/dev/.cros_milestone").exists() ||
        File("/etc/apt/sources.list.d/cros.list").exists()
}

private fun configureChromebookRenderDefaults() {
    val overrideApi = System.getenv("PLANFLOW_RENDER_API")?.trim()?.takeIf { it.isNotEmpty() }
    if (overrideApi != null && System.getProperty("skiko.renderApi") == null) {
        System.setProperty("skiko.renderApi", overrideApi)
    }
    if (isChromeOsCrostini()) {
        if (System.getProperty("skiko.renderApi") == null) {
            System.setProperty("skiko.renderApi", "SOFTWARE")
        }
        if (System.getProperty("skiko.vsync.enabled") == null) {
            System.setProperty("skiko.vsync.enabled", "false")
        }
    }
}

private fun computeSafeInitialWindowSize(): DpSize {
    val bounds = runCatching {
        GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds
    }.getOrNull() ?: return DpSize(1100.dp, 720.dp)

    val safeW = if (bounds.width > 0) (bounds.width - 40).coerceIn(640, 1140) else 1100
    val safeH = if (bounds.height > 0) (bounds.height - 48).coerceIn(480, 740) else 720
    return DpSize(safeW.dp, safeH.dp)
}

fun main() {
    configureChromebookRenderDefaults()
    application {
        val repository = remember { PlannerRepository() }
        val appearanceStore = remember { AppearanceStore() }
        val viewModel = remember { PlannerViewModel(repository) }

        LaunchedEffect(Unit) {
            DesktopNotificationManager.scheduleAllReminders()
        }

        var currentTab by remember { mutableStateOf(PlannerTab.DAY) }
        var activeToast by remember { mutableStateOf<DesktopToastBanner?>(null) }

        DisposableEffect(Unit) {
            DesktopNotificationManager.onBannerNotify = { title, message ->
                activeToast = DesktopToastBanner(System.currentTimeMillis(), title, message)
            }
            onDispose {
                DesktopNotificationManager.onBannerNotify = null
            }
        }

        LaunchedEffect(activeToast?.id) {
            if (activeToast != null) {
                delay(4500)
                activeToast = null
            }
        }

        val initialSize = remember { computeSafeInitialWindowSize() }
        val windowState = rememberWindowState(
            size = initialSize,
            position = WindowPosition(Alignment.Center)
        )
        val windowIcon = remember { loadWindowIconPainter() }

        Window(
            onCloseRequest = {
                viewModel.dispose()
                exitApplication()
            },
        title = "PlanFlow",
        state = windowState,
        icon = windowIcon,
        onKeyEvent = { event ->
            if (event.type == KeyEventType.KeyDown) {
                val shortcutModifier = event.isCtrlPressed || event.isMetaPressed
                when {
                    event.key == Key.Escape && currentTab != PlannerTab.DAY -> {
                        currentTab = PlannerTab.DAY
                        true
                    }
                    shortcutModifier && event.key == Key.One -> {
                        currentTab = PlannerTab.DAY; true
                    }
                    shortcutModifier && event.key == Key.Two -> {
                        currentTab = PlannerTab.WEEK; true
                    }
                    shortcutModifier && event.key == Key.Three -> {
                        currentTab = PlannerTab.MONTH; true
                    }
                    shortcutModifier && event.key == Key.Four -> {
                        currentTab = PlannerTab.YEAR; true
                    }
                    shortcutModifier && event.key == Key.Five -> {
                        currentTab = PlannerTab.SETTINGS; true
                    }
                    else -> false
                }
            } else {
                false
            }
        }
        ) {
            val appearance by appearanceStore.settings.collectAsState()
            PlanFlowTheme(appearance = appearance) {
                PlanFlowDesktopApp(
                    viewModel = viewModel,
                    appearance = appearance,
                    currentTab = currentTab,
                    onSelectTab = { currentTab = it },
                    onUpdateAppearance = { appearanceStore.update(it) },
                    activeToast = activeToast,
                    onDismissToast = { activeToast = null }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlanFlowDesktopApp(
    viewModel: PlannerViewModel,
    appearance: AppearanceSettings,
    currentTab: PlannerTab,
    onSelectTab: (PlannerTab) -> Unit,
    onUpdateAppearance: (AppearanceSettings) -> Unit,
    activeToast: DesktopToastBanner?,
    onDismissToast: () -> Unit
) {
    val displayDateStr by viewModel.displayDateStr.collectAsState()

    GlassBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 860.dp

            if (useRail) {
                Row(modifier = Modifier.fillMaxSize()) {
                    // Frosted Glass NavigationRail for Windows & MacBook widescreen
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(104.dp)
                            .padding(start = 12.dp, top = 12.dp, bottom = 12.dp)
                            .glassSurface(
                                shape = RoundedCornerShape(24.dp),
                                cornerRadiusDp = 24.dp,
                                tier = GlassTier.CHROME
                            )
                    ) {
                        NavigationRail(
                            containerColor = Color.Transparent,
                            modifier = Modifier.fillMaxSize(),
                            header = {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(top = 14.dp, bottom = 10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .background(
                                                brush = Brush.linearGradient(
                                                    colors = listOf(
                                                        MaterialTheme.colorScheme.primary,
                                                        MaterialTheme.colorScheme.secondary
                                                    )
                                                ),
                                                shape = RoundedCornerShape(12.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.DateRange,
                                            contentDescription = "PlanFlow",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "PlanFlow",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        ) {
                            Spacer(modifier = Modifier.height(6.dp))
                            PlannerTab.entries.forEach { tab ->
                                val isSelected = currentTab == tab
                                NavigationRailItem(
                                    selected = isSelected,
                                    onClick = { onSelectTab(tab) },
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
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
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

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        val contentModifier = if (currentTab == PlannerTab.WEEK) {
                            Modifier.fillMaxSize()
                        } else {
                            Modifier.fillMaxHeight().fillMaxWidth().widthIn(max = 980.dp)
                        }
                        Box(modifier = contentModifier) {
                            PlanFlowTabContent(
                                currentTab = currentTab,
                                viewModel = viewModel,
                                appearance = appearance,
                                onUpdateAppearance = onUpdateAppearance
                            )
                        }
                    }
                }
            } else {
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
                                    tier = GlassTier.CHROME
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
                                                isSelected = currentTab == PlannerTab.SETTINGS
                                            )
                                    ) {
                                        IconButton(
                                            onClick = { onSelectTab(PlannerTab.SETTINGS) },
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
                                    tier = GlassTier.CHROME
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
                                        onClick = { onSelectTab(tab) },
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
                    ) {
                        PlanFlowTabContent(
                            currentTab = currentTab,
                            viewModel = viewModel,
                            appearance = appearance,
                            onUpdateAppearance = onUpdateAppearance
                        )
                    }
                }
            }

            // In-app Glass Notification Banner (mirrors OS tray notifications)
            AnimatedVisibility(
                visible = activeToast != null,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(18.dp)
            ) {
                activeToast?.let { toast ->
                    GlassCard(
                        modifier = Modifier.widthIn(max = 380.dp),
                        shape = RoundedCornerShape(16.dp),
                        cornerRadius = 16.dp,
                        tier = GlassTier.CHROME,
                        accentColor = MaterialTheme.colorScheme.primary
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = toast.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = toast.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = onDismissToast, modifier = Modifier.size(28.dp)) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Dismiss notification",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanFlowTabContent(
    currentTab: PlannerTab,
    viewModel: PlannerViewModel,
    appearance: AppearanceSettings,
    onUpdateAppearance: (AppearanceSettings) -> Unit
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
