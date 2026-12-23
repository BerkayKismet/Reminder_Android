package com.example.lifeos.data.mapper

import com.example.lifeos.data.local.entity.NoteLinkEntity
import com.example.lifeos.domain.model.NoteLink
import com.example.lifeos.domain.model.NoteLinkKind

fun NoteLinkEntity.toDomain() = NoteLink(noteId, NoteLinkKind.valueOf(kind), targetId, subtaskId)

fun NoteLink.toEntity() = NoteLinkEntity(noteId, kind.name, targetId, subtaskId)
