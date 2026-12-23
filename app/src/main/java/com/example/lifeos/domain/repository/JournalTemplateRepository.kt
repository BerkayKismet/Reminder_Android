package com.example.lifeos.domain.repository

interface JournalTemplateRepository {
    suspend fun getQuestions(): String
    suspend fun saveQuestions(questions: String)
}
