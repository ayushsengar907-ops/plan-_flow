package com.example.ui.viewmodel

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.PlannerColumn
import com.example.data.model.PlannerTask
import com.example.data.repository.PlannerRepository
import com.example.ui.components.DayProductivityData
import com.example.ui.components.MonthProductivityPoint
import com.example.ui.components.PieSliceData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class PlannerViewModel(
    private val repository: PlannerRepository
) : ViewModel() {

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayDateFormat = SimpleDateFormat("EEE, MMM d, yyyy", Locale.US)
    private val monthYearFormat = SimpleDateFormat("MMMM yyyy", Locale.US)
    private val dayNameFormat = SimpleDateFormat("EEEE", Locale.US)
    private val shortDayFormat = SimpleDateFormat("EEE", Locale.US)

    // Current selected calendar time
    private val _selectedCalendar = MutableStateFlow(Calendar.getInstance())
    val selectedCalendar = _selectedCalendar.asStateFlow()

    // Formatted date string "YYYY-MM-DD"
    val selectedDateStr: StateFlow<String> = _selectedCalendar
        .map { cal -> dateFormat.format(cal.time) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), dateFormat.format(Date()))

    // Formatted display date e.g. "Thu, Oct 22, 2026"
    val displayDateStr: StateFlow<String> = _selectedCalendar
        .map { cal -> displayDateFormat.format(cal.time) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), displayDateFormat.format(Date()))

    val displayMonthYearStr: StateFlow<String> = _selectedCalendar
        .map { cal -> monthYearFormat.format(cal.time) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), monthYearFormat.format(Date()))

    // All columns and tasks observed from repository
    val columns: StateFlow<List<PlannerColumn>> = repository.observeColumns()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), repository.localColumns.value)

    val tasks: StateFlow<List<PlannerTask>> = repository.observeTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), repository.localTasks.value)

    init {
        viewModelScope.launch {
            repository.initializeUserDataIfNeeded()
        }
    }

    // --- Date Navigation Methods ---
    fun selectDate(year: Int, month: Int, dayOfMonth: Int) {
        val cal = Calendar.getInstance().apply {
            set(year, month, dayOfMonth)
        }
        _selectedCalendar.value = cal
    }

    fun jumpToToday() {
        _selectedCalendar.value = Calendar.getInstance()
    }

    fun previousDay() {
        val cal = _selectedCalendar.value.clone() as Calendar
        cal.add(Calendar.DAY_OF_YEAR, -1)
        _selectedCalendar.value = cal
    }

    fun nextDay() {
        val cal = _selectedCalendar.value.clone() as Calendar
        cal.add(Calendar.DAY_OF_YEAR, 1)
        _selectedCalendar.value = cal
    }

    fun previousMonth() {
        val cal = _selectedCalendar.value.clone() as Calendar
        cal.add(Calendar.MONTH, -1)
        _selectedCalendar.value = cal
    }

    fun nextMonth() {
        val cal = _selectedCalendar.value.clone() as Calendar
        cal.add(Calendar.MONTH, 1)
        _selectedCalendar.value = cal
    }

    // --- Task and Column Actions ---
    fun addTask(
        title: String,
        columnId: String,
        columnTitle: String,
        scope: String = "day",
        priority: String = "medium",
        customDate: String? = null
    ) {
        viewModelScope.launch {
            val date = customDate ?: selectedDateStr.value
            val cal = Calendar.getInstance().apply {
                time = dateFormat.parse(date) ?: Date()
            }
            val dayOfWeek = dayNameFormat.format(cal.time)

            repository.createTask(
                title = title,
                date = date,
                dayOfWeek = dayOfWeek,
                columnId = columnId,
                columnTitle = columnTitle,
                scope = scope,
                priority = priority
            )
        }
    }

    fun updateTask(task: PlannerTask) {
        viewModelScope.launch {
            repository.updateTask(task)
        }
    }

    fun saveOrUpdateSlotTask(
        slotColumnId: String,
        slotColumnTitle: String,
        title: String,
        existingTask: PlannerTask?,
        date: String
    ) {
        viewModelScope.launch {
            val trimmed = title.trim()
            if (trimmed.isEmpty()) return@launch

            val cal = Calendar.getInstance().apply {
                time = dateFormat.parse(date) ?: Date()
            }
            val dayOfWeek = dayNameFormat.format(cal.time)

            if (existingTask != null) {
                val updated = existingTask.copy(
                    title = trimmed,
                    date = date,
                    dayOfWeek = dayOfWeek,
                    columnId = slotColumnId,
                    columnTitle = slotColumnTitle
                )
                repository.updateTask(updated)
            } else {
                repository.createTask(
                    title = trimmed,
                    date = date,
                    dayOfWeek = dayOfWeek,
                    columnId = slotColumnId,
                    columnTitle = slotColumnTitle,
                    scope = "day",
                    priority = "medium"
                )
            }
        }
    }

    fun rolloverTaskToDate(task: PlannerTask, targetDate: String, targetSlotId: String? = null, targetSlotTitle: String? = null) {
        viewModelScope.launch {
            val cal = Calendar.getInstance().apply {
                time = dateFormat.parse(targetDate) ?: Date()
            }
            val dayOfWeek = dayNameFormat.format(cal.time)

            val availableCols = repository.localColumns.value
            val tasksOnTarget = repository.localTasks.value.filter { it.date == targetDate && it.id != task.id }

            val (resolvedSlotId, resolvedSlotTitle) = if (targetSlotId != null) {
                targetSlotId to (targetSlotTitle ?: task.columnTitle)
            } else {
                val originalColumnExists = availableCols.any { it.id == task.columnId }
                val originalSlotFree = originalColumnExists && tasksOnTarget.none {
                    (task.columnId.isNotBlank() && it.columnId == task.columnId) ||
                        (it.columnId.isBlank() && task.columnTitle.isNotBlank() && it.columnTitle == task.columnTitle)
                }
                if (originalSlotFree && task.columnId.isNotBlank()) {
                    task.columnId to (availableCols.firstOrNull { it.id == task.columnId }?.title ?: task.columnTitle)
                } else {
                    val freeCol = availableCols.firstOrNull { col ->
                        tasksOnTarget.none {
                            it.columnId == col.id || (it.columnId.isBlank() && it.columnTitle == col.title)
                        }
                    }
                    if (freeCol != null) {
                        freeCol.id to freeCol.title
                    } else {
                        task.columnId to task.columnTitle
                    }
                }
            }

            if (!task.isCompleted) {
                // Move the incomplete task to the target date so it is removed from earlier days' unfinished list
                val movedTask = task.copy(
                    date = targetDate,
                    dayOfWeek = dayOfWeek,
                    columnId = resolvedSlotId,
                    columnTitle = resolvedSlotTitle
                )
                repository.updateTask(movedTask)
            } else {
                // Copying an already completed historical activity creates a fresh unchecked task for today
                repository.createTask(
                    title = task.title,
                    date = targetDate,
                    dayOfWeek = dayOfWeek,
                    columnId = resolvedSlotId,
                    columnTitle = resolvedSlotTitle,
                    scope = task.scope,
                    priority = task.priority
                )
            }
        }
    }

    fun toggleTask(task: PlannerTask) {
        viewModelScope.launch {
            repository.toggleTaskCompletion(task)
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            repository.deleteTask(taskId)
        }
    }

    fun addNextColumn() {
        viewModelScope.launch {
            repository.createNextAutoColumn()
        }
    }

    fun addColumn(title: String, colorHex: String = "#4F46E5") {
        viewModelScope.launch {
            repository.createColumn(title, colorHex)
        }
    }

    fun deleteColumn(columnId: String) {
        viewModelScope.launch {
            repository.deleteColumn(columnId)
        }
    }

    // --- Statistics and Chart Helpers ---

    // Week stats for Monday through Sunday around the current calendar selection
    fun getWeekProductivityData(allTasks: List<PlannerTask>, currentCal: Calendar): List<DayProductivityData> {
        val cal = currentCal.clone() as Calendar
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val daysFromMonday = if (dayOfWeek == Calendar.SUNDAY) 6 else dayOfWeek - Calendar.MONDAY
        cal.add(Calendar.DAY_OF_YEAR, -daysFromMonday)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)

        val tasksByDate = allTasks.groupBy { it.date }
        val todayStr = dateFormat.format(Date())
        val daysList = ArrayList<DayProductivityData>(7)

        for (i in 0 until 7) {
            val dateStr = dateFormat.format(cal.time)
            val shortDay = shortDayFormat.format(cal.time)
            val fullDay = dayNameFormat.format(cal.time)

            val tasksForDay = tasksByDate[dateStr].orEmpty()
            val total = tasksForDay.size
            val completed = tasksForDay.count { it.isCompleted }

            daysList.add(
                DayProductivityData(
                    dayLabel = shortDay,
                    fullName = fullDay,
                    completedCount = completed,
                    totalCount = total,
                    isToday = dateStr == todayStr
                )
            )
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return daysList
    }

    // Month slices for Pie Chart (Completed vs Pending, or column breakdowns)
    fun getMonthProductivitySlices(allTasks: List<PlannerTask>, currentCal: Calendar): List<PieSliceData> {
        val currentYear = currentCal.get(Calendar.YEAR)
        val currentMonth = currentCal.get(Calendar.MONTH) + 1
        val monthPrefix = String.format(Locale.US, "%04d-%02d", currentYear, currentMonth)

        var total = 0
        var completed = 0
        for (task in allTasks) {
            if (task.date.startsWith(monthPrefix)) {
                total++
                if (task.isCompleted) completed++
            }
        }

        if (total == 0) {
            return listOf(
                PieSliceData("Completed", 0f, Color(0xFF10B981)),
                PieSliceData("Pending", 0f, Color(0xFFF59E0B))
            )
        }

        return listOf(
            PieSliceData("Completed", completed.toFloat(), Color(0xFF10B981)),
            PieSliceData("Pending", (total - completed).toFloat(), Color(0xFFF59E0B))
        )
    }

    // Yearly 12-month trend points (Jan - Dec)
    fun getYearlyProductivityData(allTasks: List<PlannerTask>, currentCal: Calendar): List<MonthProductivityPoint> {
        val selectedYear = currentCal.get(Calendar.YEAR)
        val yearPrefix = "$selectedYear-"
        val monthTotals = IntArray(12)
        val monthCompleted = IntArray(12)

        for (task in allTasks) {
            if (task.date.startsWith(yearPrefix) && task.date.length >= 7) {
                val monthIdx = task.date.substring(5, 7).toIntOrNull()?.minus(1) ?: -1
                if (monthIdx in 0..11) {
                    monthTotals[monthIdx]++
                    if (task.isCompleted) monthCompleted[monthIdx]++
                }
            }
        }

        val monthLabels = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        return monthLabels.mapIndexed { idx, label ->
            val total = monthTotals[idx]
            val completed = monthCompleted[idx]
            val pct = if (total > 0) ((completed.toFloat() / total) * 100).toInt() else 0
            MonthProductivityPoint(
                monthLabel = label,
                percentage = pct,
                tasksCompleted = completed
            )
        }
    }
}
