package com.example.lifeos.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.lifeos.domain.repository.JournalTemplateRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.first

class DefaultJournalTemplateRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) : JournalTemplateRepository {
    private val questionsKey = stringPreferencesKey("journal_template_questions")

    override suspend fun getQuestions(): String =
        context.dataStore.data.first()[questionsKey].orEmpty()

    override suspend fun saveQuestions(questions: String) {
        context.dataStore.edit { preferences ->
            if (questions.isBlank()) preferences.remove(questionsKey)
            else preferences[questionsKey] = questions
        }
    }
}
