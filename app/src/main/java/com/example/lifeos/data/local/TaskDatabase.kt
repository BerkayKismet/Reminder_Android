package com.example.lifeos.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.lifeos.data.local.dao.NoteLinkDao
import com.example.lifeos.data.local.entity.NoteLinkEntity
import com.example.lifeos.data.local.dao.NotebookDao
import com.example.lifeos.data.local.entity.NotebookEntity
import com.example.lifeos.data.local.dao.AssetDao
import com.example.lifeos.data.local.dao.AttachmentDao
import com.example.lifeos.data.local.dao.CategoryDao
import com.example.lifeos.data.local.dao.ExpenseLogDao
import com.example.lifeos.data.local.dao.GoalDao
import com.example.lifeos.data.local.dao.HabitCompletionDao
import com.example.lifeos.data.local.dao.JournalEntryDao
import com.example.lifeos.data.local.dao.PersonalRoutineDao
import com.example.lifeos.data.local.dao.PersonDao
import com.example.lifeos.data.local.dao.PlaceDao
import com.example.lifeos.data.local.dao.ProjectDao
import com.example.lifeos.data.local.dao.SharedListDao
import com.example.lifeos.data.local.dao.TaskDao
import com.example.lifeos.data.local.entity.AssetEntity
import com.example.lifeos.data.local.entity.AttachmentEntity
import com.example.lifeos.data.local.entity.CategoryEntity
import com.example.lifeos.data.local.entity.ExpenseLogEntity
import com.example.lifeos.data.local.entity.GoalEntity
import com.example.lifeos.data.local.entity.HabitCompletionEntity
import com.example.lifeos.data.local.entity.JournalEntryEntity
import com.example.lifeos.data.local.entity.PersonalRoutineEntity
import com.example.lifeos.data.local.entity.PersonEntity
import com.example.lifeos.data.local.entity.PlaceEntity
import com.example.lifeos.data.local.entity.ProjectEntity
import com.example.lifeos.data.local.entity.SharedListEntity
import com.example.lifeos.data.local.entity.TaskEntity

@Database(
    entities = [
        TaskEntity::class,
        CategoryEntity::class,
        HabitCompletionEntity::class,
        PersonEntity::class,
        AssetEntity::class,
        SharedListEntity::class,
        ProjectEntity::class,
        PlaceEntity::class,
        GoalEntity::class,
        JournalEntryEntity::class,
        AttachmentEntity::class,
        ExpenseLogEntity::class,
        PersonalRoutineEntity::class,
        NotebookEntity::class,
        NoteLinkEntity::class,
    ],
    version = TaskDatabase.VERSION,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class TaskDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun categoryDao(): CategoryDao
    abstract fun habitCompletionDao(): HabitCompletionDao
    abstract fun personDao(): PersonDao
    abstract fun assetDao(): AssetDao
    abstract fun sharedListDao(): SharedListDao
    abstract fun projectDao(): ProjectDao
    abstract fun placeDao(): PlaceDao
    abstract fun goalDao(): GoalDao
    abstract fun journalEntryDao(): JournalEntryDao
    abstract fun attachmentDao(): AttachmentDao
    abstract fun expenseLogDao(): ExpenseLogDao
    abstract fun personalRoutineDao(): PersonalRoutineDao

    abstract fun notebookDao(): NotebookDao
    abstract fun noteLinkDao(): NoteLinkDao

    companion object {
        const val NAME = "reminder.db"
        const val VERSION = 1
    }
}
