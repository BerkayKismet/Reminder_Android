package com.example.lifeos.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.lifeos.domain.repository.LifeReviewProgressRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

private val Context.lifeReviewDataStore by preferencesDataStore(name = "life_review")
private val reviewedKeysPreference = stringSetPreferencesKey("reviewed_keys")

@Singleton
class DefaultLifeReviewProgressRepository internal constructor(
    private val store: DataStore<Preferences>,
) : LifeReviewProgressRepository {
    @Inject constructor(@ApplicationContext context: Context) : this(context.lifeReviewDataStore)

    override suspend fun reviewedKeys(): Set<String> =
        store.data.first()[reviewedKeysPreference].orEmpty()

    override suspend fun markReviewed(key: String) {
        store.edit { it[reviewedKeysPreference] = it[reviewedKeysPreference].orEmpty() + key }
    }

    override suspend fun clear() {
        store.edit { it.remove(reviewedKeysPreference) }
    }
}
