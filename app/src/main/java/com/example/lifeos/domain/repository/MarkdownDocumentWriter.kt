package com.example.lifeos.domain.repository

interface MarkdownDocumentWriter {
    suspend fun write(uri: String, markdown: String)
}
