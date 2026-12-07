package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PlannerColumn
import com.example.data.model.PlannerDefaults
import com.example.data.model.PlannerTask
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassDialog
import com.example.ui.components.GlassPill
import com.example.ui.components.GlassTier
import com.example.ui.components.WeekBarChart
import com.example.ui.components.glassBadgeSurface
import com.example.ui.components.glassSurface
import com.example.ui.viewmodel.PlannerViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun WeekPlannerScreen(
    viewModel: PlannerViewModel,
    modifier: Modifier = Modifier
) {
    val selectedCal by viewModel.selectedCalendar.collectAsState()
    val allTasks by viewModel.tasks.collectAsState()
    val columns by viewModel.columns.collectAsState()

    val selectedDayIndex = remember(selectedCal) {
        val dayOfWeek = selectedCal.get(Calendar.DAY_OF_WEEK)
        if (dayOfWeek == Calendar.SUNDAY) 6 else dayOfWeek - Calendar.MONDAY
    }

    // Dialog state for editing / adding slot task for a specific day
    var slotDialogDayName by remember { mutableStateOf("") }
    var slotDialogDateStr by remember { mutableStateOf("") }
    var slotDialogCol by remember { mutableStateOf<PlannerColumn?>(null) }
    var slotDialogExistingTask by remember { mutableStateOf<PlannerTask?>(null) }
    var showSlotDialog by remember { mutableStateOf(false) }

    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val displayRangeFormat = remember { SimpleDateFormat("MMM d", Locale.US) }
    val fullDayFormat = remember { SimpleDateFormat("EEEE", Locale.US) }

    // Deterministic calculation for Monday through Sunday of current selected week
    val weekDays = remember(selectedCal) {
        val cal = selectedCal.clone() as Calendar
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val daysFromMonday = if (dayOfWeek == Calendar.SUNDAY) 6 else dayOfWeek - Calendar.MONDAY
        cal.add(Calendar.DAY_OF_YEAR, -daysFromMonday)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)

        val days = mutableListOf<Calendar>()
        for (i in 0 until 7) {
            days.add(cal.clone() as Calendar)
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        days
    }

    val weekStartDateStr = remember(weekDays) { displayRangeFormat.format(weekDays.first().time) }
    val weekEndDateStr = remember(weekDays) { displayRangeFormat.format(weekDays.last().time) }
    val weekYearStr = remember(weekDays) { weekDays.first().get(Calendar.YEAR).toString() }

    val weekProductivityData = remember(allTasks, selectedCal) {
        viewModel.getWeekProductivityData(allTasks, selectedCal)
    }

    val tasksByDate = remember(allTasks) {
        allTasks.groupBy { it.date }
    }
    val todayStr = remember { dateFormat.format(Date()) }

    // Effective slot columns
    val effectiveColumns = remember(columns) {
        if (columns.isNotEmpty()) columns else PlannerDefaults.defaultColumnTitles.mapIndexed { idx, (title, color) ->
            PlannerColumn(
                id = "col_${idx + 1}",
                userId = "local",
                title = title,
                order = idx,
                colorHex = color
            )
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("week_planner_screen")
    ) {
        val cardsRowHeight = (maxHeight * 0.60f).coerceAtLeast(390.dp)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Week Header with wrap-proof Navigation & "This Week" action
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    cornerRadius = 18.dp,
                    tier = GlassTier.CHROME
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Weekly Schedule & Productivity",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            GlassPill(
                                accentColor = MaterialTheme.colorScheme.primary,
                                isSelected = true,
                                modifier = Modifier
                                    .clickable { viewModel.jumpToToday() }
                                    .testTag("btn_this_week")
                            ) {
                                Text(
                                    text = "This Week",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = {
                                    val cal = selectedCal.clone() as Calendar
                                    cal.add(Calendar.WEEK_OF_YEAR, -1)
                                    viewModel.selectDate(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
                                },
                                modifier = Modifier.testTag("prev_week_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous Week")
                            }
                            Text(
                                text = "$weekStartDateStr – $weekEndDateStr, $weekYearStr",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 4.dp)
                            )
                            IconButton(
                                onClick = {
                                    val cal = selectedCal.clone() as Calendar
                                    cal.add(Calendar.WEEK_OF_YEAR, 1)
                                    viewModel.selectDate(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
                                },
                                modifier = Modifier.testTag("next_week_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next Week")
                            }
                        }
                    }
                }
            }

            // Linked Bar Chart showing productivity on each day of the week
            item {
                WeekBarChart(
                    days = weekProductivityData,
                    selectedDayIndex = selectedDayIndex,
                    onDaySelected = { index ->
                        val targetCal = weekDays[index]
                        viewModel.selectDate(
                            targetCal.get(Calendar.YEAR),
                            targetCal.get(Calendar.MONTH),
                            targetCal.get(Calendar.DAY_OF_MONTH)
                        )
                    }
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Daily Planner Columns",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Mon – Sun",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // Columns for every day: Monday through Sunday
            item {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(cardsRowHeight)
                        .testTag("week_days_row"),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    itemsIndexed(
                        items = weekDays,
                        key = { _, dayCal -> dateFormat.format(dayCal.time) }
                    ) { index, dayCal ->
                        val dateStr = remember(dayCal) { dateFormat.format(dayCal.time) }
                        val dayName = remember(dayCal) { fullDayFormat.format(dayCal.time) }
                        val dayDateDisplay = remember(dayCal) { displayRangeFormat.format(dayCal.time) }
                        val tasksForThisDay = tasksByDate[dateStr].orEmpty()

                        WeekDayColumnCard(
                            dayName = dayName,
                            dayDate = dayDateDisplay,
                            dateStr = dateStr,
                            columns = effectiveColumns,
                            tasks = tasksForThisDay,
                            isToday = dateStr == todayStr,
                            isSelected = selectedDayIndex == index,
                            onOpenSlotDialog = { col, existingTask ->
                                slotDialogDayName = dayName
                                slotDialogDateStr = dateStr
                                slotDialogCol = col
                                slotDialogExistingTask = existingTask
                                showSlotDialog = true
                            },
                            onToggleTask = { viewModel.toggleTask(it) },
                            onDeleteTask = { viewModel.deleteTask(it.id) }
                        )
                    }
                }
            }
        }
    }

    if (showSlotDialog && slotDialogCol != null) {
        val col = slotDialogCol!!
        val taskNumber = effectiveColumns.indexOfFirst { it.id == col.id }.let { if (it >= 0) it + 1 else 1 }
        WeekSlotTaskDialog(
            dayName = slotDialogDayName,
            taskNumber = taskNumber,
            existingTask = slotDialogExistingTask,
            onDismiss = { showSlotDialog = false },
            onConfirm = { titleText ->
                viewModel.saveOrUpdateSlotTask(
                    slotColumnId = col.id,
                    slotColumnTitle = col.title,
                    title = titleText,
                    existingTask = slotDialogExistingTask,
                    date = slotDialogDateStr
                )
                showSlotDialog = false
            }
        )
    }
}

@Composable
fun WeekDayColumnCard(
    dayName: String,
    dayDate: String,
    dateStr: String,
    columns: List<PlannerColumn>,
    tasks: List<PlannerTask>,
    isToday: Boolean,
    isSelected: Boolean,
    onOpenSlotDialog: (PlannerColumn, PlannerTask?) -> Unit,
    onToggleTask: (PlannerTask) -> Unit,
    onDeleteTask: (PlannerTask) -> Unit,
    modifier: Modifier = Modifier
) {
    // Map columns with tasks for this day
    val slotItems = remember(columns, tasks) {
        columns.mapIndexed { index, col ->
            val task = tasks.firstOrNull {
                it.columnId == col.id || (it.columnId.isBlank() && it.columnTitle == col.title)
            }
            Triple(index + 1, col, task)
        }
    }

    // Additional custom tasks not matching known columns
    val extraTasks = remember(columns, tasks) {
        val assignedIds = slotItems.mapNotNull { it.third?.id }.toSet()
        tasks.filter { it.id !in assignedIds }
    }

    val totalTasksCount = tasks.size
    val completedCount = tasks.count { it.isCompleted }
    val pct = if (totalTasksCount > 0) ((completedCount.toFloat() / totalTasksCount) * 100).toInt() else 0

    val headerAccent: Color? = when {
        isToday -> MaterialTheme.colorScheme.primary
        isSelected -> MaterialTheme.colorScheme.secondary
        else -> null
    }

    GlassCard(
        modifier = modifier
            .width(296.dp)
            .fillMaxHeight()
            .testTag("week_day_card_$dayName"),
        shape = RoundedCornerShape(18.dp),
        cornerRadius = 18.dp,
        tier = if (isToday || isSelected) GlassTier.ACCENT else GlassTier.CARD,
        accentColor = headerAccent,
        isSelected = isToday
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            // Day Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassSurface(
                        shape = RoundedCornerShape(13.dp),
                        cornerRadiusDp = 13.dp,
                        tier = if (isToday || isSelected) GlassTier.ACCENT else GlassTier.NESTED,
                        accentColor = headerAccent,
                        isSelected = isToday || isSelected,
                        shadowElevation = 0.dp
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = dayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = dayDate,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    GlassPill(
                        shape = RoundedCornerShape(10.dp),
                        accentColor = if (pct == 100 && totalTasksCount > 0) Color(0xFF10B981) else MaterialTheme.colorScheme.primary,
                        isSelected = pct == 100 && totalTasksCount > 0
                    ) {
                        Text(
                            text = "$pct%",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            color = if (pct == 100 && totalTasksCount > 0) Color(0xFF10B981) else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Slots & Tasks List using lightweight verticalScroll Column (avoids nested SubcomposeLayout inside LazyRow)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                slotItems.forEach { (slotNum, col, task) ->
                    key(col.id) {
                        WeekSlotItemRow(
                            slotNumber = slotNum,
                            column = col,
                            task = task,
                            dayName = dayName,
                            dateStr = dateStr,
                            onSlotClick = { onOpenSlotDialog(col, task) },
                            onToggle = {
                                if (task != null) {
                                    onToggleTask(task)
                                } else {
                                    onOpenSlotDialog(col, null)
                                }
                            },
                            onDelete = {
                                task?.let { onDeleteTask(it) }
                            }
                        )
                    }
                }

                if (extraTasks.isNotEmpty()) {
                    extraTasks.forEach { extraTask ->
                        key(extraTask.id) {
                            WeekExtraTaskRow(
                                task = extraTask,
                                onToggle = { onToggleTask(extraTask) },
                                onDelete = { onDeleteTask(extraTask) }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Add custom task button (targets first unoccupied task column on that day)
            Button(
                onClick = {
                    val firstAvailableCol = columns.firstOrNull { col ->
                        tasks.none { it.columnId == col.id || (it.columnId.isBlank() && it.columnTitle == col.title) }
                    } ?: columns.firstOrNull() ?: PlannerColumn(
                        id = "col_1",
                        userId = "local",
                        title = "Task 1",
                        order = 0
                    )
                    onOpenSlotDialog(firstAvailableCol, null)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_week_task_$dayName"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Add • $dayName",
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun WeekSlotItemRow(
    slotNumber: Int,
    column: PlannerColumn,
    task: PlannerTask?,
    dayName: String,
    dateStr: String,
    onSlotClick: () -> Unit,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val isCompleted = task?.isCompleted == true
    val hasTask = task != null && task.title.isNotBlank()

    val accentColor = remember(column.colorHex) {
        try {
            Color(android.graphics.Color.parseColor(column.colorHex))
        } catch (e: Exception) {
            Color(0xFF4F46E5)
        }
    }

    val badgeAccent by animateColorAsState(
        if (isCompleted) MaterialTheme.colorScheme.outlineVariant else accentColor,
        label = "week_slot_badge"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .glassSurface(
                shape = RoundedCornerShape(13.dp),
                cornerRadiusDp = 13.dp,
                tier = GlassTier.NESTED,
                accentColor = if (isCompleted) null else accentColor,
                shadowElevation = 1.dp
            )
            .clickable { onSlotClick() }
            .testTag("week_slot_${dayName}_$slotNumber")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Number badge: 1., 2., 3., 4.
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .glassBadgeSurface(
                        cornerRadiusDp = 9.dp,
                        accentColor = badgeAccent,
                        isAccent = !isCompleted
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$slotNumber.",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    color = if (isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else accentColor
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Task title or placeholder
            Column(modifier = Modifier.weight(1f)) {
                if (hasTask) {
                    Text(
                        text = task!!.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        textDecoration = if (isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                        color = if (isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = "Task can added...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Quick delete if task is present
            if (hasTask) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(28.dp).testTag("delete_week_${dayName}_$slotNumber")
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete Task",
                        modifier = Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.outline
                    )
                }
            } else {
                IconButton(
                    onClick = onSlotClick,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "Edit Task",
                        modifier = Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.outline
                    )
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            // Prominent Glass Check Option Box [✓]
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable { onToggle() }
                    .testTag("checkbox_week_${dayName}_slot_$slotNumber"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .then(
                            if (isCompleted) {
                                Modifier.background(
                                    brush = Brush.linearGradient(listOf(accentColor, accentColor.copy(alpha = 0.78f))),
                                    shape = RoundedCornerShape(8.dp)
                                )
                            } else {
                                Modifier.glassBadgeSurface(
                                    cornerRadiusDp = 8.dp,
                                    accentColor = accentColor,
                                    isAccent = false,
                                    borderWidth = 1.5.dp
                                )
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCompleted) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = "Completed",
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WeekExtraTaskRow(
    task: PlannerTask,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .glassSurface(
                shape = RoundedCornerShape(13.dp),
                cornerRadiusDp = 13.dp,
                tier = GlassTier.NESTED
            )
            .clickable { onToggle() }
            .testTag("week_extra_task_${task.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable { onToggle() }
                    .testTag("checkbox_week_task_${task.id}"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .then(
                            if (task.isCompleted) {
                                Modifier.background(
                                    brush = Brush.linearGradient(
                                        listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                )
                            } else {
                                Modifier.glassBadgeSurface(
                                    cornerRadiusDp = 8.dp,
                                    isAccent = false,
                                    borderWidth = 1.5.dp
                                )
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (task.isCompleted) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = "Completed",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyMedium,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete",
                    modifier = Modifier.size(15.dp),
                    tint = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}

@Composable
fun WeekSlotTaskDialog(
    dayName: String,
    taskNumber: Int,
    existingTask: PlannerTask?,
    onDismiss: () -> Unit,
    onConfirm: (title: String) -> Unit
) {
    var title by remember { mutableStateOf(existingTask?.title ?: "") }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existingTask != null) "Edit Task for $dayName" else "Add Task for $dayName",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Task $taskNumber",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task description") },
                    placeholder = { Text("e.g. Finish team slides") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("input_week_slot_task_title"),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onConfirm(title.trim())
                    }
                },
                shape = RoundedCornerShape(12.dp),
                enabled = title.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
