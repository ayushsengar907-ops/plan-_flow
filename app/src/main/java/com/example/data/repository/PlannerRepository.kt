package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.model.PlannerColumn
import com.example.data.model.PlannerDefaults
import com.example.data.model.PlannerTask
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class PlannerRepository(
    context: Context? = null
) {
    private val appContext: Context? = context?.applicationContext
    private val stateMutex = Mutex()

    private val prefs by lazy {
        appContext?.getSharedPreferences("planflow_offline_storage", Context.MODE_PRIVATE)
    }

    // In-memory state for instantaneous UI reactivity
    private val _localColumns = MutableStateFlow<List<PlannerColumn>>(emptyList())
    val localColumns = _localColumns.asStateFlow()

    private val _localTasks = MutableStateFlow<List<PlannerTask>>(emptyList())
    val localTasks = _localTasks.asStateFlow()

    init {
        loadDataOrSeedDefaults()
    }

    private fun loadDataOrSeedDefaults() {
        // 1. Try loading columns from disk and normalize numbering/legacy Slot titles
        val savedColumns = loadLocalColumnsFromDisk()
        val loadedColumns = if (!savedColumns.isNullOrEmpty()) {
            val normalized = PlannerDefaults.reindexColumns(savedColumns)
            if (normalized != savedColumns) {
                saveLocalColumnsToDisk(normalized)
            }
            normalized
        } else {
            val initial = PlannerDefaults.defaultColumnTitles.mapIndexed { index, (title, color) ->
                PlannerColumn(
                    id = "col_${index + 1}",
                    userId = "local",
                    title = title,
                    order = index,
                    colorHex = color
                )
            }
            saveLocalColumnsToDisk(initial)
            initial
        }
        _localColumns.value = loadedColumns

        // 2. Try loading tasks from disk
        val columnTitleById = loadedColumns.associate { it.id to it.title }
        val savedTasks = loadLocalTasksFromDisk()
        if (savedTasks != null) {
            // Strip out any legacy sample_ tasks and normalize legacy Slot column labels
            val cleanedTasks = savedTasks
                .filterNot { it.id.startsWith("sample_") }
                .map { task ->
                    val syncedTitle = columnTitleById[task.columnId]
                        ?: PlannerDefaults.displayTaskLabel(task.columnTitle)
                    if (syncedTitle != task.columnTitle) task.copy(columnTitle = syncedTitle) else task
                }
            _localTasks.value = cleanedTasks
            if (cleanedTasks != savedTasks) {
                saveLocalTasksToDisk(cleanedTasks)
            }
        } else {
            // Clean empty slate for users - no pre-fixed sample tasks
            _localTasks.value = emptyList()
            saveLocalTasksToDisk(emptyList())
        }
    }

    private fun saveLocalTasksToDisk(tasks: List<PlannerTask>) {
        val p = prefs ?: return
        try {
            val array = JSONArray()
            tasks.forEach { t ->
                val obj = JSONObject().apply {
                    put("id", t.id)
                    put("userId", t.userId)
                    put("title", t.title)
                    put("date", t.date)
                    put("dayOfWeek", t.dayOfWeek)
                    put("columnId", t.columnId)
                    put("columnTitle", t.columnTitle)
                    put("isCompleted", t.isCompleted)
                    put("scope", t.scope)
                    put("priority", t.priority)
                }
                array.put(obj)
            }
            p.edit().putString("saved_tasks_json", array.toString()).apply()
        } catch (e: Exception) {
            Log.e("PlannerRepository", "Error saving tasks locally", e)
        }
    }

    private fun loadLocalTasksFromDisk(): List<PlannerTask>? {
        val p = prefs ?: return null
        val jsonStr = p.getString("saved_tasks_json", null) ?: return null
        return try {
            val array = JSONArray(jsonStr)
            val list = mutableListOf<PlannerTask>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    PlannerTask(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        userId = obj.optString("userId", "local"),
                        title = obj.optString("title", ""),
                        date = obj.optString("date", ""),
                        dayOfWeek = obj.optString("dayOfWeek", ""),
                        columnId = obj.optString("columnId", ""),
                        columnTitle = obj.optString("columnTitle", ""),
                        isCompleted = obj.optBoolean("isCompleted", false),
                        scope = obj.optString("scope", "day"),
                        priority = obj.optString("priority", "medium")
                    )
                )
            }
            list
        } catch (e: Exception) {
            Log.e("PlannerRepository", "Error loading tasks locally", e)
            null
        }
    }

    private fun saveLocalColumnsToDisk(columns: List<PlannerColumn>) {
        val p = prefs ?: return
        try {
            val array = JSONArray()
            columns.forEach { c ->
                val obj = JSONObject().apply {
                    put("id", c.id)
                    put("userId", c.userId)
                    put("title", c.title)
                    put("order", c.order)
                    put("colorHex", c.colorHex)
                }
                array.put(obj)
            }
            p.edit().putString("saved_columns_json", array.toString()).apply()
        } catch (e: Exception) {
            Log.e("PlannerRepository", "Error saving columns locally", e)
        }
    }

    private fun loadLocalColumnsFromDisk(): List<PlannerColumn>? {
        val p = prefs ?: return null
        val jsonStr = p.getString("saved_columns_json", null) ?: return null
        return try {
            val array = JSONArray(jsonStr)
            val list = mutableListOf<PlannerColumn>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    PlannerColumn(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        userId = obj.optString("userId", "local"),
                        title = obj.optString("title", ""),
                        order = obj.optInt("order", i),
                        colorHex = obj.optString("colorHex", "#4F46E5")
                    )
                )
            }
            list
        } catch (e: Exception) {
            Log.e("PlannerRepository", "Error loading columns locally", e)
            null
        }
    }

    suspend fun initializeUserDataIfNeeded() {
        if (_localColumns.value.isNotEmpty()) return
        withContext(Dispatchers.IO) {
            stateMutex.withLock {
                if (_localColumns.value.isEmpty()) {
                    loadDataOrSeedDefaults()
                }
            }
        }
    }

    fun observeColumns(): Flow<List<PlannerColumn>> = _localColumns.asStateFlow()

    suspend fun createNextAutoColumn(): Result<PlannerColumn> = withContext(Dispatchers.IO) {
        stateMutex.withLock {
            val nextNum = PlannerDefaults.nextAutoColumnNumber(_localColumns.value)
            val nextOrder = _localColumns.value.size
            val col = PlannerColumn(
                id = UUID.randomUUID().toString(),
                userId = "local",
                title = PlannerDefaults.autoTitleForNumber(nextNum),
                order = nextOrder,
                colorHex = PlannerDefaults.autoColorForSlotNumber(nextNum)
            )
            _localColumns.value = _localColumns.value + col
            saveLocalColumnsToDisk(_localColumns.value)
            Result.success(col)
        }
    }

    suspend fun createColumn(title: String, colorHex: String = "#4F46E5"): Result<String> = withContext(Dispatchers.IO) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return@withContext Result.failure(IllegalArgumentException("Column title cannot be empty"))

        stateMutex.withLock {
            val nextOrder = (_localColumns.value.maxOfOrNull { it.order } ?: -1) + 1
            val colId = UUID.randomUUID().toString()
            val col = PlannerColumn(
                id = colId,
                userId = "local",
                title = trimmed,
                order = nextOrder,
                colorHex = colorHex
            )

            _localColumns.value = _localColumns.value + col
            saveLocalColumnsToDisk(_localColumns.value)
            Result.success(colId)
        }
    }

    suspend fun deleteColumn(columnId: String): Result<Unit> = withContext(Dispatchers.IO) {
        stateMutex.withLock {
            if (_localColumns.value.size <= 1) {
                return@withLock Result.failure(IllegalStateException("At least one column must remain"))
            }
            val removed = _localColumns.value.firstOrNull { it.id == columnId }
                ?: return@withLock Result.success(Unit)

            val updatedColumns = PlannerDefaults.reindexColumns(
                _localColumns.value.filterNot { it.id == columnId }
            )
            _localColumns.value = updatedColumns
            saveLocalColumnsToDisk(updatedColumns)

            val updatedTitleById = updatedColumns.associate { it.id to it.title }
            // Remove uncompleted tasks tied to the deleted column while preserving completed history,
            // and sync titles for remaining columns so labels match renumbered task indices.
            val updatedTasks = _localTasks.value
                .filterNot { task ->
                    !task.isCompleted && (
                        task.columnId == removed.id ||
                            (task.columnId.isBlank() &&
                                PlannerDefaults.displayTaskLabel(task.columnTitle) ==
                                PlannerDefaults.displayTaskLabel(removed.title))
                        )
                }
                .map { task ->
                    val newTitle = updatedTitleById[task.columnId]
                    if (newTitle != null && newTitle != task.columnTitle) {
                        task.copy(columnTitle = newTitle)
                    } else {
                        task
                    }
                }
            if (updatedTasks != _localTasks.value) {
                _localTasks.value = updatedTasks
                saveLocalTasksToDisk(updatedTasks)
            }
            Result.success(Unit)
        }
    }

    fun observeTasks(): Flow<List<PlannerTask>> = _localTasks.asStateFlow()

    suspend fun createTask(
        title: String,
        date: String,
        dayOfWeek: String,
        columnId: String,
        columnTitle: String,
        scope: String = "day",
        priority: String = "medium"
    ): Result<String> = withContext(Dispatchers.IO) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return@withContext Result.failure(IllegalArgumentException("Task title cannot be empty"))

        stateMutex.withLock {
            val taskId = UUID.randomUUID().toString()
            val task = PlannerTask(
                id = taskId,
                userId = "local",
                title = trimmed,
                date = date,
                dayOfWeek = dayOfWeek,
                columnId = columnId,
                columnTitle = columnTitle,
                isCompleted = false,
                scope = scope,
                priority = priority
            )

            _localTasks.value = _localTasks.value + task
            saveLocalTasksToDisk(_localTasks.value)
            Result.success(taskId)
        }
    }

    suspend fun updateTask(updatedTask: PlannerTask): Result<Unit> = withContext(Dispatchers.IO) {
        stateMutex.withLock {
            val cleaned = updatedTask.copy(title = updatedTask.title.trim())
            _localTasks.value = _localTasks.value.map { if (it.id == cleaned.id) cleaned else it }
            saveLocalTasksToDisk(_localTasks.value)
            Result.success(Unit)
        }
    }

    suspend fun toggleTaskCompletion(task: PlannerTask): Result<Unit> = withContext(Dispatchers.IO) {
        stateMutex.withLock {
            val currentTask = _localTasks.value.firstOrNull { it.id == task.id } ?: task
            val updated = currentTask.copy(isCompleted = !currentTask.isCompleted)

            _localTasks.value = _localTasks.value.map { if (it.id == task.id) updated else it }
            saveLocalTasksToDisk(_localTasks.value)
            Result.success(Unit)
        }
    }

    suspend fun deleteTask(taskId: String): Result<Unit> = withContext(Dispatchers.IO) {
        stateMutex.withLock {
            _localTasks.value = _localTasks.value.filterNot { it.id == taskId }
            saveLocalTasksToDisk(_localTasks.value)
            Result.success(Unit)
        }
    }
}
