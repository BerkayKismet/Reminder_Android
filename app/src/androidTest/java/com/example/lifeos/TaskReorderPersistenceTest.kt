package com.example.lifeos

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.lifeos.data.local.TaskDatabase
import com.example.lifeos.data.local.entity.CategoryEntity
import com.example.lifeos.data.repository.DefaultTaskRepository
import com.example.lifeos.domain.model.Task
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TaskReorderPersistenceTest {
    @Test
    fun failedReorderKeepsPreviousOrderAndCanBeRetried() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, TaskDatabase::class.java).build()
        try {
            database.categoryDao().insertCategory(CategoryEntity(id = 1L, name = "Order", color = 0L))
            val repository = DefaultTaskRepository(database)
            repository.insertTask(Task(id = 1L, title = "A", categoryId = 1L, manualOrder = 0))
            repository.insertTask(Task(id = 2L, title = "B", categoryId = 1L, manualOrder = 1))
            val sqlite = database.openHelper.writableDatabase
            sqlite.execSQL(
                "CREATE TRIGGER fail_reorder BEFORE UPDATE ON tasks WHEN NEW.id = 1 " +
                    "BEGIN SELECT RAISE(ABORT, 'fail'); END",
            )

            val failed = runCatching { repository.reorderTasks(listOf(2L, 1L)) }

            assertTrue(failed.isFailure)
            assertEquals(0, repository.getTaskById(1L)?.manualOrder)
            assertEquals(1, repository.getTaskById(2L)?.manualOrder)

            sqlite.execSQL("DROP TRIGGER fail_reorder")
            repository.reorderTasks(listOf(2L, 1L))

            assertEquals(1, repository.getTaskById(1L)?.manualOrder)
            assertEquals(0, repository.getTaskById(2L)?.manualOrder)
        } finally {
            database.close()
        }
    }
}
