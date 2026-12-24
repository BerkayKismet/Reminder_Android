package com.example.lifeos.data.mapper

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
import com.example.lifeos.domain.ReminderOffsets
import com.example.lifeos.domain.TaskTagRules
import com.example.lifeos.domain.model.Asset
import com.example.lifeos.domain.model.HabitUnit
import com.example.lifeos.domain.model.Attachment
import com.example.lifeos.domain.model.Category
import com.example.lifeos.domain.model.ExpenseLog
import com.example.lifeos.domain.model.Goal
import com.example.lifeos.domain.model.HabitCompletion
import com.example.lifeos.domain.model.AssetDateKind
import com.example.lifeos.domain.model.JournalEntry
import com.example.lifeos.domain.model.Person
import com.example.lifeos.domain.model.PersonCommitmentKind
import com.example.lifeos.domain.model.Place
import com.example.lifeos.domain.model.Project
import com.example.lifeos.domain.model.SharedList
import com.example.lifeos.domain.model.Task

fun TaskEntity.toDomain(): Task {
    val storedRepeatOptions = RepeatOptionsStorage.decode(repeatOptions)
    val offsets = ReminderOffsets.normalize(remindBeforeOffsets)
    return Task(
        textRevisions = TextRevisionJson.decode(textRevisionsJson),
        decisionNote = DecisionNoteJson.decode(decisionNoteJson),
        personCommitment = PersonCommitmentKind.fromStorage(personCommitment),
        assetDateKind = AssetDateKind.fromStorage(assetDateKind),
        shoppingItem = shoppingItemJson?.let(ShoppingItemJson::decode),
        sharedAssignment = sharedAssignmentJson?.let(SharedTaskAssignmentJson::decode),
        sharedRowReceivedAt = sharedRowReceivedAt,
        sharedCompletion = sharedCompletionJson?.let(SharedCompletionJson::decode),
        decisionSourceId = decisionSourceId,
        workPartSourceId = workPartSourceId,
        mutedPlanningSuggestion = mutedPlanningSuggestion,
        notebookId = notebookId,
        isNotePinned = isNotePinned,
        id = id,
        title = title,
        description = description,
        date = date,
        isCompleted = isCompleted,
        isRepeating = isRepeating,
        repeatInterval = repeatInterval,
        repeatOptions = storedRepeatOptions,
        repeatType = repeatType,
        createdAt = createdAt,
        notificationTime = notificationTime,
        planTime = planTime,
        deadlineDate = deadlineDate,
        allDayEventDays = allDayEventDays,
        scheduleZoneId = scheduleZoneId,
        icsEventKey = icsEventKey,
        hasNotification = hasNotification,
        remindBeforeOffsets = offsets,
        categoryId = categoryId,
        isStarred = isStarred,
        isPrivate = isPrivate,
        isArchived = isArchived,
        manualOrder = manualOrder,
        seriesId = seriesId,
        kind = kind,
        estimatedMinutes = estimatedMinutes,
        loggedMinutes = loggedMinutes.coerceAtLeast(0),
        rescheduleCount = rescheduleCount.coerceAtLeast(0),
        habitTargetPerDay = habitTargetPerDay.coerceAtLeast(1),
        habitPauses = HabitPauseEncoding.decode(habitPauses),
        habitUnit = HabitUnit.from(habitUnit).name,
        habitTargetPerWeek = habitTargetPerWeek.coerceIn(0, 7),
        isSkipped = isSkipped,
        isMedication = isMedication,
        doseLabel = doseLabel?.trim()?.takeIf { it.isNotEmpty() },
        doseWindowMinutes = doseWindowMinutes?.coerceIn(5, 24 * 60),
        contextTrigger = contextTrigger,
        contextTag = contextTag,
        tags = TaskTagRules.normalizeList(tags),
        placeKey = placeKey,
        placeLabel = placeLabel,
        latitude = latitude,
        longitude = longitude,
        geofenceRadiusMeters = geofenceRadiusMeters.coerceIn(50, 2000),
        wifiSsid = wifiSsid?.trim()?.trim('"')?.takeIf { it.isNotEmpty() },
        bluetoothName = bluetoothName?.trim()?.takeIf { it.isNotEmpty() },
        contextReminderPolicy = ContextReminderPolicyEncoding.decode(contextReminderPolicy),
        personId = personId,
        assetId = assetId,
        sharedListId = sharedListId,
        projectId = projectId,
        gtdStatus = gtdStatus,
        blockedByTaskId = blockedByTaskId,
        additionalPrerequisiteIds = additionalPrerequisiteIds?.split(',').orEmpty().mapNotNull(String::toLongOrNull),
        subtasks = subtasks,
        deletedAt = deletedAt,
    )
}

fun Task.toEntity(): TaskEntity {
    val storedRepeatOptions = RepeatOptionsStorage.encode(repeatOptions)
    val offsets = ReminderOffsets.normalize(remindBeforeOffsets)
    return TaskEntity(
        textRevisionsJson = TextRevisionJson.encode(textRevisions).toString(),
        decisionNoteJson = DecisionNoteJson.encode(decisionNote),
        personCommitment = personCommitment?.name,
        assetDateKind = assetDateKind?.name,
        shoppingItemJson = shoppingItem?.let { ShoppingItemJson.encode(it).toString() },
        sharedAssignmentJson = sharedAssignment?.let { SharedTaskAssignmentJson.encode(it).toString() },
        sharedRowReceivedAt = sharedRowReceivedAt,
        sharedCompletionJson = sharedCompletion?.let { SharedCompletionJson.encode(it).toString() },
        decisionSourceId = decisionSourceId,
        workPartSourceId = workPartSourceId,
        mutedPlanningSuggestion = mutedPlanningSuggestion,
        notebookId = notebookId,
        isNotePinned = isNotePinned,
        id = id,
        title = title,
        description = description,
        date = date,
        isCompleted = isCompleted,
        isRepeating = isRepeating,
        repeatInterval = repeatInterval,
        repeatOptions = storedRepeatOptions,
        repeatType = repeatType,
        createdAt = createdAt,
        notificationTime = notificationTime,
        planTime = planTime,
        deadlineDate = deadlineDate,
        allDayEventDays = allDayEventDays,
        scheduleZoneId = scheduleZoneId,
        icsEventKey = icsEventKey,
        hasNotification = hasNotification,
        remindBeforeOffsets = offsets,
        categoryId = categoryId,
        isStarred = isStarred,
        isPrivate = isPrivate,
        isArchived = isArchived,
        manualOrder = manualOrder,
        seriesId = seriesId,
        kind = kind,
        estimatedMinutes = estimatedMinutes,
        loggedMinutes = loggedMinutes.coerceAtLeast(0),
        rescheduleCount = rescheduleCount.coerceAtLeast(0),
        habitTargetPerDay = habitTargetPerDay.coerceAtLeast(1),
        habitPauses = HabitPauseEncoding.encode(habitPauses),
        habitUnit = HabitUnit.from(habitUnit).name,
        habitTargetPerWeek = habitTargetPerWeek.coerceIn(0, 7),
        isSkipped = isSkipped,
        isMedication = isMedication,
        doseLabel = doseLabel?.trim()?.takeIf { it.isNotEmpty() },
        doseWindowMinutes = doseWindowMinutes?.coerceIn(5, 24 * 60),
        contextTrigger = contextTrigger,
        contextTag = contextTag,
        tags = TaskTagRules.normalizeList(tags),
        placeKey = placeKey,
        placeLabel = placeLabel,
        latitude = latitude,
        longitude = longitude,
        geofenceRadiusMeters = geofenceRadiusMeters.coerceIn(50, 2000),
        wifiSsid = wifiSsid?.trim()?.trim('"')?.takeIf { it.isNotEmpty() },
        bluetoothName = bluetoothName?.trim()?.takeIf { it.isNotEmpty() },
        contextReminderPolicy = ContextReminderPolicyEncoding.encode(contextReminderPolicy),
        personId = personId,
        assetId = assetId,
        sharedListId = sharedListId,
        projectId = projectId,
        gtdStatus = gtdStatus,
        blockedByTaskId = blockedByTaskId,
        additionalPrerequisiteIds = additionalPrerequisiteIds.takeIf { it.isNotEmpty() }?.joinToString(","),
        subtasks = subtasks,
        deletedAt = deletedAt,
    )
}

fun CategoryEntity.toDomain(): Category = Category(
    id = id,
    name = name,
    color = color,
    icon = icon,
)

fun Category.toEntity(): CategoryEntity = CategoryEntity(
    id = id,
    name = name,
    color = color,
    icon = icon,
)

fun HabitCompletionEntity.toDomain(): HabitCompletion = HabitCompletion(
    id = id,
    habitId = habitId,
    date = date,
    completedAt = completedAt,
    count = count,
    amounts = amounts.split(',').mapNotNull(String::toIntOrNull),
    quickAmount = quickAmount,
)

fun HabitCompletion.toEntity(): HabitCompletionEntity = HabitCompletionEntity(
    id = id,
    habitId = habitId,
    date = date,
    completedAt = completedAt,
    count = count.coerceAtLeast(1),
    amounts = amounts.joinToString(","),
    quickAmount = quickAmount,
)

fun PersonEntity.toDomain(): Person = Person(
    id = id,
    displayName = displayName,
    relationLabel = relationLabel?.trim()?.takeIf { it.isNotEmpty() },
    birthday = birthday,
    notes = notes?.trim()?.takeIf { it.isNotEmpty() },
    lastContactAt = lastContactAt,
    preferredContactEveryDays = preferredContactEveryDays?.takeIf { it > 0 },
    contactsLookupKey = contactsLookupKey?.trim()?.takeIf { it.isNotEmpty() },
    importBatchId = importBatchId?.trim()?.takeIf { it.isNotEmpty() },
    createdAt = createdAt,
    isArchived = isArchived,
    specialDays = PersonDetailsJson.decodeDays(specialDaysJson?.let { org.json.JSONArray(it) }),
    contactHistory = PersonContactJson.decode(contactHistoryJson?.let { org.json.JSONArray(it) }),
    privateGiftIdeas = PersonDetailsJson.decodeGifts(privateGiftIdeasJson?.let { org.json.JSONArray(it) }),
)

fun Person.toEntity(): PersonEntity = PersonEntity(
    id = id,
    displayName = displayName.trim(),
    relationLabel = relationLabel?.trim()?.takeIf { it.isNotEmpty() },
    birthday = birthday,
    notes = notes?.trim()?.takeIf { it.isNotEmpty() },
    lastContactAt = lastContactAt,
    preferredContactEveryDays = preferredContactEveryDays?.takeIf { it > 0 },
    contactsLookupKey = contactsLookupKey?.trim()?.takeIf { it.isNotEmpty() },
    importBatchId = importBatchId?.trim()?.takeIf { it.isNotEmpty() },
    createdAt = createdAt,
    isArchived = isArchived,
    specialDaysJson = specialDays.takeIf { it.isNotEmpty() }?.let {
        PersonDetailsJson.encodeDays(it).toString()
    },
    contactHistoryJson = contactHistory.takeIf { it.isNotEmpty() }?.let {
        PersonContactJson.encode(it).toString()
    },
    privateGiftIdeasJson = privateGiftIdeas.takeIf { it.isNotEmpty() }?.let {
        PersonDetailsJson.encodeGifts(it).toString()
    },
)

fun AssetEntity.toDomain(): Asset = Asset(
    id = id,
    displayName = displayName,
    assetType = assetType,
    notes = notes?.trim()?.takeIf { it.isNotEmpty() },
    nextMaintenanceAt = nextMaintenanceAt,
    maintenanceEveryDays = maintenanceEveryDays?.takeIf { it > 0 },
    maintenance = AssetMaintenanceJson.decode(maintenanceJson?.let { org.json.JSONObject(it) }),
    categoryId = categoryId,
    createdAt = createdAt,
    isArchived = isArchived,
    roomName = roomName,
    boxName = boxName,
    serialNumber = serialNumber,
    boxLabelId = boxLabelId,
    purchaseDate = purchaseDate,
)

fun Asset.toEntity(): AssetEntity = AssetEntity(
    id = id,
    displayName = displayName.trim(),
    assetType = assetType,
    notes = notes?.trim()?.takeIf { it.isNotEmpty() },
    nextMaintenanceAt = nextMaintenanceAt,
    maintenanceEveryDays = maintenanceEveryDays?.takeIf { it > 0 },
    maintenanceJson = AssetMaintenanceJson.encode(maintenance)?.toString(),
    categoryId = categoryId,
    createdAt = createdAt,
    isArchived = isArchived,
    roomName = roomName,
    boxName = boxName,
    serialNumber = serialNumber,
    boxLabelId = boxLabelId,
    purchaseDate = purchaseDate,
)

fun SharedListEntity.toDomain(): SharedList = SharedList(
    id = id,
    displayName = displayName,
    inviteCode = inviteCode,
    membership = membership,
    inviteExpiresAtEpochMs = inviteExpiresAtEpochMs,
    createdAt = createdAt,
    isArchived = isArchived,
    sourcePackageId = sourcePackageId,
    sharingId = sharingId,
    trackedRows = SharedListRevisionJson.decodeTracked(trackedRowsJson?.let { org.json.JSONArray(it) }),
    sharingPaused = sharingPaused,
    revokedPackageIds = SharedListAccessJson.decode(revokedPackageIdsJson?.let { org.json.JSONArray(it) }),
)

fun SharedList.toEntity(): SharedListEntity = SharedListEntity(
    id = id,
    displayName = displayName.trim(),
    inviteCode = inviteCode.trim().uppercase(),
    membership = membership,
    inviteExpiresAtEpochMs = inviteExpiresAtEpochMs,
    createdAt = createdAt,
    isArchived = isArchived,
    sourcePackageId = sourcePackageId,
    sharingId = sharingId,
    trackedRowsJson = sharingId?.let { SharedListRevisionJson.encodeTracked(trackedRows).toString() },
    sharingPaused = sharingPaused,
    revokedPackageIdsJson = revokedPackageIds.takeIf { it.isNotEmpty() }?.let { org.json.JSONArray(it).toString() },
)

fun ProjectEntity.toDomain(): Project = Project(
    id = id,
    title = title,
    categoryId = categoryId,
    status = status,
    targetDate = targetDate,
    notes = notes?.trim()?.takeIf { it.isNotEmpty() },
    createdAt = createdAt,
    isArchived = isArchived,
    milestones = milestones.orEmpty(),
)

fun Project.toEntity(): ProjectEntity = ProjectEntity(
    id = id,
    title = title.trim(),
    categoryId = categoryId,
    status = status,
    targetDate = targetDate,
    notes = notes?.trim()?.takeIf { it.isNotEmpty() },
    createdAt = createdAt,
    isArchived = isArchived,
    milestones = milestones,
)

fun PlaceEntity.toDomain(): Place = Place(
    id = id,
    key = key,
    label = label,
    kind = kind,
    latitude = latitude,
    longitude = longitude,
    radiusMeters = radiusMeters.coerceIn(50, 2000),
    createdAt = createdAt,
    isArchived = isArchived,
)

fun Place.toEntity(): PlaceEntity = PlaceEntity(
    id = id,
    key = key.trim(),
    label = label.trim(),
    kind = kind,
    latitude = latitude,
    longitude = longitude,
    radiusMeters = radiusMeters.coerceIn(50, 2000),
    createdAt = createdAt,
    isArchived = isArchived,
)

fun GoalEntity.toDomain(): Goal = Goal(
    id = id,
    title = title,
    categoryId = categoryId,
    projectId = projectId,
    linkedHabitId = linkedHabitId,
    metricTarget = metricTarget.coerceAtLeast(0),
    metricUnit = metricUnit?.trim()?.takeIf { it.isNotEmpty() },
    currentValue = currentValue.coerceAtLeast(0),
    period = period,
    startDate = startDate,
    endDate = endDate,
    status = status,
    notes = notes?.trim()?.takeIf { it.isNotEmpty() },
    createdAt = createdAt,
    isArchived = isArchived,
    progressHistory = GoalProgressJson.decode(progressHistory?.let { org.json.JSONArray(it) }),
)

fun Goal.toEntity(): GoalEntity = GoalEntity(
    id = id,
    title = title.trim(),
    categoryId = categoryId,
    projectId = projectId,
    linkedHabitId = linkedHabitId,
    metricTarget = metricTarget.coerceAtLeast(0),
    metricUnit = metricUnit?.trim()?.takeIf { it.isNotEmpty() },
    currentValue = currentValue.coerceAtLeast(0),
    period = period,
    startDate = startDate,
    endDate = endDate,
    status = status,
    notes = notes?.trim()?.takeIf { it.isNotEmpty() },
    createdAt = createdAt,
    isArchived = isArchived,
    progressHistory = progressHistory.takeIf { it.isNotEmpty() }
        ?.let { GoalProgressJson.encode(it).toString() },
)

fun JournalEntryEntity.toDomain(): JournalEntry = JournalEntry(
    id = id,
    entryDate = entryDate,
    body = body,
    createdAt = createdAt,
    updatedAt = updatedAt,
    textRevisions = TextRevisionJson.decode(textRevisionsJson),
)

fun JournalEntry.toEntity(): JournalEntryEntity = JournalEntryEntity(
    id = id,
    entryDate = entryDate,
    body = body.trim(),
    createdAt = createdAt,
    updatedAt = updatedAt,
    textRevisionsJson = TextRevisionJson.encode(textRevisions).toString(),
)

fun AttachmentEntity.toDomain(): Attachment = Attachment(
    id = id,
    displayName = displayName,
    relativePath = relativePath,
    mimeType = mimeType,
    sizeBytes = sizeBytes.coerceAtLeast(0),
    taskId = taskId,
    personId = personId,
    assetId = assetId,
    projectId = projectId,
    createdAt = createdAt,
    pageTexts = DocumentPageTextJson.decodeStored(pageTextsJson),
)

fun Attachment.toEntity(): AttachmentEntity = AttachmentEntity(
    id = id,
    displayName = displayName.trim(),
    relativePath = relativePath.trim(),
    mimeType = mimeType.trim().ifEmpty { "application/octet-stream" },
    sizeBytes = sizeBytes.coerceAtLeast(0),
    taskId = taskId,
    personId = personId,
    assetId = assetId,
    projectId = projectId,
    createdAt = createdAt,
    pageTextsJson = DocumentPageTextJson.encodeStored(pageTexts),
)

fun ExpenseLogEntity.toDomain(): ExpenseLog = ExpenseLog(
    id = id,
    amountMinor = amountMinor.coerceAtLeast(0),
    currencyCode = currencyCode.trim().uppercase().ifBlank { "TRY" },
    note = note?.trim()?.takeIf { it.isNotEmpty() },
    merchant = merchant?.trim()?.takeIf { it.isNotEmpty() },
    loggedAt = loggedAt,
    categoryId = categoryId,
    linkedTaskId = linkedTaskId,
    createdAt = createdAt,
)

fun ExpenseLog.toEntity(): ExpenseLogEntity = ExpenseLogEntity(
    id = id,
    amountMinor = amountMinor.coerceAtLeast(0),
    currencyCode = currencyCode.trim().uppercase().ifBlank { "TRY" },
    note = note?.trim()?.takeIf { it.isNotEmpty() },
    merchant = merchant?.trim()?.takeIf { it.isNotEmpty() },
    loggedAt = loggedAt,
    categoryId = categoryId,
    linkedTaskId = linkedTaskId,
    createdAt = createdAt,
)
