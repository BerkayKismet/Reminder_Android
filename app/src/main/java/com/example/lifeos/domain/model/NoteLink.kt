package com.example.lifeos.domain.model

enum class NoteLinkKind { PERSON, TASK, PROJECT, ASSET, NOTE }

data class NoteLink(
    val noteId: Long,
    val kind: NoteLinkKind,
    val targetId: Long,
    val subtaskId: String = "",
) {
    companion object {
        fun between(noteId: Long, kind: NoteLinkKind, targetId: Long): NoteLink =
            if (kind == NoteLinkKind.NOTE && targetId < noteId) {
                NoteLink(targetId, kind, noteId)
            } else {
                NoteLink(noteId, kind, targetId)
            }
    }
}
