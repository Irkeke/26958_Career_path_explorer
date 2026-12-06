package com.careerpathexplorer.testing

import com.careerpathexplorer.data.local.AssistantSettings
import com.careerpathexplorer.data.local.QuizProgress
import com.careerpathexplorer.data.local.QuizProgressStore
import com.careerpathexplorer.data.remote.AssistantService
import com.careerpathexplorer.data.remote.NetworkMonitor
import com.careerpathexplorer.data.repositories.AuthRepository
import com.careerpathexplorer.data.repositories.CareerRepository
import com.careerpathexplorer.data.repositories.ChatRepository
import com.careerpathexplorer.data.repositories.FavouritesRepository
import com.careerpathexplorer.data.repositories.QuizRepository
import com.careerpathexplorer.data.repositories.ResultsRepository
import com.careerpathexplorer.domain.assistant.ChatMessage
import com.careerpathexplorer.domain.assistant.ChatRole
import com.careerpathexplorer.domain.models.AnswerOption
import com.careerpathexplorer.domain.models.AppUser
import com.careerpathexplorer.domain.models.Career
import com.careerpathexplorer.domain.models.Dimension
import com.careerpathexplorer.domain.models.Question
import com.careerpathexplorer.domain.models.QuizResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/** Replaces Dispatchers.Main (used by viewModelScope) with a test dispatcher. */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(val dispatcher: TestDispatcher = UnconfinedTestDispatcher()) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) = Dispatchers.resetMain()
}

object TestData {
    /** Four questions; option "a" is technical, option "b" is caring. */
    val questions: List<Question> = (1..4).map { i ->
        Question(
            id = "q$i",
            text = "Question $i",
            options = listOf(
                AnswerOption("q${i}a", "Tech", mapOf(Dimension.TECHNICAL to 2.0, Dimension.ANALYTICAL to 1.0)),
                AnswerOption("q${i}b", "Care", mapOf(Dimension.CARING to 2.0, Dimension.SOCIAL to 1.0)),
            ),
        )
    }

    private fun profile(vararg pairs: Pair<Dimension, Double>) = Dimension.entries.associateWith { 0.1 } + pairs.toMap()

    val developer = Career("dev", "Developer", category = "Technology", profile = profile(Dimension.TECHNICAL to 1.0, Dimension.ANALYTICAL to 0.8))
    val nurse = Career("nurse", "Nurse", category = "Health", profile = profile(Dimension.CARING to 1.0, Dimension.SOCIAL to 0.9))
    val careers = listOf(developer, nurse)
}

class FakeAuthRepository(user: AppUser? = AppUser("alice", "Alice Uwase", "alice@example.com")) : AuthRepository {
    val user = MutableStateFlow(user)
    var signInResult: Result<Unit> = Result.success(Unit)
    var signInCalls = 0

    override val currentUser: Flow<AppUser?> = this.user
    override fun currentUserOrNull(): AppUser? = user.value
    override suspend fun signIn(email: String, password: String): Result<Unit> { signInCalls++; return signInResult }
    override suspend fun register(fullName: String, email: String, password: String): Result<Unit> = Result.success(Unit)
    override suspend fun sendPasswordReset(email: String): Result<Unit> = Result.success(Unit)
    override fun signOut() { user.value = null }
}

class FakeCareerRepository(private val careers: List<Career> = TestData.careers) : CareerRepository {
    override suspend fun getCareers(): Result<List<Career>> = Result.success(careers)
    override suspend fun getCareer(id: String): Result<Career?> = Result.success(careers.firstOrNull { it.id == id })
}

class FakeQuizRepository(private val questions: List<Question> = TestData.questions) : QuizRepository {
    override suspend fun getQuestions(): Result<List<Question>> = Result.success(questions)
}

class FakeResultsRepository : ResultsRepository {
    override val latestResult = MutableStateFlow<QuizResult?>(null)
    override val syncError = MutableStateFlow<String?>(null)
    override fun save(result: QuizResult) { latestResult.value = result }
    override fun clearSyncError() { syncError.value = null }
    override fun clear() { latestResult.value = null }
}

class FakeFavouritesRepository : FavouritesRepository {
    val ids = MutableStateFlow<Set<String>>(emptySet())
    var failWith: Throwable? = null
    var addCalls = 0
    var removeCalls = 0

    override val favouriteIds: Flow<Set<String>> = ids
    override suspend fun add(careerId: String): Result<Unit> {
        addCalls++
        failWith?.let { return Result.failure(it) }
        ids.value = ids.value + careerId // a set: adding twice keeps one copy
        return Result.success(Unit)
    }
    override suspend fun remove(careerId: String): Result<Unit> {
        removeCalls++
        failWith?.let { return Result.failure(it) }
        ids.value = ids.value - careerId
        return Result.success(Unit)
    }
}

class FakeQuizProgressStore : QuizProgressStore {
    val saved = MutableStateFlow<Map<String, QuizProgress>>(emptyMap())
    override fun observe(userKey: String): Flow<QuizProgress?> = saved.map { it[userKey] }
    override suspend fun load(userKey: String): QuizProgress? = saved.value[userKey]
    override suspend fun save(userKey: String, progress: QuizProgress) { saved.value = saved.value + (userKey to progress) }
    override suspend fun clear(userKey: String) { saved.value = saved.value - userKey }
}

class FakeChatRepository : ChatRepository {
    private var nextId = 0
    val stored = MutableStateFlow<List<ChatMessage>>(emptyList())
    override val messages: Flow<List<ChatMessage>> = stored
    override fun add(role: ChatRole, text: String): Result<Unit> {
        stored.value = stored.value + ChatMessage("m${nextId++}", role, text, nextId.toLong())
        return Result.success(Unit)
    }
    override suspend fun clear(): Result<Unit> { stored.value = emptyList(); return Result.success(Unit) }
}

class FakeAssistantService : AssistantService {
    var answer: Result<String> = Result.success("A nurse cares for patients.")
    val calls = mutableListOf<Triple<List<ChatMessage>, String, String>>()
    override suspend fun reply(history: List<ChatMessage>, question: String, systemInstruction: String): Result<String> {
        calls += Triple(history, question, systemInstruction)
        return answer
    }
}

class FakeAssistantSettings(share: Boolean = false) : AssistantSettings {
    val share = MutableStateFlow(share)
    override val shareResultsWithAssistant: Flow<Boolean> = this.share
    override suspend fun setShareResultsWithAssistant(allowed: Boolean) { share.value = allowed }
}

class FakeNetworkMonitor(online: Boolean = true) : NetworkMonitor {
    val online = MutableStateFlow(online)
    override val isOnline: Flow<Boolean> = this.online
}
