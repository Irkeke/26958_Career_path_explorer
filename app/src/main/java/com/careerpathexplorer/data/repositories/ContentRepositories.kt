package com.careerpathexplorer.data.repositories

import com.careerpathexplorer.data.local.SeedDataSource
import com.careerpathexplorer.domain.models.Career
import com.careerpathexplorer.domain.models.Question
import com.careerpathexplorer.domain.models.QuizResult
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface CareerRepository {
    suspend fun getCareers(): Result<List<Career>>
    suspend fun getCareer(id: String): Result<Career?>
}

interface QuizRepository {
    suspend fun getQuestions(): Result<List<Question>>
}

/**
 * Latest quiz result for the current session.
 * Phase 4 adds Firestore persistence so results survive restarts and new devices.
 */
interface ResultsRepository {
    val latestResult: StateFlow<QuizResult?>
    fun save(result: QuizResult)
    fun clear()
}

class LocalCareerRepository @Inject constructor(
    private val seed: SeedDataSource,
) : CareerRepository {
    override suspend fun getCareers(): Result<List<Career>> = runCatching { seed.careers() }
    override suspend fun getCareer(id: String): Result<Career?> =
        runCatching { seed.careers().firstOrNull { it.id == id } }
}

class LocalQuizRepository @Inject constructor(
    private val seed: SeedDataSource,
) : QuizRepository {
    override suspend fun getQuestions(): Result<List<Question>> = runCatching { seed.questions() }
}

@Singleton
class InMemoryResultsRepository @Inject constructor() : ResultsRepository {
    private val _latest = MutableStateFlow<QuizResult?>(null)
    override val latestResult: StateFlow<QuizResult?> = _latest.asStateFlow()
    override fun save(result: QuizResult) { _latest.value = result }
    override fun clear() { _latest.value = null }
}
