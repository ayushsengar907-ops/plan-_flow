package com.example.data.model

import androidx.compose.ui.graphics.Color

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
        "Slot 1" to columnPalette[0],
        "Slot 2" to columnPalette[1],
        "Slot 3" to columnPalette[2],
        "Slot 4" to columnPalette[3],
        "Slot 5" to columnPalette[4]
    )

    private val trailingNumberRegex = Regex("""(\d+)$""")

    fun nextAutoColumnNumber(existingColumns: List<PlannerColumn>): Int {
        val maxParsed = existingColumns.maxOfOrNull { col ->
            trailingNumberRegex.find(col.title.trim())?.groupValues?.get(1)?.toIntOrNull()
                ?: trailingNumberRegex.find(col.id.trim())?.groupValues?.get(1)?.toIntOrNull()
                ?: 0
        } ?: 0
        return maxOf(existingColumns.size, maxParsed) + 1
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

fun parseHexColor(hex: String, fallback: Color = Color(0xFF4F46E5)): Color {
    return try {
        val clean = hex.trim().removePrefix("#")
        when (clean.length) {
            6 -> Color((0xFF000000L or clean.toLong(16)).toInt())
            8 -> Color(clean.toLong(16).toInt())
            else -> fallback
        }
    } catch (_: Exception) {
        fallback
    }
}
