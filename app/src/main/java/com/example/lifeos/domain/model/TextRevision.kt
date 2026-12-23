package com.example.lifeos.domain.model

data class RecordText(val body: String, val title: String? = null)

data class TextRevision(val text: RecordText, val replacedAt: Long)

/** Newest first. Restoring a version is a normal text change and keeps the displaced text. */
fun List<TextRevision>.recordTextChange(
    previous: RecordText,
    next: RecordText,
    replacedAt: Long,
): List<TextRevision> =
    if (previous == next) this else listOf(TextRevision(previous, replacedAt)) + this
