package com.example.lifeos.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.lifeos.data.local.dao.AssetDao
import com.example.lifeos.data.local.dao.AttachmentDao
import com.example.lifeos.data.local.dao.CategoryDao
import com.example.lifeos.data.local.dao.ExpenseLogDao
import com.example.lifeos.data.local.dao.GoalDao
import com.example.lifeos.data.local.dao.HabitCompletionDao
import com.example.lifeos.data.local.dao.JournalEntryDao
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
    ],
    version = 12,
    exportSchema = false,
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

    companion object {
        const val NAME = "reminder.db"

        internal val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN planTime TEXT")
            }
        }

        /** Eski kurulumlardan kalan Room dosya adları (silinir, migrate edilmez). */
        val LEGACY_DATABASE_NAMES = listOf(
            "task_database",
            "task_database.db",
            "reminder_database",
        )
    }
}
