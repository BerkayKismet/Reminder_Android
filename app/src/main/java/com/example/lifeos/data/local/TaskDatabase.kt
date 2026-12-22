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
    ],
    version = 26,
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
    abstract fun personalRoutineDao(): PersonalRoutineDao

    companion object {
        const val NAME = "reminder.db"

        internal val MIGRATION_25_26 = object : Migration(25, 26) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN habitPauses TEXT NOT NULL DEFAULT ''")
            }
        }

        internal val MIGRATION_24_25 = object : Migration(24, 25) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS personal_routines (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, payload TEXT NOT NULL)",
                )
            }
        }

        internal val MIGRATION_23_24 = object : Migration(23, 24) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN habitUnit TEXT NOT NULL DEFAULT 'COUNT'")
                db.execSQL("ALTER TABLE habit_logs ADD COLUMN amounts TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE habit_logs ADD COLUMN quickAmount INTEGER NOT NULL DEFAULT 0")
            }
        }

        internal val MIGRATION_22_23 = object : Migration(22, 23) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN workPartSourceId INTEGER")
                db.execSQL("ALTER TABLE tasks ADD COLUMN mutedPlanningSuggestion TEXT")
            }
        }

        internal val MIGRATION_21_22 = object : Migration(21, 22) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN decisionNoteJson TEXT")
                db.execSQL("ALTER TABLE tasks ADD COLUMN decisionSourceId INTEGER")
            }
        }

        internal val MIGRATION_20_21 = object : Migration(20, 21) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE goals ADD COLUMN progressHistory TEXT")
            }
        }

        internal val MIGRATION_19_20 = object : Migration(19, 20) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE projects ADD COLUMN milestones TEXT")
            }
        }

        internal val MIGRATION_18_19 = object : Migration(18, 19) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN additionalPrerequisiteIds TEXT")
            }
        }

        internal val MIGRATION_17_18 = object : Migration(17, 18) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN contextReminderPolicy TEXT")
            }
        }

        internal val MIGRATION_16_17 = object : Migration(16, 17) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN icsEventKey TEXT")
            }
        }

        internal val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN scheduleZoneId TEXT")
            }
        }

        internal val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN planTime TEXT")
            }
        }

        internal val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN deadlineDate TEXT")
            }
        }

        internal val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN repeatOptions TEXT")
            }
        }

        internal val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN allDayEventDays INTEGER")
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
