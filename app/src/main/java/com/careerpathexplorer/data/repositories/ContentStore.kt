package com.careerpathexplorer.data.repositories

import com.careerpathexplorer.data.local.SeedDataSource
import com.careerpathexplorer.data.remote.FirebaseStatus
import com.careerpathexplorer.data.remote.RemoteContentSource
import com.careerpathexplorer.domain.models.Career
import com.careerpathexplorer.domain.models.Question
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class ContentSource(val label: String) {
    FIRESTORE("Cloud Firestore"),
    BUNDLED("Bundled with the app (offline copy)"),
}

/**
 * Single source of careers and quiz questions for the whole app.
 *
 * Strategy: Firestore first, bundled seed as the fallback. If Firestore is not
 * configured, empty (not seeded yet), slow, or unreachable with nothing cached, the app
 * uses the copy shipped in assets/seed, so the quiz and scoring always work offline.
 * Loaded once per app session.
 */
@Singleton
class ContentStore @Inject constructor(
    private val seed: SeedDataSource,
    private val remote: RemoteContentSource,
    private val status: FirebaseStatus,
) {
    private val mutex = Mutex()
    private var careers: List<Career>? = null
    private var questions: List<Question>? = null

    var careersSource: ContentSource? = null
        private set
    var questionsSource: ContentSource? = null
        private set

    suspend fun careers(): List<Career> = mutex.withLock {
        careers ?: run {
            val remoteList = fetchOrNull { remote.fetchCareers() }
            val chosen = if (!remoteList.isNullOrEmpty()) remoteList else seed.careers()
            careersSource = if (!remoteList.isNullOrEmpty()) ContentSource.FIRESTORE else ContentSource.BUNDLED
            chosen.also { careers = it }
        }
    }

    suspend fun questions(): List<Question> = mutex.withLock {
        questions ?: run {
            val remoteList = fetchOrNull { remote.fetchQuestions() }
            val chosen = if (!remoteList.isNullOrEmpty()) remoteList else seed.questions()
            questionsSource = if (!remoteList.isNullOrEmpty()) ContentSource.FIRESTORE else ContentSource.BUNDLED
            chosen.also { questions = it }
        }
    }

    private suspend fun <T> fetchOrNull(block: suspend () -> T): T? =
        if (!status.isConfigured) null else runCatching { block() }.getOrNull()
}
