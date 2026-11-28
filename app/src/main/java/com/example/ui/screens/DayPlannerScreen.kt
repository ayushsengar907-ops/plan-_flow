package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PlannerColumn
import com.example.data.model.PlannerDefaults
import com.example.data.model.PlannerTask
import com.example.data.model.ProductivityRemarkHelper
import com.example.ui.viewmodel.PlannerViewModel
import java.util.Calendar

@Composable
fun DayPlannerScreen(
    viewModel: PlannerViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val selectedDateStr by viewModel.selectedDateStr.collectAsState()
    val displayDateStr by viewModel.displayDateStr.collectAsState()
    val selectedCal by viewModel.selectedCalendar.collectAsState()
    val columns by viewModel.columns.collectAsState()
    val allTasks by viewModel.tasks.collectAsState()

    val dayTasks = remember(allTasks, selectedDateStr) {
        allTasks.filter { it.date == selectedDateStr }
    }

    // Determine slots: use available columns or at least 5 default slots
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

    // Match each column with a task for today, or null if empty
    val slotItems = remember(effectiveColumns, dayTasks) {
        effectiveColumns.mapIndexed { index, col ->
            val task = dayTasks.firstOrNull { it.columnId == col.id || it.columnTitle == col.title }
            SlotData(
                slotNumber = index + 1,
                column = col,
                task = task
            )
        }
    }

    val extraDayTasks = remember(slotItems, dayTasks) {
        val assignedIds = slotItems.mapNotNull { it.task?.id }.toSet()
        dayTasks.filter { it.id !in assignedIds }
    }

    // Progress calculation across all tasks scheduled for today
    val allTodayTasks = remember(slotItems, extraDayTasks) {
        slotItems.mapNotNull { it.task } + extraDayTasks
    }
    val totalTasksCount = allTodayTasks.size
    val completedCount = allTodayTasks.count { it.isCompleted }
    val completionPercentage = if (totalTasksCount > 0) {
        ((completedCount.toFloat() / totalTasksCount) * 100).toInt()
    } else 0
    val remark = remember(completionPercentage) {
        ProductivityRemarkHelper.getRemark(completionPercentage)
    }

    // Dialog states
    var editingSlot by remember { mutableStateOf<SlotData?>(null) }

    val nextAutoSlotNumber = remember(effectiveColumns) {
        PlannerDefaults.nextAutoColumnNumber(effectiveColumns)
    }

    // Previous done activities (from today and earlier days)
    val previousDoneActivities = remember(allTasks) {
        allTasks.filter { it.isCompleted }
            .sortedByDescending { it.date }
    }

    // Unfinished tasks from earlier days that can be rolled over to today
    val unfinishedEarlierTasks = remember(allTasks, selectedDateStr) {
        allTasks.filter { !it.isCompleted && it.date.isNotBlank() && it.date < selectedDateStr }
            .sortedByDescending { it.date }
    }

    // UI state toggles
    var showPreviousDoneExpanded by remember { mutableStateOf(false) }
    var showRolloverDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        // 1. Top Date Navigation Bar
        DayHeaderBar(
            displayDate = displayDateStr,
            onPreviousDay = { viewModel.previousDay() },
            onNextDay = { viewModel.nextDay() },
            onTodayClicked = { viewModel.jumpToToday() },
            onCalendarClicked = {
                val year = selectedCal.get(Calendar.YEAR)
                val month = selectedCal.get(Calendar.MONTH)
                val day = selectedCal.get(Calendar.DAY_OF_MONTH)
                DatePickerDialog(context, { _, y, m, d ->
                    viewModel.selectDate(y, m, d)
                }, year, month, day).show()
            }
        )

        // 2. Day Layout matching user sketch: Vertical stack of numbered wide cards
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("day_slots_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Day Layout",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Check off tasks as you finish them",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Storage save status badge
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF10B981).copy(alpha = 0.15f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF10B981),
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Saved",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF10B981)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }

                // If earlier days have unfinished tasks, show a quick rollover reminder card
                if (unfinishedEarlierTasks.isNotEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showRolloverDialog = true }
                                .testTag("card_rollover_tasks"),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${unfinishedEarlierTasks.size} Unfinished Previous Activities",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Tap to bring them into today's slots",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = { showRolloverDialog = true },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Text("Review", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                itemsIndexed(slotItems, key = { _, item -> item.column.id }) { _, slotData ->
                    DaySlotCard(
                        slot = slotData,
                        canDeleteColumn = slotItems.size > 1,
                        onSlotClicked = {
                            editingSlot = slotData
                        },
                        onToggle = {
                            slotData.task?.let { viewModel.toggleTask(it) }
                                ?: run { editingSlot = slotData }
                        },
                        onDeleteTask = {
                            slotData.task?.let { viewModel.deleteTask(it.id) }
                        },
                        onDeleteColumn = {
                            viewModel.deleteColumn(slotData.column.id)
                        }
                    )
                }

                if (extraDayTasks.isNotEmpty()) {
                    itemsIndexed(extraDayTasks, key = { _, task -> "extra_${task.id}" }) { idx, extraTask ->
                        val extraSlot = SlotData(
                            slotNumber = slotItems.size + idx + 1,
                            column = PlannerColumn(
                                id = extraTask.columnId.ifBlank { "extra_${extraTask.id}" },
                                userId = extraTask.userId,
                                title = extraTask.columnTitle.ifBlank { "Extra Task" },
                                order = slotItems.size + idx,
                                colorHex = "#8B5CF6"
                            ),
                            task = extraTask
                        )
                        DaySlotCard(
                            slot = extraSlot,
                            canDeleteColumn = false,
                            onSlotClicked = { editingSlot = extraSlot },
                            onToggle = { viewModel.toggleTask(extraTask) },
                            onDeleteTask = { viewModel.deleteTask(extraTask.id) },
                            onDeleteColumn = {}
                        )
                    }
                }

                // Automated button: 1 tap immediately adds the next numbered column (Slot 6, Slot 7, etc.)
                item {
                    OutlinedButton(
                        onClick = { viewModel.addNextColumn() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("btn_add_slot_column"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Add Slot $nextAutoSlotNumber (New Column)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Previous Done Activities Section
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .testTag("card_previous_done_activities"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showPreviousDoneExpanded = !showPreviousDoneExpanded },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFF10B981).copy(alpha = 0.18f),
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = Color(0xFF10B981),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Previous Done Activities",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (previousDoneActivities.isEmpty()) "No saved completed activities yet"
                                                   else "${previousDoneActivities.size} activities saved & completed",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                IconButton(onClick = { showPreviousDoneExpanded = !showPreviousDoneExpanded }) {
                                    Icon(
                                        if (showPreviousDoneExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = "Toggle Previous Done Activities"
                                    )
                                }
                            }

                            if (showPreviousDoneExpanded) {
                                Spacer(modifier = Modifier.height(10.dp))
                                if (previousDoneActivities.isEmpty()) {
                                    Text(
                                        text = "Any activities you check off are saved permanently here and in your daily logs.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        previousDoneActivities.forEach { doneTask ->
                                            PreviousDoneActivityItem(
                                                task = doneTask,
                                                onToggle = { viewModel.toggleTask(doneTask) },
                                                onCopyToToday = {
                                                    viewModel.rolloverTaskToDate(doneTask, selectedDateStr)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

        // 3. Persistent Status Bar at the bottom with % remarks
        BottomStatusBar(
            percentage = completionPercentage,
            remark = remark,
            completedCount = completedCount,
            totalCount = totalTasksCount,
            modifier = Modifier.fillMaxWidth()
        )
    }

    // Dialog for adding or editing task in a slot
    editingSlot?.let { slot ->
        EditSlotTaskDialog(
            slot = slot,
            onDismiss = { editingSlot = null },
            onConfirm = { taskText ->
                if (taskText.isNotBlank()) {
                    viewModel.saveOrUpdateSlotTask(
                        slotColumnId = slot.column.id,
                        slotColumnTitle = slot.column.title,
                        title = taskText,
                        existingTask = slot.task,
                        date = selectedDateStr
                    )
                }
                editingSlot = null
            }
        )
    }

    if (showRolloverDialog) {
        RolloverTasksDialog(
            tasks = unfinishedEarlierTasks,
            availableSlots = effectiveColumns,
            onDismiss = { showRolloverDialog = false },
            onRollover = { taskToRollover ->
                val wasLast = unfinishedEarlierTasks.size <= 1
                viewModel.rolloverTaskToDate(taskToRollover, selectedDateStr)
                if (wasLast) {
                    showRolloverDialog = false
                }
            }
        )
    }
}

data class SlotData(
    val slotNumber: Int,
    val column: PlannerColumn,
    val task: PlannerTask?
)

@Composable
fun DaySlotCard(
    slot: SlotData,
    canDeleteColumn: Boolean,
    onSlotClicked: () -> Unit,
    onToggle: () -> Unit,
    onDeleteTask: () -> Unit,
    onDeleteColumn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isCompleted = slot.task?.isCompleted == true
    val hasTask = slot.task != null && slot.task.title.isNotBlank()

    val cardBg by animateColorAsState(
        if (isCompleted) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        else MaterialTheme.colorScheme.surface,
        label = "slot_bg"
    )

    val accentColor = remember(slot.column.colorHex) {
        try {
            Color(android.graphics.Color.parseColor(slot.column.colorHex))
        } catch (e: Exception) {
            Color(0xFF4F46E5)
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onSlotClicked() }
            .testTag("day_slot_${slot.slotNumber}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isCompleted) 1.dp else 2.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.5.dp,
            if (isCompleted) Color.Transparent
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Column header strip with name & delete-column option
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 10.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = slot.column.title,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )

                if (canDeleteColumn) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onDeleteColumn() }
                            .testTag("delete_column_${slot.slotNumber}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = "Delete column ${slot.column.title}",
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Delete Column",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Number Badge like "1.", "2.", "3.", "4."
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isCompleted) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f) else accentColor.copy(alpha = 0.18f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${slot.slotNumber}.",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else accentColor
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                // Middle: Task title ("Task can added...")
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    if (hasTask) {
                        Text(
                            text = slot.task!!.title,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = if (isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                            color = if (isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = "Task can added...",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            fontWeight = FontWeight.Normal
                        )
                    }
                }

                // Clear task text or edit slot
                if (hasTask) {
                    IconButton(
                        onClick = onDeleteTask,
                        modifier = Modifier.size(36.dp).testTag("delete_slot_task_${slot.slotNumber}")
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Clear Task",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.outline
                        )
                    }
                } else {
                    IconButton(
                        onClick = onSlotClicked,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Add Task",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.width(4.dp))

                // Right: Prominent Check Option Box [✓] with 48dp touch target
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onToggle() }
                        .testTag("checkbox_slot_${slot.slotNumber}"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isCompleted) accentColor else MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(
                            2.dp,
                            if (isCompleted) accentColor else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isCompleted) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = "Completed",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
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
fun EditSlotTaskDialog(
    slot: SlotData,
    onDismiss: () -> Unit,
    onConfirm: (text: String) -> Unit
) {
    var text by remember { mutableStateOf(slot.task?.title ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Task for Slot ${slot.slotNumber}",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Enter task description:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text("e.g. Prepare meeting presentation") },
                    modifier = Modifier.fillMaxWidth().testTag("input_slot_task"),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = false,
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(text) },
                enabled = text.isNotBlank(),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("confirm_slot_task_btn")
            ) {
                Text("Save Task")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun DayHeaderBar(
    displayDate: String,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onTodayClicked: () -> Unit,
    onCalendarClicked: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(onClick = onPreviousDay, modifier = Modifier.testTag("prev_day_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous Day")
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onCalendarClicked() }
                ) {
                    Text(
                        text = displayDate,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Tap to pick date",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onNextDay, modifier = Modifier.testTag("next_day_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next Day")
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onCalendarClicked, modifier = Modifier.testTag("calendar_picker_btn")) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = "Pick Calendar Date", tint = MaterialTheme.colorScheme.primary)
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.clickable { onTodayClicked() }.testTag("today_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Today, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Today",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BottomStatusBar(
    percentage: Int,
    remark: String,
    completedCount: Int,
    totalCount: Int,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = if (totalCount > 0) percentage.toFloat() / 100f else 0f,
        label = "status_progress"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp,
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "$percentage% Done",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "($completedCount of $totalCount completed)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (percentage == 100 && totalCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF10B981).copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = "\uD83C\uDFC6 Goal Reached",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF10B981)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = if (percentage == 100) Color(0xFF10B981) else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = remark,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PreviousDoneActivityItem(
    task: PlannerTask,
    onToggle: () -> Unit,
    onCopyToToday: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Checkmark button (tap to uncheck or toggle)
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable { onToggle() },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF10B981),
                    modifier = Modifier.size(26.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = "Completed",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = TextDecoration.LineThrough,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    ) {
                        Text(
                            text = task.date,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (task.columnTitle.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                        ) {
                            Text(
                                text = task.columnTitle,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = onCopyToToday,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    Icons.Default.ContentCopy,
                    contentDescription = "Copy to today",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun RolloverTasksDialog(
    tasks: List<PlannerTask>,
    availableSlots: List<PlannerColumn>,
    onDismiss: () -> Unit,
    onRollover: (PlannerTask) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Unfinished Previous Activities", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "These tasks were not checked off on earlier dates. Tap '+ Today' to roll them over into your schedule today:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(tasks.size) { index ->
                        val task = tasks[index]
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "From ${task.date} • ${task.columnTitle}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Button(
                                    onClick = { onRollover(task) },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Text("+ Today", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}
