package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.example.ui.components.ProductivityPieChart
import com.example.ui.components.glassSurface
import com.example.ui.viewmodel.PlannerViewModel
import java.util.Calendar
import java.util.Locale

@Composable
fun MonthPlannerScreen(
    viewModel: PlannerViewModel,
    modifier: Modifier = Modifier
) {
    val selectedCal by viewModel.selectedCalendar.collectAsState()
    val displayMonthYearStr by viewModel.displayMonthYearStr.collectAsState()
    val allTasks by viewModel.tasks.collectAsState()
    val columns by viewModel.columns.collectAsState()

    val currentYear = selectedCal.get(Calendar.YEAR)
    val currentMonth = selectedCal.get(Calendar.MONTH) // 0-based

    val maxDaysInMonth = remember(selectedCal) {
        val cal = selectedCal.clone() as Calendar
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    val selectedDayNumber = remember(selectedCal, maxDaysInMonth) {
        selectedCal.get(Calendar.DAY_OF_MONTH).coerceIn(1, maxDaysInMonth)
    }
    var showAddTaskDialog by remember { mutableStateOf(false) }
    var taskDateTarget by remember { mutableStateOf("") }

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

    val monthSlices = remember(allTasks, selectedCal) {
        viewModel.getMonthProductivitySlices(allTasks, selectedCal)
    }

    val monthPrefix = remember(currentYear, currentMonth) {
        String.format(Locale.US, "%04d-%02d", currentYear, currentMonth + 1)
    }

    val tasksInMonth = remember(allTasks, monthPrefix) {
        allTasks.filter { it.date.startsWith(monthPrefix) }
    }
    val tasksByDateInMonth = remember(tasksInMonth) {
        tasksInMonth.groupBy { it.date }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("month_planner_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Month Header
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
                            text = "${tasksInMonth.size} tasks planned this month",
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
                            modifier = Modifier.clickable { viewModel.jumpToToday() }
                        ) {
                            Text(
                                text = "This Month",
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
                        IconButton(onClick = { viewModel.previousMonth() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous Month")
                        }
                        Text(
                            text = displayMonthYearStr,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 4.dp)
                        )
                        IconButton(onClick = { viewModel.nextMonth() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next Month")
                        }
                    }
                }
            }
        }

        // Productivity Pie Chart
        item {
            ProductivityPieChart(
                slices = monthSlices,
                totalTitle = "Tasks This Month"
            )
        }

        // Month Days Grid / Ribbon
        item {
            Text(
                text = "Month Calendar Dates (Tap to view/filter)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().testTag("month_days_ribbon")
            ) {
                items(maxDaysInMonth) { dayIndex ->
                    val dayNum = dayIndex + 1
                    val dayDateStr = String.format(Locale.US, "%04d-%02d-%02d", currentYear, currentMonth + 1, dayNum)
                    val tasksOnDay = tasksByDateInMonth[dayDateStr].orEmpty()
                    val completed = tasksOnDay.count { it.isCompleted }
                    val isSelected = selectedDayNumber == dayNum

                    Box(
                        modifier = Modifier
                            .width(52.dp)
                            .glassSurface(
                                shape = RoundedCornerShape(14.dp),
                                cornerRadiusDp = 14.dp,
                                tier = when {
                                    isSelected -> GlassTier.ACCENT
                                    tasksOnDay.isNotEmpty() -> GlassTier.CARD
                                    else -> GlassTier.NESTED
                                },
                                accentColor = if (isSelected || tasksOnDay.isNotEmpty()) MaterialTheme.colorScheme.primary else null,
                                isSelected = isSelected,
                                shadowElevation = if (isSelected) 5.dp else 1.dp
                            )
                            .clickable {
                                viewModel.selectDate(currentYear, currentMonth, dayNum)
                            }
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 9.dp)
                        ) {
                            Text(
                                text = dayNum.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            if (tasksOnDay.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "$completed/${tasksOnDay.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Columns for Selected Date in Month
        item {
            val selectedDateStr = String.format(Locale.US, "%04d-%02d-%02d", currentYear, currentMonth + 1, selectedDayNumber)
            val tasksOnSelectedDate = tasksByDateInMonth[selectedDateStr].orEmpty()

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                cornerRadius = 18.dp,
                tier = GlassTier.CARD
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Day $selectedDayNumber • $displayMonthYearStr",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val comp = tasksOnSelectedDate.count { it.isCompleted }
                            Text(
                                text = "$comp of ${tasksOnSelectedDate.size} completed",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Button(
                            onClick = {
                                taskDateTarget = selectedDateStr
                                showAddTaskDialog = true
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("month_add_task_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Task", maxLines = 1, softWrap = false)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (tasksOnSelectedDate.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No tasks set for this date yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            tasksOnSelectedDate.forEach { task ->
                                MonthTaskRow(
                                    task = task,
                                    onToggle = { viewModel.toggleTask(task) },
                                    onDelete = { viewModel.deleteTask(task.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddTaskDialog) {
        AddMonthTaskDialog(
            dayName = "Date $selectedDayNumber",
            availableColumns = effectiveColumns,
            onDismiss = { showAddTaskDialog = false },
            onConfirm = { title, colId, colTitle, priority ->
                viewModel.addTask(
                    title = title,
                    columnId = colId,
                    columnTitle = colTitle,
                    scope = "month",
                    priority = priority,
                    customDate = taskDateTarget
                )
                showAddTaskDialog = false
            }
        )
    }
}

@Composable
fun AddMonthTaskDialog(
    dayName: String,
    availableColumns: List<PlannerColumn>,
    onDismiss: () -> Unit,
    onConfirm: (title: String, columnId: String, colTitle: String, priority: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var selectedCol by remember { mutableStateOf(availableColumns.firstOrNull()) }
    var priority by remember { mutableStateOf("medium") }
    val priorities = listOf("low" to "Low", "medium" to "Medium", "high" to "High")

    GlassDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Add Task for $dayName",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task description") },
                    placeholder = { Text("e.g. Prepare monthly review") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("input_month_task_title"),
                    singleLine = true
                )

                if (availableColumns.isNotEmpty()) {
                    Text("Assign to Task:", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(availableColumns) { index, col ->
                            val isSelected = selectedCol?.id == col.id
                            val chipLabel = if (PlannerDefaults.isAutoColumnTitle(col.title)) {
                                "Task ${index + 1}"
                            } else {
                                col.title
                            }
                            GlassPill(
                                shape = RoundedCornerShape(14.dp),
                                accentColor = MaterialTheme.colorScheme.primary,
                                isSelected = isSelected,
                                modifier = Modifier.clickable { selectedCol = col }
                            ) {
                                Text(
                                    text = chipLabel,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Text("Priority:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    priorities.forEach { (key, label) ->
                        val isSelected = priority == key
                        GlassPill(
                            shape = RoundedCornerShape(14.dp),
                            accentColor = MaterialTheme.colorScheme.secondary,
                            isSelected = isSelected,
                            modifier = Modifier.clickable { priority = key }
                        ) {
                            Text(
                                text = label,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onConfirm(
                            title,
                            selectedCol?.id ?: "col_1",
                            selectedCol?.title ?: "Task 1",
                            priority
                        )
                    }
                },
                shape = RoundedCornerShape(12.dp),
                enabled = title.isNotBlank()
            ) {
                Text("Add Task")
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
fun MonthTaskRow(
    task: PlannerTask,
    onToggle: () -> Unit,
    onDelete: () -> Unit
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
            .clickable { onToggle() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = task.isCompleted,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.padding(end = 4.dp).testTag("checkbox_month_task_${task.id}")
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyMedium,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (task.columnTitle.isNotBlank()) {
                    Text(
                        text = "${PlannerDefaults.displayTaskLabel(task.columnTitle)} • ${task.priority.replaceFirstChar { it.uppercase() }}",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}
