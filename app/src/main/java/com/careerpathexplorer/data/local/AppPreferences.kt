package com.careerpathexplorer.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "app_preferences")

/** The student's choice about sharing quiz results with the AI assistant. */
interface AssistantSettings {
    val shareResultsWithAssistant: Flow<Boolean>
    suspend fun setShareResultsWithAssistant(allowed: Boolean)
}

/** Small device-local settings that survive app restarts. */
@Singleton
class AppPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) : AssistantSettings {
    private val onboardingDoneKey = booleanPreferencesKey("onboarding_done")
    private val shareResultsWithAssistantKey = booleanPreferencesKey("share_results_with_assistant")

    val onboardingDone: Flow<Boolean> = context.dataStore.data.map { it[onboardingDoneKey] ?: false }

    suspend fun setOnboardingDone() {
        context.dataStore.edit { it[onboardingDoneKey] = true }
    }

    /** Whether the student allowed the AI assistant to see their quiz results. Off until they opt in. */
    override val shareResultsWithAssistant: Flow<Boolean> =
        context.dataStore.data.map { it[shareResultsWithAssistantKey] ?: false }

    override suspend fun setShareResultsWithAssistant(allowed: Boolean) {
        context.dataStore.edit { it[shareResultsWithAssistantKey] = allowed }
    }
}
