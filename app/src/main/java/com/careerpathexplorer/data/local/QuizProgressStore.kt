package com.careerpathexplorer.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** An unfinished quiz: chosen option per question id, and the question on screen. */
@Serializable
data class QuizProgress(
    val answers: Map<String, String> = emptyMap(),
    val index: Int = 0,
)

/** Progress is stored per account, so two students sharing a phone never see each other's answers. */
fun quizProgressKey(uid: String?): String = uid ?: "guest"

interface QuizProgressStore {
    fun observe(userKey: String): Flow<QuizProgress?>
    suspend fun load(userKey: String): QuizProgress?
    suspend fun save(userKey: String, progress: QuizProgress)
    suspend fun clear(userKey: String)
}

private val Context.quizProgressDataStore by preferencesDataStore(name = "quiz_progress")

/** Saves unfinished quizzes on the device so closing the app doesn't lose answers. */
@Singleton
class DataStoreQuizProgressStore @Inject constructor(
    @ApplicationContext private val context: Context,
) : QuizProgressStore {

    private val json = Json { ignoreUnknownKeys = true }
    private fun key(userKey: String) = stringPreferencesKey("progress_$userKey")

    override fun observe(userKey: String): Flow<QuizProgress?> =
        context.quizProgressDataStore.data.map { prefs -> prefs[key(userKey)]?.let(::decode) }

    override suspend fun load(userKey: String): QuizProgress? = observe(userKey).first()

    override suspend fun save(userKey: String, progress: QuizProgress) {
        context.quizProgressDataStore.edit {
            it[key(userKey)] = json.encodeToString(QuizProgress.serializer(), progress)
        }
    }

    override suspend fun clear(userKey: String) {
        context.quizProgressDataStore.edit { it.remove(key(userKey)) }
    }

    // A corrupt entry is treated as "no progress" rather than crashing the quiz.
    private fun decode(text: String): QuizProgress? =
        runCatching { json.decodeFromString(QuizProgress.serializer(), text) }.getOrNull()
            ?.takeIf { it.answers.isNotEmpty() }
}
