package com.example.lifeos.di

import android.content.Context
import androidx.room.Room
import com.example.lifeos.data.local.TaskDatabase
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
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideTaskDatabase(
        @ApplicationContext context: Context,
    ): TaskDatabase {
        // Eski şema / bozulmuş dosyaları taşıma; tek temiz DB dosyası kullan.
        TaskDatabase.LEGACY_DATABASE_NAMES.forEach { legacyName ->
            context.deleteDatabase(legacyName)
        }

        return Room.databaseBuilder(
            context,
            TaskDatabase::class.java,
            TaskDatabase.NAME,
        )
            // Şema yükseltme/düşürmede migration yoksa DB yeniden oluşturulur.
            // Not: fallbackToDestructiveMigrationOnDowngrade() çağırma — requireMigration'ı
            // tekrar true yapıp upgrade fallback'ini iptal eder (Room 2.8).
            .addMigrations(
                TaskDatabase.MIGRATION_11_12,
                TaskDatabase.MIGRATION_12_13,
                TaskDatabase.MIGRATION_13_14,
                TaskDatabase.MIGRATION_14_15,
                TaskDatabase.MIGRATION_15_16,
                TaskDatabase.MIGRATION_16_17,
                TaskDatabase.MIGRATION_17_18,
                TaskDatabase.MIGRATION_18_19,
                TaskDatabase.MIGRATION_19_20,
                TaskDatabase.MIGRATION_20_21,
                TaskDatabase.MIGRATION_21_22,
                TaskDatabase.MIGRATION_22_23,
                TaskDatabase.MIGRATION_23_24,
                TaskDatabase.MIGRATION_24_25,
                TaskDatabase.MIGRATION_25_26,
                TaskDatabase.MIGRATION_26_27,
                TaskDatabase.MIGRATION_27_28,
                TaskDatabase.MIGRATION_28_29,
                TaskDatabase.MIGRATION_29_30,
                TaskDatabase.MIGRATION_30_31,
                TaskDatabase.MIGRATION_31_32,
                TaskDatabase.MIGRATION_32_33,
                TaskDatabase.MIGRATION_33_34,
                TaskDatabase.MIGRATION_34_35,
                TaskDatabase.MIGRATION_35_36,
                TaskDatabase.MIGRATION_36_37,
                TaskDatabase.MIGRATION_37_38,
                TaskDatabase.MIGRATION_38_39,
                TaskDatabase.MIGRATION_39_40,
                TaskDatabase.MIGRATION_40_41,
            )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    }

    @Provides
    fun provideTaskDao(database: TaskDatabase): TaskDao = database.taskDao()

    @Provides
    fun provideCategoryDao(database: TaskDatabase): CategoryDao = database.categoryDao()

    @Provides
    fun provideHabitCompletionDao(database: TaskDatabase): HabitCompletionDao =
        database.habitCompletionDao()

    @Provides
    fun providePersonDao(database: TaskDatabase): PersonDao = database.personDao()

    @Provides
    fun provideAssetDao(database: TaskDatabase): AssetDao = database.assetDao()

    @Provides
    fun provideSharedListDao(database: TaskDatabase): SharedListDao = database.sharedListDao()

    @Provides
    fun provideProjectDao(database: TaskDatabase): ProjectDao = database.projectDao()

    @Provides
    fun providePlaceDao(database: TaskDatabase): PlaceDao = database.placeDao()

    @Provides
    fun provideGoalDao(database: TaskDatabase): GoalDao = database.goalDao()

    @Provides
    fun provideJournalEntryDao(database: TaskDatabase): JournalEntryDao = database.journalEntryDao()

    @Provides
    fun provideAttachmentDao(database: TaskDatabase): AttachmentDao = database.attachmentDao()

    @Provides
    fun provideExpenseLogDao(database: TaskDatabase): ExpenseLogDao = database.expenseLogDao()
}
