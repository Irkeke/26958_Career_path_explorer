package com.careerpathexplorer.data.repositories

import com.careerpathexplorer.data.remote.FirebaseStatus
import com.careerpathexplorer.data.remote.QuizResultMapper
import com.careerpathexplorer.di.ApplicationScope
import com.careerpathexplorer.domain.models.QuizResult
import com.careerpathexplorer.domain.scoring.ScoringEngine
import com.careerpathexplorer.utils.toUserMessage
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn

/**
 * Quiz results stored at users/{uid}/quizResults/{autoId}. Each attempt is a new,
 * immutable document, so the history is kept. The newest one is "latest".
 *
 * Writes are not awaited: Firestore applies them locally at once (so results show
 * offline) and syncs when the connection returns. A rejected write (for example,
 * rules not published) surfaces through [syncError].
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class FirestoreResultsRepository @Inject constructor(
    private val status: FirebaseStatus,
    private val auth: AuthRepository,
    private val firestoreProvider: Provider<FirebaseFirestore>,
    private val content: ContentStore,
    @ApplicationScope scope: CoroutineScope,
) : ResultsRepository {

    /** Result from this session, shown immediately while the remote copy catches up. */
    private val local = MutableStateFlow<QuizResult?>(null)
    private val _syncError = MutableStateFlow<String?>(null)
    override val syncError: StateFlow<String?> = _syncError.asStateFlow()

    private val remote: Flow<QuizResult?> = auth.currentUser
        .onEach { user -> if (user == null) local.value = null }
        .flatMapLatest { user ->
            if (user == null || !status.isConfigured) {
                flowOf(null)
            } else {
                callbackFlow {
                    val registration = collection(user.uid)
                        .orderBy("completedAtMillis", Query.Direction.DESCENDING)
                        .limit(1)
                        .addSnapshotListener { snapshot, error ->
                            if (error == null) trySend(snapshot?.documents?.firstOrNull()?.data)
                        }
                    awaitClose { registration.remove() }
                }.map { data -> data?.let { rebuild(it) } }
            }
        }

    override val latestResult: StateFlow<QuizResult?> =
        combine(local, remote) { l, r -> listOfNotNull(l, r).maxByOrNull { it.completedAtMillis } }
            .stateIn(scope, SharingStarted.Eagerly, null)

    override fun save(result: QuizResult) {
        local.value = result
        val uid = auth.currentUserOrNull()?.uid
        if (!status.isConfigured || uid == null) return
        val document = QuizResultMapper.toFirestore(result) + ("completedAt" to FieldValue.serverTimestamp())
        collection(uid).document()
            .set(document)
            .addOnFailureListener { e ->
                _syncError.value = "Your results are shown, but couldn't be saved to your account. ${e.toUserMessage()}"
            }
    }

    override fun clearSyncError() { _syncError.value = null }

    override fun clear() { local.value = null }

    /** Recalculates the full result from stored answers with the current scoring rules. */
    private suspend fun rebuild(data: Map<String, Any>): QuizResult? {
        val stored = QuizResultMapper.fromFirestore(data) ?: return null
        return runCatching {
            ScoringEngine.calculate(content.questions(), stored.answers, content.careers(), stored.completedAtMillis)
        }.getOrNull()
    }

    private fun collection(uid: String) =
        firestoreProvider.get().collection("users").document(uid).collection("quizResults")
}
