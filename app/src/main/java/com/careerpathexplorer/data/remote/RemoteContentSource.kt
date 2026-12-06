package com.careerpathexplorer.data.remote

import com.careerpathexplorer.data.local.SeedParser
import com.careerpathexplorer.domain.models.Career
import com.careerpathexplorer.domain.models.Question
import com.google.firebase.firestore.FirebaseFirestore
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

/**
 * Reads the shared `careers` and `quizQuestions` collections.
 * Documents that fail to parse are skipped, so one bad record cannot break the app.
 * Firestore's own offline cache answers when the device is offline.
 */
@Singleton
class RemoteContentSource @Inject constructor(
    private val firestoreProvider: Provider<FirebaseFirestore>,
) {
    suspend fun fetchCareers(): List<Career> = withTimeout(TIMEOUT_MS) {
        firestoreProvider.get().collection(CAREERS).get().await().documents.mapNotNull { doc ->
            val data = doc.data ?: return@mapNotNull null
            runCatching { SeedParser.careerFrom(FirestoreJson.document(doc.id, data)) }.getOrNull()
        }
    }

    suspend fun fetchQuestions(): List<Question> = withTimeout(TIMEOUT_MS) {
        firestoreProvider.get().collection(QUESTIONS).orderBy("order").get().await().documents.mapNotNull { doc ->
            val data = doc.data ?: return@mapNotNull null
            runCatching { SeedParser.questionFrom(FirestoreJson.document(doc.id, data)) }.getOrNull()
        }
    }

    companion object {
        const val CAREERS = "careers"
        const val QUESTIONS = "quizQuestions"
        private const val TIMEOUT_MS = 6_000L
    }
}
