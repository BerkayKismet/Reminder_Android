package com.example.lifeos.di

import com.example.lifeos.data.attachment.ContentResolverAttachmentReader
import com.example.lifeos.data.backup.BackupManager
import com.example.lifeos.data.backup.DefaultBackupRecoveryRepository
import com.example.lifeos.data.calendar.CalendarContractDeviceCalendarGateway
import com.example.lifeos.data.contacts.ContactsContractGateway
import com.example.lifeos.data.device.DefaultDeviceReadinessRepository
import com.example.lifeos.domain.repository.DeviceReadinessRepository
import com.example.lifeos.data.preferences.DefaultEditorDraftRepository
import com.example.lifeos.data.preferences.DefaultLifeReviewProgressRepository
import com.example.lifeos.data.preferences.DefaultTodayFocusRepository
import com.example.lifeos.data.preferences.DefaultFocusSessionRepository
import com.example.lifeos.data.preferences.DefaultSavedViewRepository
import com.example.lifeos.data.preferences.DefaultTaskTemplateRepository
import com.example.lifeos.data.preferences.DefaultUserPreferencesRepository
import com.example.lifeos.domain.calendar.DeviceCalendarGateway
import com.example.lifeos.domain.contacts.ContactsGateway
import com.example.lifeos.data.health.HealthConnectClientGateway
import com.example.lifeos.data.attachment.RoomDocumentTextStore
import com.example.lifeos.data.ocr.MlKitReceiptTextRecognizer
import com.example.lifeos.domain.attachment.DocumentImageReader
import com.example.lifeos.domain.attachment.DocumentTextStore
import com.example.lifeos.platform.attachment.OnDeviceDocumentImageReader
import com.example.lifeos.data.repository.DefaultAssetRepository
import com.example.lifeos.data.preferences.DefaultJournalTemplateRepository
import com.example.lifeos.data.repository.DefaultAttachmentRepository
import com.example.lifeos.data.repository.DefaultCategoryRepository
import com.example.lifeos.data.repository.DefaultExpenseRepository
import com.example.lifeos.data.repository.DefaultGoalRepository
import com.example.lifeos.data.repository.DefaultHabitRepository
import com.example.lifeos.data.repository.DefaultJournalRepository
import com.example.lifeos.data.repository.DefaultNotebookRepository
import com.example.lifeos.data.backup.SafMarkdownDocumentWriter
import com.example.lifeos.data.repository.SafSharedListPackageRepository
import com.example.lifeos.domain.repository.FamilyCalendarRepository
import com.example.lifeos.domain.repository.SharedListPackageRepository
import com.example.lifeos.domain.repository.MarkdownDocumentWriter
import com.example.lifeos.data.repository.DefaultPersonalRoutineRepository
import com.example.lifeos.data.repository.DefaultPersonRepository
import com.example.lifeos.data.repository.DefaultPlaceRepository
import com.example.lifeos.data.repository.DefaultProjectRepository
import com.example.lifeos.data.repository.DefaultSharedListRepository
import com.example.lifeos.data.repository.DefaultTaskRepository
import com.example.lifeos.data.repository.RoomWeeklyDistributionRepository
import com.example.lifeos.domain.attachment.ContentAttachmentReader
import com.example.lifeos.domain.health.HealthConnectGateway
import com.example.lifeos.domain.ocr.ReceiptTextRecognizer
import com.example.lifeos.domain.repository.AssetRepository
import com.example.lifeos.domain.repository.AttachmentRepository
import com.example.lifeos.domain.repository.BackupRecoveryRepository
import com.example.lifeos.domain.repository.BackupRepository
import com.example.lifeos.domain.repository.CategoryRepository
import com.example.lifeos.domain.repository.EditorDraftRepository
import com.example.lifeos.domain.repository.LifeReviewProgressRepository
import com.example.lifeos.domain.repository.TodayFocusRepository
import com.example.lifeos.domain.repository.ExpenseRepository
import com.example.lifeos.domain.repository.FocusSessionRepository
import com.example.lifeos.domain.repository.GoalRepository
import com.example.lifeos.domain.repository.HabitRepository
import com.example.lifeos.domain.repository.JournalRepository
import com.example.lifeos.data.repository.DefaultNoteLinkRepository
import com.example.lifeos.domain.repository.NoteLinkRepository
import com.example.lifeos.domain.repository.NotebookRepository
import com.example.lifeos.domain.repository.JournalTemplateRepository
import com.example.lifeos.domain.repository.PersonalRoutineRepository
import com.example.lifeos.domain.repository.PersonRepository
import com.example.lifeos.domain.repository.PlaceRepository
import com.example.lifeos.domain.repository.ProjectRepository
import com.example.lifeos.domain.repository.SavedViewRepository
import com.example.lifeos.domain.repository.SharedListRepository
import com.example.lifeos.domain.repository.TaskRepository
import com.example.lifeos.domain.repository.TopicHistoryRepository
import com.example.lifeos.domain.repository.TaskTemplateRepository
import com.example.lifeos.domain.repository.UserPreferencesRepository
import com.example.lifeos.domain.repository.WeeklyDistributionRepository
import com.example.lifeos.data.sync.DefaultSyncSettingsGateway
import com.example.lifeos.data.sync.GatedSyncTransport
import com.example.lifeos.domain.sync.SyncCheckpointStore
import com.example.lifeos.domain.sync.SyncConnectionProbe
import com.example.lifeos.data.sync.DefaultSyncConnectionProbe
import com.example.lifeos.domain.sync.SyncSettingsGateway
import com.example.lifeos.domain.sync.SyncTransport
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    abstract fun bindPersonalRoutineRepository(impl: DefaultPersonalRoutineRepository): PersonalRoutineRepository


    @Binds
    @Singleton
    abstract fun bindFocusSessionRepository(impl: DefaultFocusSessionRepository): FocusSessionRepository

    @Binds
    abstract fun bindTodayFocusRepository(impl: DefaultTodayFocusRepository): TodayFocusRepository

    @Binds
    @Singleton
    abstract fun bindLifeReviewProgressRepository(
        impl: DefaultLifeReviewProgressRepository,
    ): LifeReviewProgressRepository

    @Binds
    @Singleton
    abstract fun bindEditorDraftRepository(
        impl: DefaultEditorDraftRepository,
    ): EditorDraftRepository

    @Binds
    @Singleton
    abstract fun bindTaskRepository(
        impl: DefaultTaskRepository,
    ): TaskRepository

    @Binds
    abstract fun bindTopicHistoryRepository(impl: DefaultTaskRepository): TopicHistoryRepository

    @Binds
    abstract fun bindWeeklyDistributionRepository(
        impl: RoomWeeklyDistributionRepository,
    ): WeeklyDistributionRepository

    @Binds
    @Singleton
    abstract fun bindCategoryRepository(
        impl: DefaultCategoryRepository
    ): CategoryRepository

    @Binds
    @Singleton
    abstract fun bindHabitRepository(
        impl: DefaultHabitRepository,
    ): HabitRepository

    @Binds
    @Singleton
    abstract fun bindPersonRepository(
        impl: DefaultPersonRepository,
    ): PersonRepository

    @Binds
    @Singleton
    abstract fun bindAssetRepository(
        impl: DefaultAssetRepository,
    ): AssetRepository

    @Binds
    @Singleton
    abstract fun bindSharedListRepository(
        impl: DefaultSharedListRepository,
    ): SharedListRepository

    @Binds
    @Singleton
    abstract fun bindProjectRepository(
        impl: DefaultProjectRepository,
    ): ProjectRepository

    @Binds
    @Singleton
    abstract fun bindPlaceRepository(
        impl: DefaultPlaceRepository,
    ): PlaceRepository

    @Binds
    @Singleton
    abstract fun bindGoalRepository(
        impl: DefaultGoalRepository,
    ): GoalRepository

    @Binds
    @Singleton
    abstract fun bindNotebookRepository(impl: DefaultNotebookRepository): NotebookRepository

    @Binds
    @Singleton
    abstract fun bindNoteLinkRepository(impl: DefaultNoteLinkRepository): NoteLinkRepository

    @Binds
    abstract fun bindMarkdownDocumentWriter(impl: SafMarkdownDocumentWriter): MarkdownDocumentWriter

    @Binds
    abstract fun bindSharedListPackageRepository(impl: SafSharedListPackageRepository): SharedListPackageRepository

    @Binds
    abstract fun bindFamilyCalendarRepository(impl: SafSharedListPackageRepository): FamilyCalendarRepository

    @Binds
    @Singleton
    abstract fun bindJournalRepository(
        impl: DefaultJournalRepository,
    ): JournalRepository

    @Binds
    abstract fun bindJournalTemplateRepository(
        impl: DefaultJournalTemplateRepository,
    ): JournalTemplateRepository

    @Binds
    @Singleton
    abstract fun bindAttachmentRepository(
        impl: DefaultAttachmentRepository,
    ): AttachmentRepository

    @Binds
    abstract fun bindDocumentTextStore(impl: RoomDocumentTextStore): DocumentTextStore

    @Binds
    abstract fun bindDocumentImageReader(impl: OnDeviceDocumentImageReader): DocumentImageReader

    @Binds
    @Singleton
    abstract fun bindExpenseRepository(
        impl: DefaultExpenseRepository,
    ): ExpenseRepository

    @Binds
    @Singleton
    abstract fun bindReceiptTextRecognizer(
        impl: MlKitReceiptTextRecognizer,
    ): ReceiptTextRecognizer

    @Binds
    @Singleton
    abstract fun bindContentAttachmentReader(
        impl: ContentResolverAttachmentReader,
    ): ContentAttachmentReader

    @Binds
    @Singleton
    abstract fun bindHealthConnectGateway(
        impl: HealthConnectClientGateway,
    ): HealthConnectGateway

    @Binds
    @Singleton
    abstract fun bindUserPreferencesRepository(
        impl: DefaultUserPreferencesRepository
    ): UserPreferencesRepository

    @Binds
    @Singleton
    abstract fun bindBackupRepository(
        impl: BackupManager
    ): BackupRepository

    @Binds
    @Singleton
    abstract fun bindBackupRecoveryRepository(
        impl: DefaultBackupRecoveryRepository
    ): BackupRecoveryRepository

    @Binds
    @Singleton
    abstract fun bindDeviceReadinessRepository(
        impl: DefaultDeviceReadinessRepository
    ): DeviceReadinessRepository

    @Binds
    @Singleton
    abstract fun bindTaskTemplateRepository(
        impl: DefaultTaskTemplateRepository
    ): TaskTemplateRepository

    @Binds
    @Singleton
    abstract fun bindSavedViewRepository(
        impl: DefaultSavedViewRepository,
    ): SavedViewRepository

    @Binds
    @Singleton
    abstract fun bindSyncCheckpointStore(
        impl: DefaultUserPreferencesRepository,
    ): SyncCheckpointStore

    @Binds
    @Singleton
    abstract fun bindSyncSettingsGateway(
        impl: DefaultSyncSettingsGateway,
    ): SyncSettingsGateway

    @Binds
    @Singleton
    abstract fun bindSyncConnectionProbe(
        impl: DefaultSyncConnectionProbe,
    ): SyncConnectionProbe

    @Binds
    @Singleton
    abstract fun bindSyncTransport(
        impl: GatedSyncTransport,
    ): SyncTransport

    @Binds
    @Singleton
    abstract fun bindDeviceCalendarGateway(
        impl: CalendarContractDeviceCalendarGateway,
    ): DeviceCalendarGateway

    @Binds
    @Singleton
    abstract fun bindContactsGateway(
        impl: ContactsContractGateway,
    ): ContactsGateway
}
