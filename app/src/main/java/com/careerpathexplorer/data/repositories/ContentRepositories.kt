package com.careerpathexplorer.data.repositories

import com.careerpathexplorer.domain.models.Career
import com.careerpathexplorer.domain.models.Question
import com.careerpathexplorer.domain.models.QuizResult
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow

interface CareerRepository {
    suspend fun getCareers(): Result<List<Career>>
    suspend fun getCareer(id: String): Result<Career?>
}

interface QuizRepository {
    suspend fun getQuestions(): Result<List<Question>>
}

/** The signed-in student's latest quiz result. */
interface ResultsRepository {
    val latestResult: StateFlow<QuizResult?>

    /** Set when a result could not be saved to the account; shown once, then cleared. */
    val syncError: StateFlow<String?>

    /** Shows the result immediately and saves it to the account in the background. */
    fun save(result: QuizResult)
    fun clearSyncError()

    /** Forgets the in-memory result (used on sign-out). Stored results are kept. */
    fun clear()
}

class StoreCareerRepository @Inject constructor(
    private val content: ContentStore,
) : CareerRepository {
    override suspend fun getCareers(): Result<List<Career>> = runCatching { content.careers() }
    override suspend fun getCareer(id: String): Result<Career?> =
        runCatching { content.careers().firstOrNull { it.id == id } }
}

class StoreQuizRepository @Inject constructor(
    private val content: ContentStore,
) : QuizRepository {
    override suspend fun getQuestions(): Result<List<Question>> = runCatching { content.questions() }
}
