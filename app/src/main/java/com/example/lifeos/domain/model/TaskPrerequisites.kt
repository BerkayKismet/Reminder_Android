package com.example.lifeos.domain.model

val Task.prerequisiteIds: List<Long>
    get() = (listOfNotNull(blockedByTaskId) + additionalPrerequisiteIds).distinct()

val Task.isOpenPrerequisite: Boolean
    get() = !isCompleted && !isArchived && !isInTrash && !isSkipped
