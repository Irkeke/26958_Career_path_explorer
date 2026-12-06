package com.careerpathexplorer.fakes

import com.careerpathexplorer.data.local.AssistantSettings
import com.careerpathexplorer.data.local.QuizProgress
import com.careerpathexplorer.data.local.QuizProgressStore
import com.careerpathexplorer.data.local.SeedDataSource
import com.careerpathexplorer.data.remote.AssistantService
import com.careerpathexplorer.data.remote.NetworkMonitor
import com.careerpathexplorer.data.repositories.AuthRepository
import com.careerpathexplorer.data.repositories.CareerRepository
import com.careerpathexplorer.data.repositories.ChatRepository
import com.careerpathexplorer.data.repositories.FavouritesRepository
import com.careerpathexplorer.data.repositories.QuizRepository
import com.careerpathexplorer.data.repositories.ResultsRepository
import com.careerpathexplorer.di.RepositoryModule
import com.careerpathexplorer.domain.assistant.ChatMessage
import com.careerpathexplorer.domain.assistant.ChatRole
import com.careerpathexplorer.domain.models.AppUser
import com.careerpathexplorer.domain.models.Career
import com.careerpathexplorer.domain.models.Question
import com.careerpathexplorer.domain.models.QuizResult
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map

/**
 * Replaces every Firebase-backed repository with an in-memory fake for UI tests.
 * Careers and questions still come from the real bundled seed data, so screens show real content.
 * Each test gets fresh fakes (Hilt builds a new component per test).
 */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [RepositoryModule::class])
object TestRepositoryModule {
    @Provides @Singleton fun fakeAuth(): FakeAuthRepository = FakeAuthRepository()
    @Provides fun auth(f: FakeAuthRepository): AuthRepository = f

    @Provides @Singleton fun careers(seed: SeedDataSource): CareerRepository = SeedCareerRepository(seed)
    @Provides @Singleton fun quiz(seed: SeedDataSource): QuizRepository = SeedQuizRepository(seed)

    @Provides @Singleton fun results(): ResultsRepository = InMemoryResultsRepository()
    @Provides @Singleton fun favourites(): FavouritesRepository = InMemoryFavouritesRepository()
    @Provides @Singleton fun progress(): QuizProgressStore = InMemoryQuizProgressStore()

    @Provides @Singleton fun fakeNetwork(): FakeNetworkMonitor = FakeNetworkMonitor()
    @Provides fun network(f: FakeNetworkMonitor): NetworkMonitor = f

    @Provides @Singleton fun assistant(): AssistantService = FakeAssistantService()
    @Provides @Singleton fun chat(): ChatRepository = InMemoryChatRepository()
    @Provides @Singleton fun assistantSettings(): AssistantSettings = InMemoryAssistantSettings()
}

class FakeAuthRepository : AuthRepository {
    val user = MutableStateFlow<AppUser?>(AppUser("test-user", "Alice Uwase", "alice@example.com"))
    override val currentUser: Flow<AppUser?> = user
    override fun currentUserOrNull(): AppUser? = user.value
    override suspend fun signIn(email: String, password: String): Result<Unit> {
        user.value = AppUser("test-user", "Alice Uwase", email)
        return Result.success(Unit)
    }
    override suspend fun register(fullName: String, email: String, password: String): Result<Unit> {
        user.value = AppUser("test-user", fullName, email)
        return Result.success(Unit)
    }
    override suspend fun sendPasswordReset(email: String): Result<Unit> = Result.success(Unit)
    override fun signOut() { user.value = null }
}

class SeedCareerRepository(private val seed: SeedDataSource) : CareerRepository {
    override suspend fun getCareers(): Result<List<Career>> = runCatching { seed.careers() }
    override suspend fun getCareer(id: String): Result<Career?> = runCatching { seed.careers().firstOrNull { it.id == id } }
}

class SeedQuizRepository(private val seed: SeedDataSource) : QuizRepository {
    override suspend fun getQuestions(): Result<List<Question>> = runCatching { seed.questions() }
}

class InMemoryResultsRepository : ResultsRepository {
    override val latestResult = MutableStateFlow<QuizResult?>(null)
    override val syncError: StateFlow<String?> = MutableStateFlow(null)
    override fun save(result: QuizResult) { latestResult.value = result }
    override fun clearSyncError() {}
    override fun clear() { latestResult.value = null }
}

class InMemoryFavouritesRepository : FavouritesRepository {
    private val ids = MutableStateFlow<Set<String>>(emptySet())
    override val favouriteIds: Flow<Set<String>> = ids
    override suspend fun add(careerId: String): Result<Unit> { ids.value = ids.value + careerId; return Result.success(Unit) }
    override suspend fun remove(careerId: String): Result<Unit> { ids.value = ids.value - careerId; return Result.success(Unit) }
}

class InMemoryQuizProgressStore : QuizProgressStore {
    private val saved = MutableStateFlow<Map<String, QuizProgress>>(emptyMap())
    override fun observe(userKey: String): Flow<QuizProgress?> = saved.map { it[userKey] }
    override suspend fun load(userKey: String): QuizProgress? = saved.value[userKey]
    override suspend fun save(userKey: String, progress: QuizProgress) { saved.value = saved.value + (userKey to progress) }
    override suspend fun clear(userKey: String) { saved.value = saved.value - userKey }
}

class FakeNetworkMonitor : NetworkMonitor {
    val online = MutableStateFlow(true)
    override val isOnline: Flow<Boolean> = online
}

class FakeAssistantService : AssistantService {
    override suspend fun reply(history: List<ChatMessage>, question: String, systemInstruction: String): Result<String> =
        Result.success(FAKE_ANSWER)

    companion object {
        const val FAKE_ANSWER = "Software developers design, build and test the apps people use every day."
    }
}

class InMemoryChatRepository : ChatRepository {
    private var next = 0
    private val stored = MutableStateFlow<List<ChatMessage>>(emptyList())
    override val messages: Flow<List<ChatMessage>> = stored
    override fun add(role: ChatRole, text: String): Result<Unit> {
        next++
        stored.value = stored.value + ChatMessage("m$next", role, text, next.toLong())
        return Result.success(Unit)
    }
    override suspend fun clear(): Result<Unit> { stored.value = emptyList(); return Result.success(Unit) }
}

class InMemoryAssistantSettings : AssistantSettings {
    private val share = MutableStateFlow(false)
    override val shareResultsWithAssistant: Flow<Boolean> = share
    override suspend fun setShareResultsWithAssistant(allowed: Boolean) { share.value = allowed }
}
