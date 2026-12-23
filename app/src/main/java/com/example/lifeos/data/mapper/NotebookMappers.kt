package com.example.lifeos.data.mapper

import com.example.lifeos.data.local.entity.NotebookEntity
import com.example.lifeos.domain.model.Notebook

internal fun NotebookEntity.toDomain() = Notebook(id, title)

internal fun Notebook.toEntity() = NotebookEntity(id, title)
