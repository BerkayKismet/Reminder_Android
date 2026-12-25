package com.example.lifeos.domain.model

val Task.isOpenWork: Boolean
    get() = !isCompleted && !isArchived && !isInTrash && !isSkipped
