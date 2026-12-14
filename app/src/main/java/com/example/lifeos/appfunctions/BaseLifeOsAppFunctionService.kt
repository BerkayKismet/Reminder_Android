package com.example.lifeos.appfunctions

import android.app.PendingIntent
import android.content.Intent
import androidx.appfunctions.AppFunctionDeclaration
import androidx.appfunctions.AppFunctionElementNotFoundException
import androidx.appfunctions.AppFunctionInvalidArgumentException
import androidx.appfunctions.AppFunctionService
import androidx.appfunctions.AppFunctionServiceEntryPoint
import com.example.lifeos.AppShortcutIntents
import com.example.lifeos.MainActivity
import com.example.lifeos.domain.QuickAddTaskCalculator
import com.example.lifeos.domain.repository.CategoryRepository
import com.example.lifeos.domain.repository.PersonRepository
import com.example.lifeos.domain.repository.PlaceRepository
import com.example.lifeos.domain.repository.UserPreferencesRepository
import com.example.lifeos.domain.usecase.AddTaskUseCase
import com.example.lifeos.domain.usecase.EnsureLifeAreasUseCase
import com.example.lifeos.domain.usecase.GetTodayHubUseCase
import com.example.lifeos.notification.TaskNotificationCoordinator
import com.example.lifeos.widget.WidgetRefresher
import dagger.hilt.android.AndroidEntryPoint
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * LifeOS AppFunctions giriş noktası. KSP somut [LifeOsAppFunctionService] üretir.
 */
@AndroidEntryPoint
@AppFunctionServiceEntryPoint(
    serviceName = "LifeOsAppFunctionService",
    appFunctionXmlFileName = "lifeos_app_function_service",
)
abstract class BaseLifeOsAppFunctionService : AppFunctionService() {

    @Inject internal lateinit var addTaskUseCase: AddTaskUseCase
    @Inject internal lateinit var ensureLifeAreasUseCase: EnsureLifeAreasUseCase
    @Inject internal lateinit var getTodayHubUseCase: GetTodayHubUseCase
    @Inject internal lateinit var categoryRepository: CategoryRepository
    @Inject internal lateinit var userPreferencesRepository: UserPreferencesRepository
    @Inject internal lateinit var personRepository: PersonRepository
    @Inject internal lateinit var placeRepository: PlaceRepository
    @Inject internal lateinit var notifications: TaskNotificationCoordinator
    @Inject internal lateinit var widgetRefresher: WidgetRefresher

    /**
     * Hızlı görev ekler (QuickAdd ile aynı kurallar: tarih/saat metinden çıkarılabilir).
     *
     * @param title Görev başlığı; boş olamaz. İsteğe bağlı doğal dil ipuçları
     *   (ör. "yarın 15:00 doktor") içerebilir.
     * @return Oluşturulan görevin kimliği, başlığı ve tarihi.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun createQuickTask(title: String): CreateTaskResult = withContext(Dispatchers.IO) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) {
            throw AppFunctionInvalidArgumentException(
                "Görev başlığı boş olamaz. Kullanıcıdan bir başlık isteyin.",
            )
        }
        ensureLifeAreasUseCase()
        val preferences = userPreferencesRepository.preferencesFlow.first()
        val categories = categoryRepository.getAllCategoriesSync()
        val params = QuickAddTaskCalculator.plan(
            rawTitle = trimmed,
            selectedDate = LocalDate.now(),
            explicitNotificationTime = null,
            preferences = preferences,
            categories = categories,
            people = personRepository.getAllPeople().filterNot { it.isArchived },
            places = placeRepository.getAllPlaces().filterNot { it.isArchived },
            now = LocalDateTime.now(),
        ) ?: throw AppFunctionElementNotFoundException(
            "Görev eklemek için kategori bulunamadı.",
        )
        val result = addTaskUseCase(params)
        notifications.scheduleAll(result.tasksToSchedule)
        widgetRefresher.refreshTodayTasks()
        CreateTaskResult(
            taskId = result.primary.id,
            title = result.primary.title,
            date = result.primary.date?.toString().orEmpty(),
        )
    }

    /**
     * Bugünün özetini döner: açık görev, alışkanlık ve geciken sayıları.
     *
     * @return Bugünkü sayısal özet.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun summarizeToday(): TodaySummaryResult = withContext(Dispatchers.IO) {
        val hub = getTodayHubUseCase.observe().first()
        TodaySummaryResult(
            openTaskCount = hub.todayTasks.count { !it.isCompleted },
            habitCount = hub.habits.size,
            overdueTaskCount = hub.overdueTasks.size,
        )
    }

    /**
     * Odak ekranını açmak için PendingIntent döner.
     *
     * @return MainActivity odak ekranı intent'i.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun openFocusScreen(): PendingIntent = withContext(Dispatchers.IO) {
        activityPendingIntent(
            requestCode = REQUEST_OPEN_FOCUS,
            action = AppShortcutIntents.ACTION_OPEN_FOCUS,
        )
    }

    /**
     * Günlük editörünü açmak için PendingIntent döner.
     *
     * @return MainActivity günlük editörü intent'i.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun openJournalEditor(): PendingIntent = withContext(Dispatchers.IO) {
        activityPendingIntent(
            requestCode = REQUEST_OPEN_JOURNAL,
            action = AppShortcutIntents.ACTION_OPEN_JOURNAL,
        )
    }

    /**
     * Hızlı ekleme çubuğunu açmak için PendingIntent döner.
     *
     * @return MainActivity hızlı ekleme intent'i.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun openQuickAdd(): PendingIntent = withContext(Dispatchers.IO) {
        activityPendingIntent(
            requestCode = REQUEST_QUICK_ADD,
            action = AppShortcutIntents.ACTION_QUICK_ADD,
        )
    }

    private fun activityPendingIntent(requestCode: Int, action: String): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            this.action = action
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private companion object {
        const val REQUEST_OPEN_FOCUS = 4101
        const val REQUEST_OPEN_JOURNAL = 4102
        const val REQUEST_QUICK_ADD = 4103
    }
}
