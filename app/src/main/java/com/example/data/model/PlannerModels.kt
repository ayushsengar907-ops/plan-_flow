package com.example.data.model

data class PlannerColumn(
    val id: String = "",
    val userId: String = "local",
    val title: String = "",
    val order: Int = 0,
    val colorHex: String = "#4F46E5"
)

data class PlannerTask(
    val id: String = "",
    val userId: String = "local",
    val title: String = "",
    val date: String = "", // YYYY-MM-DD
    val dayOfWeek: String = "", // Monday, Tuesday, etc.
    val columnId: String = "",
    val columnTitle: String = "",
    val isCompleted: Boolean = false,
    val scope: String = "day", // day, week, month
    val priority: String = "medium" // low, medium, high
)

object PlannerDefaults {
    val columnPalette = listOf(
        "#4F46E5",
        "#06B6D4",
        "#10B981",
        "#F59E0B",
        "#8B5CF6",
        "#EC4899",
        "#EF4444"
    )

    val defaultColumnTitles = listOf(
        "Task 1" to columnPalette[0],
        "Task 2" to columnPalette[1],
        "Task 3" to columnPalette[2],
        "Task 4" to columnPalette[3],
        "Task 5" to columnPalette[4]
    )

    private val autoColumnTitleRegex = Regex("""^(?:Slot|Task)\s+(\d+)$""", RegexOption.IGNORE_CASE)

    fun isAutoColumnTitle(title: String): Boolean {
        return autoColumnTitleRegex.matches(title.trim())
    }

    fun autoTitleForNumber(number: Int): String {
        return "Task $number"
    }

    fun displayTaskLabel(columnTitle: String): String {
        val trimmed = columnTitle.trim()
        val match = autoColumnTitleRegex.matchEntire(trimmed)
        return if (match != null) {
            "Task ${match.groupValues[1]}"
        } else {
            trimmed
        }
    }

    fun nextAutoColumnNumber(existingColumns: List<PlannerColumn>): Int {
        return existingColumns.size + 1
    }

    fun reindexColumns(columns: List<PlannerColumn>): List<PlannerColumn> {
        return columns
            .sortedBy { it.order }
            .mapIndexed { idx, col ->
                val updatedTitle = if (isAutoColumnTitle(col.title) || col.title.isBlank()) {
                    autoTitleForNumber(idx + 1)
                } else {
                    col.title
                }
                col.copy(order = idx, title = updatedTitle)
            }
    }

    fun autoColorForSlotNumber(slotNumber: Int): String {
        val idx = ((slotNumber - 1).coerceAtLeast(0)) % columnPalette.size
        return columnPalette[idx]
    }
}

object ProductivityRemarkHelper {
    fun getRemark(percentage: Int): String {
        return when {
            percentage == 0 -> "Ready to start your day? Let's take the first step!"
            percentage in 1..25 -> "Good start! Keep the momentum building."
            percentage in 26..50 -> "Making steady progress! You're nearly halfway there."
            percentage in 51..75 -> "Over halfway done! Fantastic focus and energy."
            percentage in 76..99 -> "Almost at the finish line! Finish strong."
            percentage >= 100 -> "Outstanding! 100% completed today — Productivity Champion!"
            else -> "Stay focused and achieve your goals!"
        }
    }
}
