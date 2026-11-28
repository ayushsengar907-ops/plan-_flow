package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.PlannerTask
import com.example.data.repository.PlannerRepository
import com.example.ui.viewmodel.PlannerViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext<Context>()
        // Clear test preferences before each test to guarantee fresh clean state
        context.getSharedPreferences("planflow_offline_storage", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        context.getSharedPreferences("planflow_settings", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun `read string from context`() {
        val appName = context.getString(R.string.app_name)
        assertEquals("PlanFlow", appName)
    }

    @Test
    fun `fresh repository initializes with empty tasks and no sample or pre-fixed tasks`() = runBlocking {
        val repo = PlannerRepository(context)
        val tasks = repo.observeTasks().first()
        // Must be completely empty: no "sample_1", "Review top daily priorities & plan", etc.
        assertTrue("Expected 0 tasks for fresh user, found ${tasks.size}", tasks.isEmpty())
        assertFalse(tasks.any { it.id.startsWith("sample_") })
    }

    @Test
    fun `creating task and toggling completion on a week day works immediately`() = runBlocking {
        val repo = PlannerRepository(context)
        val viewModel = PlannerViewModel(repo)

        // Add task for Wednesday
        val createResult = repo.createTask(
            title = "Prepare weekly team review",
            date = "2026-10-28",
            dayOfWeek = "Wednesday",
            columnId = "col_2",
            columnTitle = "Slot 2",
            scope = "week"
        )
        assertTrue(createResult.isSuccess)
        val taskId = createResult.getOrThrow()

        val tasksAfterAdd = repo.observeTasks().first()
        assertEquals(1, tasksAfterAdd.size)
        val task = tasksAfterAdd.first()
        assertEquals(taskId, task.id)
        assertFalse(task.isCompleted)

        // Toggle task completion (check option)
        val toggleResult = repo.toggleTaskCompletion(task)
        assertTrue(toggleResult.isSuccess)

        val tasksAfterToggle = repo.observeTasks().first()
        val toggledTask = tasksAfterToggle.first { it.id == taskId }
        assertTrue("Task should be marked as completed after toggle", toggledTask.isCompleted)

        // Toggle back
        repo.toggleTaskCompletion(toggledTask)
        val tasksAfterUntoggle = repo.observeTasks().first()
        assertFalse(tasksAfterUntoggle.first { it.id == taskId }.isCompleted)
    }

    @Test
    fun `tasks can be created, toggled, and persisted cleanly across repository reloads`() = runBlocking {
        val repo1 = PlannerRepository(context)
        val createResult = repo1.createTask(
            title = "Task for local persistence test",
            date = "2026-10-24",
            dayOfWeek = "Saturday",
            columnId = "col_1",
            columnTitle = "Slot 1"
        )
        val taskId = createResult.getOrThrow()
        val initialTask = repo1.observeTasks().first().first { it.id == taskId }
        assertFalse(initialTask.isCompleted)

        // Toggle task
        val toggleResult = repo1.toggleTaskCompletion(initialTask)
        assertTrue(toggleResult.isSuccess)
        val completedTask = repo1.observeTasks().first().first { it.id == taskId }
        assertTrue("Task should be completed", completedTask.isCompleted)

        // Reload repository fresh from disk to simulate app restart
        val repo2 = PlannerRepository(context)
        val reloadedTasks = repo2.observeTasks().first()
        val reloadedTask = reloadedTasks.first { it.id == taskId }
        assertTrue("Task should stay completed across app restart", reloadedTask.isCompleted)

        // Toggle back
        val untoggleResult = repo2.toggleTaskCompletion(reloadedTask)
        assertTrue(untoggleResult.isSuccess)
        val untoggledTask = repo2.observeTasks().first().first { it.id == taskId }
        assertFalse("Task should be uncompleted", untoggledTask.isCompleted)
    }

    @Test
    fun `week productivity calculation handles Sundays and week boundaries correctly`() {
        val repo = PlannerRepository(context)
        val viewModel = PlannerViewModel(repo)

        // Sunday Oct 25, 2026
        val sundayCal = Calendar.getInstance().apply {
            set(2026, Calendar.OCTOBER, 25)
        }

        val dummyTasks = listOf(
            PlannerTask(
                id = "t_1",
                title = "Monday focus",
                date = "2026-10-19",
                dayOfWeek = "Monday",
                isCompleted = true
            ),
            PlannerTask(
                id = "t_2",
                title = "Sunday wrap up",
                date = "2026-10-25",
                dayOfWeek = "Sunday",
                isCompleted = true
            )
        )

        val weekStats = viewModel.getWeekProductivityData(dummyTasks, sundayCal)
        assertEquals(7, weekStats.size)
        // First day of week must be Monday Oct 19
        assertEquals("Mon", weekStats[0].dayLabel)
        assertEquals(1, weekStats[0].completedCount)
        assertEquals(1, weekStats[0].totalCount)
        assertEquals(100, weekStats[0].percentage)

        // Last day of week must be Sunday Oct 25
        assertEquals("Sun", weekStats[6].dayLabel)
        assertEquals(1, weekStats[6].completedCount)
        assertEquals(1, weekStats[6].totalCount)
        assertEquals(100, weekStats[6].percentage)
    }

    @Test
    fun `untouched settings has standard defaults in SharedPreferences`() {
        val settingsPrefs = context.getSharedPreferences("planflow_settings", Context.MODE_PRIVATE)
        // Untouched settings default values
        assertTrue(settingsPrefs.getBoolean("daily_reminder", true))
        assertTrue(settingsPrefs.getBoolean("thursday_reminder", true))
        assertTrue(settingsPrefs.getBoolean("monthly21_reminder", true))
    }

    @Test
    fun `switching unfinished previous activity to present day reduces unfinished count and resolves slot conflicts`() = runBlocking {
        val repo = PlannerRepository(context)
        val viewModel = PlannerViewModel(repo)

        val yesterday = "2026-11-21"
        val today = "2026-11-22"

        // Create 2 unfinished tasks on yesterday (one in col_1, one in col_2)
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

        // Today already has an activity in Slot 1 (col_1)
        repo.createTask(
            title = "Morning workout",
            date = today,
            dayOfWeek = "Sunday",
            columnId = "col_1",
            columnTitle = "Slot 1"
        ).getOrThrow()

        // Verify initial unfinished earlier tasks count for today = 2
        val initialUnfinished = repo.localTasks.value.filter { !it.isCompleted && it.date < today }
        assertEquals(2, initialUnfinished.size)

        // Switch first unfinished task (was col_1) to today
        val firstPrevTask = repo.localTasks.value.first { it.id == prevId1 }
        viewModel.rolloverTaskToDate(firstPrevTask, today)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        kotlinx.coroutines.delay(150)

        // Unfinished earlier tasks must drop from 2 to 1!
        val afterFirstSwitch = repo.localTasks.value.filter { !it.isCompleted && it.date < today }
        assertEquals("Unfinished count must drop from 2 to 1", 1, afterFirstSwitch.size)
        assertEquals(prevId2, afterFirstSwitch.first().id)

        // And the moved task must now be on today in an unoccupied slot (col_3, since col_1 is taken, or col_2 wait - col_2 on today is free!)
        val movedTask1 = repo.localTasks.value.first { it.id == prevId1 }
        assertEquals(today, movedTask1.date)
        assertEquals("col_2", movedTask1.columnId)

        // Switch second unfinished task to today
        val secondPrevTask = repo.localTasks.value.first { it.id == prevId2 }
        viewModel.rolloverTaskToDate(secondPrevTask, today)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        kotlinx.coroutines.delay(150)

        // Unfinished earlier tasks must now be 0!
        val afterSecondSwitch = repo.localTasks.value.filter { !it.isCompleted && it.date < today }
        assertEquals("Unfinished count must drop to 0", 0, afterSecondSwitch.size)

        val todayTasks = repo.localTasks.value.filter { it.date == today }
        assertEquals(3, todayTasks.size)
    }

    @Test
    fun `copying completed previous activity to present day preserves completed record and adds new task`() = runBlocking {
        val repo = PlannerRepository(context)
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
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        kotlinx.coroutines.delay(150)

        val all = repo.localTasks.value
        assertEquals(2, all.size)
        assertTrue(all.any { it.id == doneId && it.isCompleted && it.date == yesterday })
        assertTrue(all.any { it.id != doneId && !it.isCompleted && it.date == today && it.title == "Read 20 pages" })
    }
}

