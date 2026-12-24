package com.example.lifeos.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
        const val VERSION = 41

        internal val MIGRATION_40_41 = object : Migration(40, 41) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN sharedCompletionJson TEXT")
            }
        }

        internal val MIGRATION_39_40 = object : Migration(39, 40) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE assets ADD COLUMN maintenanceJson TEXT")
            }
        }

        internal val MIGRATION_38_39 = object : Migration(38, 39) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE assets ADD COLUMN purchaseDate TEXT")
                db.execSQL("ALTER TABLE tasks ADD COLUMN assetDateKind TEXT")
            }
        }

        internal val MIGRATION_37_38 = object : Migration(37, 38) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE assets ADD COLUMN roomName TEXT")
                db.execSQL("ALTER TABLE assets ADD COLUMN boxName TEXT")
                db.execSQL("ALTER TABLE assets ADD COLUMN serialNumber TEXT")
                db.execSQL("ALTER TABLE assets ADD COLUMN boxLabelId TEXT")
            }
        }

        internal val MIGRATION_36_37 = object : Migration(36, 37) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN shoppingItemJson TEXT")
            }
        }

        internal val MIGRATION_35_36 = object : Migration(35, 36) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN sharedAssignmentJson TEXT")
                db.execSQL("ALTER TABLE tasks ADD COLUMN sharedRowReceivedAt INTEGER")
            }
        }

        internal val MIGRATION_34_35 = object : Migration(34, 35) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE shared_lists ADD COLUMN sharingPaused INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE shared_lists ADD COLUMN revokedPackageIdsJson TEXT")
            }
        }

        internal val MIGRATION_33_34 = object : Migration(33, 34) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE shared_lists ADD COLUMN sharingId TEXT")
                db.execSQL("ALTER TABLE shared_lists ADD COLUMN trackedRowsJson TEXT")
                db.execSQL("CREATE UNIQUE INDEX index_shared_lists_sharingId ON shared_lists(sharingId)")
            }
        }

        internal val MIGRATION_32_33 = object : Migration(32, 33) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE shared_lists ADD COLUMN sourcePackageId TEXT")
                db.execSQL(
                    "CREATE UNIQUE INDEX index_shared_lists_sourcePackageId ON shared_lists(sourcePackageId)",
                )
            }
        }

        internal val MIGRATION_31_32 = object : Migration(31, 32) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE people ADD COLUMN contactHistoryJson TEXT")
                db.execSQL("ALTER TABLE tasks ADD COLUMN personCommitment TEXT")
            }
        }

        internal val MIGRATION_30_31 = object : Migration(30, 31) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE people ADD COLUMN specialDaysJson TEXT")
                db.execSQL("ALTER TABLE people ADD COLUMN privateGiftIdeasJson TEXT")
            }
        }

        internal val MIGRATION_29_30 = object : Migration(29, 30) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE attachments ADD COLUMN pageTextsJson TEXT")
            }
        }

        internal val MIGRATION_28_29 = object : Migration(28, 29) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN textRevisionsJson TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE journal_entries ADD COLUMN textRevisionsJson TEXT NOT NULL DEFAULT '[]'")
            }
        }

        internal val MIGRATION_27_28 = object : Migration(27, 28) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE note_links (
                        noteId INTEGER NOT NULL,
                        kind TEXT NOT NULL,
                        targetId INTEGER NOT NULL,
                        subtaskId TEXT NOT NULL,
                        PRIMARY KEY (noteId, kind, targetId, subtaskId),
                        FOREIGN KEY (noteId) REFERENCES tasks(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
            }
        }

        internal val MIGRATION_26_27 = object : Migration(26, 27) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE notebooks (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL)")
                db.execSQL("ALTER TABLE tasks ADD COLUMN notebookId INTEGER")
                db.execSQL("ALTER TABLE tasks ADD COLUMN isNotePinned INTEGER NOT NULL DEFAULT 0")
            }
        }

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

        /** Eskiden yeniye tüm geçişler. Sürüm artınca yeni geçişi buraya ekle. */
        internal val MIGRATIONS: Array<Migration>
            get() = arrayOf(
                MIGRATION_11_12,
                MIGRATION_12_13,
                MIGRATION_13_14,
                MIGRATION_14_15,
                MIGRATION_15_16,
                MIGRATION_16_17,
                MIGRATION_17_18,
                MIGRATION_18_19,
                MIGRATION_19_20,
                MIGRATION_20_21,
                MIGRATION_21_22,
                MIGRATION_22_23,
                MIGRATION_23_24,
                MIGRATION_24_25,
                MIGRATION_25_26,
                MIGRATION_26_27,
                MIGRATION_27_28,
                MIGRATION_28_29,
                MIGRATION_29_30,
                MIGRATION_30_31,
                MIGRATION_31_32,
                MIGRATION_32_33,
                MIGRATION_33_34,
                MIGRATION_34_35,
                MIGRATION_35_36,
                MIGRATION_36_37,
                MIGRATION_37_38,
                MIGRATION_38_39,
                MIGRATION_39_40,
                MIGRATION_40_41,
            )

        /** Eski kurulumlardan kalan Room dosya adları (silinir, migrate edilmez). */
        val LEGACY_DATABASE_NAMES = listOf(
            "task_database",
            "task_database.db",
            "reminder_database",
        )
    }
}
