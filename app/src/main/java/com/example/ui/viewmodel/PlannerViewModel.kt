package com.example.ui.viewmodel

import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.gemini.ChatMessage
import com.example.data.gemini.GeminiChatService
import com.example.data.gemini.MessageSender
import com.example.data.model.PlannerColumn
import com.example.data.model.PlannerTask
import com.example.data.repository.PlannerRepository
import com.example.ui.components.DayProductivityData
import com.example.ui.components.MonthProductivityPoint
import com.example.ui.components.PieSliceData
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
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
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasks: StateFlow<List<PlannerTask>> = repository.observeTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Chatbot state
    private val geminiService = GeminiChatService()
    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                sender = MessageSender.AI,
                text = "Hello! I am your PlanFlow AI Coach. How can I help you organize your day, structure your week, or optimize your habits today?"
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading: StateFlow<Boolean> = _isChatLoading.asStateFlow()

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
                val originalSlotFree = tasksOnTarget.none {
                    (task.columnId.isNotBlank() && it.columnId == task.columnId) ||
                        (task.columnTitle.isNotBlank() && it.columnTitle == task.columnTitle)
                }
                if (originalSlotFree && task.columnId.isNotBlank()) {
                    task.columnId to task.columnTitle
                } else {
                    val freeCol = availableCols.firstOrNull { col ->
                        tasksOnTarget.none { it.columnId == col.id || it.columnTitle == col.title }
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

    // --- AI Chat Actions ---
    fun sendChatMessage(userText: String) {
        val trimmed = userText.trim()
        if (trimmed.isEmpty() || _isChatLoading.value) return

        val priorHistory = _chatMessages.value.filterNot { it.isError }
        val userMsg = ChatMessage(sender = MessageSender.USER, text = trimmed)
        _chatMessages.value = priorHistory + userMsg
        executeChatRequest(priorHistory = priorHistory, trimmedUserMessage = trimmed)
    }

    fun retryLastChatMessage() {
        if (_isChatLoading.value) return
        val current = _chatMessages.value
        val lastUserIdx = current.indexOfLast { it.sender == MessageSender.USER }
        if (lastUserIdx == -1) return

        val lastUserMsg = current[lastUserIdx]
        val priorHistory = current.subList(0, lastUserIdx).filterNot { it.isError }
        _chatMessages.value = priorHistory + lastUserMsg
        executeChatRequest(priorHistory = priorHistory, trimmedUserMessage = lastUserMsg.text)
    }

    private fun executeChatRequest(
        priorHistory: List<ChatMessage>,
        trimmedUserMessage: String
    ) {
        _isChatLoading.value = true
        viewModelScope.launch {
            val currentDate = dateFormat.format(_selectedCalendar.value.time)
            val allTasks = repository.localTasks.value
            val allColumns = repository.localColumns.value
            val todayTasks = allTasks.filter { it.date == currentDate }
            val todayTasksDesc = if (todayTasks.isEmpty()) {
                "None scheduled yet"
            } else {
                todayTasks.joinToString("; ") {
                    "${it.columnTitle}: ${it.title} [${if (it.isCompleted) "Done" else "Pending"}]"
                }
            }
            val unfinishedPreviousCount = allTasks.count {
                !it.isCompleted && it.date.isNotBlank() && it.date < currentDate
            }
            val columnNames = allColumns.joinToString { it.title }
            val summary = "Selected Date: $currentDate, Today's Tasks (${todayTasks.count { it.isCompleted }}/${todayTasks.size} done): $todayTasksDesc, Unfinished Previous Days Tasks: $unfinishedPreviousCount, Available Slots: $columnNames"

            var streamingMsgId: String? = null
            try {
                geminiService.streamMessage(
                    priorHistory = priorHistory,
                    userMessage = trimmedUserMessage,
                    plannerContextSummary = summary
                ).collect { partialText ->
                    _isChatLoading.value = false
                    val currentId = streamingMsgId
                    if (currentId == null) {
                        val aiMsg = ChatMessage(sender = MessageSender.AI, text = partialText)
                        streamingMsgId = aiMsg.id
                        _chatMessages.value = _chatMessages.value + aiMsg
                    } else {
                        _chatMessages.value = _chatMessages.value.map { msg ->
                            if (msg.id == currentId) msg.copy(text = partialText) else msg
                        }
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e("PlannerViewModel", "AI Coach request timed out", e)
                _chatMessages.value = _chatMessages.value + ChatMessage(
                    sender = MessageSender.AI,
                    text = "AI Coach timed out waiting for a response. Please check your internet connection and tap Retry.",
                    isError = true
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("PlannerViewModel", "AI Coach request failed", e)
                _chatMessages.value = _chatMessages.value + ChatMessage(
                    sender = MessageSender.AI,
                    text = formatChatErrorMessage(e),
                    isError = true
                )
            } finally {
                _isChatLoading.value = false
            }
        }
    }

    internal fun formatChatErrorMessage(error: Throwable): String {
        val rawMessage = error.localizedMessage?.takeIf { it.isNotBlank() }
            ?: error.cause?.localizedMessage?.takeIf { it.isNotBlank() }
            ?: error::class.java.simpleName

        return when {
            rawMessage.contains("FirebaseApp", ignoreCase = true) ||
                rawMessage.contains("api key", ignoreCase = true) ||
                rawMessage.contains("api_key", ignoreCase = true) -> {
                "AI Coach is unavailable because Firebase configuration (google-services.json / API key) is missing or invalid in this APK build. Details: $rawMessage"
            }
            rawMessage.contains("403", ignoreCase = true) ||
                rawMessage.contains("appcheck", ignoreCase = true) ||
                rawMessage.contains("app check", ignoreCase = true) ||
                rawMessage.contains("attestation", ignoreCase = true) -> {
                "App verification failed (App Check). Please use a release-signed build with reCAPTCHA configured or launch from AI Studio preview. Details: $rawMessage"
            }
            else -> {
                "Sorry, AI Coach couldn't respond right now: $rawMessage"
            }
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

        val todayStr = dateFormat.format(Date())
        val daysList = mutableListOf<DayProductivityData>()

        for (i in 0 until 7) {
            val dateStr = dateFormat.format(cal.time)
            val shortDay = shortDayFormat.format(cal.time)
            val fullDay = dayNameFormat.format(cal.time)

            val tasksForDay = allTasks.filter { it.date == dateStr }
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

        val monthTasks = allTasks.filter { it.date.startsWith(monthPrefix) }
        val completed = monthTasks.count { it.isCompleted }
        val pending = monthTasks.size - completed

        if (monthTasks.isEmpty()) {
            return listOf(
                PieSliceData("Completed", 0f, Color(0xFF10B981)),
                PieSliceData("Pending", 0f, Color(0xFFF59E0B))
            )
        }

        return listOf(
            PieSliceData("Completed", completed.toFloat(), Color(0xFF10B981)),
            PieSliceData("Pending", pending.toFloat(), Color(0xFFF59E0B))
        )
    }

    // Yearly 12-month trend points (Jan - Dec)
    fun getYearlyProductivityData(allTasks: List<PlannerTask>, currentCal: Calendar): List<MonthProductivityPoint> {
        val selectedYear = currentCal.get(Calendar.YEAR)
        val monthLabels = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

        return monthLabels.mapIndexed { idx, label ->
            val monthNum = idx + 1
            val prefix = String.format(Locale.US, "%04d-%02d", selectedYear, monthNum)
            val tasksInMonth = allTasks.filter { it.date.startsWith(prefix) }
            val total = tasksInMonth.size
            val completed = tasksInMonth.count { it.isCompleted }
            val pct = if (total > 0) ((completed.toFloat() / total) * 100).toInt() else 0

            MonthProductivityPoint(
                monthLabel = label,
                percentage = pct,
                tasksCompleted = completed
            )
        }
    }
}
