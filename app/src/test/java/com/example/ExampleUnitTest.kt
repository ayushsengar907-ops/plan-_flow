package com.example

import com.example.data.model.PlannerDefaults
import com.example.data.model.PlannerTask
import com.example.data.repository.PlannerRepository
import com.example.notification.NotificationType
import com.example.notification.PlannerNotificationManager
import com.example.ui.theme.AppColorPalette
import com.example.ui.theme.AppFontStyle
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.AppearanceSettings
import com.example.ui.viewmodel.PlannerViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Calendar

@OptIn(ExperimentalCoroutinesApi::class)
class ExampleUnitTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun switchingUnfinishedPreviousActivityToToday_reducesUnfinishedCount_andResolvesSlotCollision() = runBlocking {
        val repo = PlannerRepository()
        val viewModel = PlannerViewModel(repo)

        val yesterday = "2026-11-21"
        val today = "2026-11-22"

        val prevId1 = repo.createTask(
            title = "Pay electric bill",
            date = yesterday,
            dayOfWeek = "Saturday",
            columnId = "col_1",
            columnTitle = "Slot 1"
        ).getOrThrow()

        val prevId2 = repo.createTask(
            title = "Clean desk",
            date = yesterday,
            dayOfWeek = "Saturday",
            columnId = "col_2",
            columnTitle = "Slot 2"
        ).getOrThrow()

        // Today already has an activity in Slot 1
        repo.createTask(
            title = "Morning workout",
            date = today,
            dayOfWeek = "Sunday",
            columnId = "col_1",
            columnTitle = "Slot 1"
        ).getOrThrow()

        val initialUnfinished = repo.localTasks.value.filter { !it.isCompleted && it.date.isNotBlank() && it.date < today }
        assertEquals(2, initialUnfinished.size)

        // Move first unfinished task to today
        val firstPrevTask = repo.localTasks.value.first { it.id == prevId1 }
        viewModel.rolloverTaskToDate(firstPrevTask, today)
        kotlinx.coroutines.withTimeout(2000) {
            while (repo.localTasks.value.first { it.id == prevId1 }.date != today) {
                kotlinx.coroutines.delay(10)
            }
        }

        val afterFirstSwitch = repo.localTasks.value.filter { !it.isCompleted && it.date.isNotBlank() && it.date < today }
        assertEquals("Unfinished previous activities count should decrease from 2 to 1", 1, afterFirstSwitch.size)
        assertEquals(prevId2, afterFirstSwitch.first().id)

        val movedTask1 = repo.localTasks.value.first { it.id == prevId1 }
        assertEquals(today, movedTask1.date)
        assertEquals("col_2", movedTask1.columnId)

        // Move second unfinished task to today
        val secondPrevTask = repo.localTasks.value.first { it.id == prevId2 }
        viewModel.rolloverTaskToDate(secondPrevTask, today)
        kotlinx.coroutines.withTimeout(2000) {
            while (repo.localTasks.value.first { it.id == prevId2 }.date != today) {
                kotlinx.coroutines.delay(10)
            }
        }

        val afterSecondSwitch = repo.localTasks.value.filter { !it.isCompleted && it.date.isNotBlank() && it.date < today }
        assertEquals("Unfinished previous activities count should decrease to 0", 0, afterSecondSwitch.size)

        val todayTasks = repo.localTasks.value.filter { it.date == today }
        assertEquals(3, todayTasks.size)
    }

    @Test
    fun copyingCompletedPreviousActivityToToday_preservesDoneHistory_andAddsUncheckedCopy() = runBlocking {
        val repo = PlannerRepository()
        val viewModel = PlannerViewModel(repo)

        val yesterday = "2026-11-21"
        val today = "2026-11-22"

        val doneId = repo.createTask(
            title = "Read 20 pages",
            date = yesterday,
            dayOfWeek = "Saturday",
            columnId = "col_1",
            columnTitle = "Slot 1"
        ).getOrThrow()

        val created = repo.localTasks.value.first { it.id == doneId }
        repo.toggleTaskCompletion(created)

        val doneTask = repo.localTasks.value.first { it.id == doneId }
        assertTrue(doneTask.isCompleted)

        viewModel.rolloverTaskToDate(doneTask, today)
        kotlinx.coroutines.withTimeout(2000) {
            while (repo.localTasks.value.size < 2) {
                kotlinx.coroutines.delay(10)
            }
        }

        val all = repo.localTasks.value
        assertEquals(2, all.size)
        assertTrue(all.any { it.id == doneId && it.isCompleted && it.date == yesterday })
        assertTrue(all.any { it.id != doneId && !it.isCompleted && it.date == today && it.title == "Read 20 pages" })
    }

    @Test
    fun saveOrUpdateSlotTask_createsAndUpdatesTaskWithCorrectDayOfWeek() = runBlocking {
        val repo = PlannerRepository()
        val viewModel = PlannerViewModel(repo)

        viewModel.saveOrUpdateSlotTask(
            slotColumnId = "col_1",
            slotColumnTitle = "Slot 1",
            title = "Draft release notes",
            existingTask = null,
            date = "2026-11-26" // Thursday
        )
        kotlinx.coroutines.withTimeout(2000) {
            while (repo.localTasks.value.isEmpty()) kotlinx.coroutines.delay(10)
        }

        val created = repo.localTasks.value.first()
        assertEquals("Thursday", created.dayOfWeek)
        assertEquals("Draft release notes", created.title)

        viewModel.saveOrUpdateSlotTask(
            slotColumnId = "col_1",
            slotColumnTitle = "Slot 1",
            title = "Publish GitHub release",
            existingTask = created,
            date = "2026-11-27" // Friday
        )
        kotlinx.coroutines.withTimeout(2000) {
            while (repo.localTasks.value.first().title != "Publish GitHub release") kotlinx.coroutines.delay(10)
        }

        val updated = repo.localTasks.value.first()
        assertEquals("Friday", updated.dayOfWeek)
        assertEquals("2026-11-27", updated.date)
    }

    @Test
    fun analyticsHelpers_computeWeekMonthAndYearStatsAccurately() {
        val repo = PlannerRepository()
        val viewModel = PlannerViewModel(repo)

        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 26, 12, 0, 0) // Thursday
        }

        val tasks = listOf(
            PlannerTask(id = "1", title = "Mon Done", date = "2026-11-23", isCompleted = true),
            PlannerTask(id = "2", title = "Thu Done", date = "2026-11-26", isCompleted = true),
            PlannerTask(id = "3", title = "Thu Open", date = "2026-11-26", isCompleted = false),
            PlannerTask(id = "4", title = "Jan Done", date = "2026-01-10", isCompleted = true)
        )

        val weekStats = viewModel.getWeekProductivityData(tasks, cal)
        assertEquals(7, weekStats.size)
        assertEquals("Mon", weekStats[0].dayLabel)
        assertEquals(100, weekStats[0].percentage)
        assertEquals("Thu", weekStats[3].dayLabel)
        assertEquals(50, weekStats[3].percentage)

        val monthSlices = viewModel.getMonthProductivitySlices(tasks, cal)
        assertEquals(2f, monthSlices.first { it.label == "Completed" }.value)
        assertEquals(1f, monthSlices.first { it.label == "Pending" }.value)

        val yearly = viewModel.getYearlyProductivityData(tasks, cal)
        assertEquals(12, yearly.size)
        assertEquals(100, yearly[0].percentage) // Jan: 1/1
        assertEquals(66, yearly[10].percentage) // Nov: 2/3 -> 66%
    }

    @Test
    fun computeNextTriggerMillis_handlesBeforeAndAfterCutoffsAndMonthlyRollover() {
        // Nov 20, 2026 at 8:00 PM -> Daily 9 PM should fire same day at 9:00 PM
        val beforeDaily = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 20, 20, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val dailyTarget = Calendar.getInstance().apply {
            timeInMillis = PlannerNotificationManager.computeNextTriggerMillis(NotificationType.DAILY_9PM, beforeDaily)
        }
        assertEquals(20, dailyTarget.get(Calendar.DAY_OF_MONTH))
        assertEquals(21, dailyTarget.get(Calendar.HOUR_OF_DAY))

        // Nov 21, 2026 at 10:30 AM -> Monthly 21st at 10 AM should roll over to Dec 21, 2026
        val afterMonthly = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 21, 10, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val monthlyTarget = Calendar.getInstance().apply {
            timeInMillis = PlannerNotificationManager.computeNextTriggerMillis(NotificationType.MONTHLY_21ST, afterMonthly)
        }
        assertEquals(Calendar.DECEMBER, monthlyTarget.get(Calendar.MONTH))
        assertEquals(21, monthlyTarget.get(Calendar.DAY_OF_MONTH))
        assertEquals(10, monthlyTarget.get(Calendar.HOUR_OF_DAY))
    }

    @Test
    fun automatedColumnAddAndDelete_numbersSequentiallyAndPreservesCompletedHistory() = runBlocking {
        val repo = PlannerRepository()
        val viewModel = PlannerViewModel(repo)

        assertEquals(5, repo.localColumns.value.size)
        assertEquals("Task 1", repo.localColumns.value.first().title)
        assertEquals(6, PlannerDefaults.nextAutoColumnNumber(repo.localColumns.value))

        // Tap 1: adds Task 6 automatically
        viewModel.addNextColumn()
        kotlinx.coroutines.withTimeout(2000) {
            while (repo.localColumns.value.size < 6) kotlinx.coroutines.delay(10)
        }
        assertEquals("Task 6", repo.localColumns.value[5].title)
        assertEquals(7, PlannerDefaults.nextAutoColumnNumber(repo.localColumns.value))

        // Tap 2: adds Task 7 automatically
        viewModel.addNextColumn()
        kotlinx.coroutines.withTimeout(2000) {
            while (repo.localColumns.value.size < 7) kotlinx.coroutines.delay(10)
        }
        assertEquals("Task 7", repo.localColumns.value[6].title)

        val col6 = repo.localColumns.value[5]
        val col7 = repo.localColumns.value[6]
        // Create 1 uncompleted and 1 completed task in column 6
        repo.createTask(
            title = "Pending in Column 6",
            date = "2026-11-27",
            dayOfWeek = "Friday",
            columnId = col6.id,
            columnTitle = col6.title
        ).getOrThrow()
        val doneId = repo.createTask(
            title = "Completed in Column 6",
            date = "2026-11-26",
            dayOfWeek = "Thursday",
            columnId = col6.id,
            columnTitle = col6.title
        ).getOrThrow()
        repo.toggleTaskCompletion(repo.localTasks.value.first { it.id == doneId })

        // Delete column 6 -> removes column and uncompleted task, keeps completed history,
        // and re-indexes remaining 6 columns so actual remaining count is detected
        viewModel.deleteColumn(col6.id)
        kotlinx.coroutines.withTimeout(2000) {
            while (repo.localColumns.value.any { it.id == col6.id }) kotlinx.coroutines.delay(10)
        }

        assertEquals(6, repo.localColumns.value.size)
        assertFalse(repo.localColumns.value.any { it.id == col6.id })
        assertFalse(repo.localTasks.value.any { it.title == "Pending in Column 6" })
        assertTrue(repo.localTasks.value.any { it.id == doneId && it.isCompleted })
        assertEquals("Task 6", repo.localColumns.value.first { it.id == col7.id }.title)
        assertEquals(7, PlannerDefaults.nextAutoColumnNumber(repo.localColumns.value))

        // Deleting column 6 leaves 6 remaining columns, so next auto-add produces Task 7
        viewModel.addNextColumn()
        kotlinx.coroutines.withTimeout(2000) {
            while (repo.localColumns.value.size < 7) kotlinx.coroutines.delay(10)
        }
        assertEquals("Task 7", repo.localColumns.value.last().title)
    }

    @Test
    fun deletingMultipleColumns_detectsActualRemainingCountAndPreventsTaskCollision() = runBlocking {
        val repo = PlannerRepository()
        val viewModel = PlannerViewModel(repo)

        val col2 = repo.localColumns.value[1]
        val col3 = repo.localColumns.value[2]
        val col5 = repo.localColumns.value[4]

        val taskOnCol5Id = repo.createTask(
            title = "Evening wrap-up",
            date = "2026-11-27",
            dayOfWeek = "Friday",
            columnId = col5.id,
            columnTitle = col5.title
        ).getOrThrow()

        viewModel.deleteColumn(col2.id)
        kotlinx.coroutines.withTimeout(2000) {
            while (repo.localColumns.value.any { it.id == col2.id }) kotlinx.coroutines.delay(10)
        }
        viewModel.deleteColumn(col3.id)
        kotlinx.coroutines.withTimeout(2000) {
            while (repo.localColumns.value.any { it.id == col3.id }) kotlinx.coroutines.delay(10)
        }

        // 3 columns remain -> titles re-indexed 1..3 and next add must be 4
        assertEquals(3, repo.localColumns.value.size)
        assertEquals(listOf("Task 1", "Task 2", "Task 3"), repo.localColumns.value.map { it.title })
        assertEquals(4, PlannerDefaults.nextAutoColumnNumber(repo.localColumns.value))

        // Task originally on col_5 remains bound by columnId and synced to Task 3
        val updatedTask5 = repo.localTasks.value.first { it.id == taskOnCol5Id }
        assertEquals(col5.id, updatedTask5.columnId)
        assertEquals("Task 3", updatedTask5.columnTitle)

        // Adding a new column adds Task 4 with unique ID (no collision with existing tasks)
        viewModel.addNextColumn()
        kotlinx.coroutines.withTimeout(2000) {
            while (repo.localColumns.value.size < 4) kotlinx.coroutines.delay(10)
        }
        val addedCol = repo.localColumns.value.last()
        assertEquals("Task 4", addedCol.title)
        assertFalse(addedCol.id == col5.id)
        assertEquals("Task 3", PlannerDefaults.displayTaskLabel("Slot 3"))
    }

    @Test
    fun deleteColumn_preventsDeletingLastRemainingColumn() = runBlocking {
        val repo = PlannerRepository()

        while (repo.localColumns.value.size > 1) {
            val res = repo.deleteColumn(repo.localColumns.value.last().id)
            assertTrue(res.isSuccess)
        }
        assertEquals(1, repo.localColumns.value.size)

        val blocked = repo.deleteColumn(repo.localColumns.value.first().id)
        assertTrue(blocked.isFailure)
        assertEquals(1, repo.localColumns.value.size)
    }

    @Test
    fun appearanceSettings_defaultsAndFromStoredNames_resolveSafely() {
        val defaultSettings = AppearanceSettings()
        assertTrue(defaultSettings.isDefault)
        assertEquals(AppThemeMode.SYSTEM, defaultSettings.themeMode)
        assertEquals(AppColorPalette.INDIGO, defaultSettings.colorPalette)
        assertEquals(AppFontStyle.DEFAULT, defaultSettings.fontStyle)

        val customized = AppearanceSettings.fromStoredNames(
            themeName = AppThemeMode.DARK.name,
            paletteName = AppColorPalette.EMERALD.name,
            fontName = AppFontStyle.PLAYFAIR_DISPLAY.name
        )
        assertFalse(customized.isDefault)
        assertEquals(AppThemeMode.DARK, customized.themeMode)
        assertEquals(AppColorPalette.EMERALD, customized.colorPalette)
        assertEquals(AppFontStyle.PLAYFAIR_DISPLAY, customized.fontStyle)

        val fallback = AppearanceSettings.fromStoredNames(
            themeName = "UNKNOWN_MODE",
            paletteName = null,
            fontName = "LEGACY_FONT"
        )
        assertTrue(fallback.isDefault)
        assertEquals(AppThemeMode.SYSTEM, fallback.themeMode)
        assertEquals(AppColorPalette.INDIGO, fallback.colorPalette)
        assertEquals(AppFontStyle.DEFAULT, fallback.fontStyle)
    }
}
