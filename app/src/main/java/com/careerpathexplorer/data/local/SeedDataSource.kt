package com.careerpathexplorer.data.local

import android.content.Context
import com.careerpathexplorer.di.IoDispatcher
import com.careerpathexplorer.domain.models.Career
import com.careerpathexplorer.domain.models.Question
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Reads the career and quiz data bundled in assets/seed. This is what makes
 * the quiz and scoring work offline, including on first launch.
 */
@Singleton
class SeedDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val io: CoroutineDispatcher,
) {
    private val mutex = Mutex()
    private var careers: List<Career>? = null
    private var questions: List<Question>? = null

    suspend fun careers(): List<Career> = mutex.withLock {
        careers ?: withContext(io) { SeedParser.parseCareers(readAsset(CAREERS_FILE)).careers }
            .also { careers = it }
    }

    suspend fun questions(): List<Question> = mutex.withLock {
        questions ?: withContext(io) { SeedParser.parseQuestions(readAsset(QUESTIONS_FILE)).questions }
            .also { questions = it }
    }

    private fun readAsset(path: String): String =
        context.assets.open(path).bufferedReader().use { it.readText() }

    private companion object {
        const val CAREERS_FILE = "seed/careers.json"
        const val QUESTIONS_FILE = "seed/questions.json"
    }
}
