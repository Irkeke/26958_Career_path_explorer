package com.careerpathexplorer.data.repositories

import com.careerpathexplorer.data.remote.FirebaseStatus
import com.careerpathexplorer.domain.assistant.ChatMessage
import com.careerpathexplorer.domain.assistant.ChatRole
import com.careerpathexplorer.utils.FirebaseNotConfiguredException
import com.careerpathexplorer.utils.NotSignedInException
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await

interface ChatRepository {
    /** The signed-in student's conversation, oldest first. */
    val messages: Flow<List<ChatMessage>>
    fun add(role: ChatRole, text: String): Result<Unit>
    suspend fun clear(): Result<Unit>
}

/**
 * Chat history at users/{uid}/chats/main/messages/{autoId}.
 * Writes are not awaited: Firestore shows them immediately and syncs in the background.
 */
@Singleton
class FirestoreChatRepository @Inject constructor(
    private val status: FirebaseStatus,
    private val auth: AuthRepository,
    private val firestoreProvider: Provider<FirebaseFirestore>,
) : ChatRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override val messages: Flow<List<ChatMessage>> = auth.currentUser.flatMapLatest { user ->
        if (user == null || !status.isConfigured) {
            flowOf(emptyList())
        } else {
            callbackFlow {
                val registration = collection(user.uid)
                    .orderBy("createdAtMillis", Query.Direction.ASCENDING)
                    .limitToLast(MAX_MESSAGES)
                    .addSnapshotListener { snapshot, error ->
                        if (error != null) return@addSnapshotListener
                        val list = snapshot?.documents.orEmpty().mapNotNull { doc ->
                            val text = doc.getString("text") ?: return@mapNotNull null
                            val role = when (doc.getString("role")) {
                                "user" -> ChatRole.USER
                                "assistant" -> ChatRole.ASSISTANT
                                else -> return@mapNotNull null
                            }
                            ChatMessage(doc.id, role, text, doc.getLong("createdAtMillis") ?: 0L)
                        }
                        trySend(list)
                    }
                awaitClose { registration.remove() }
            }
        }
    }

    override fun add(role: ChatRole, text: String): Result<Unit> = runCatching {
        val uid = requireUid()
        collection(uid).document().set(
            mapOf(
                "role" to if (role == ChatRole.USER) "user" else "assistant",
                "text" to text.take(MAX_TEXT),
                "createdAtMillis" to System.currentTimeMillis(),
                "createdAt" to FieldValue.serverTimestamp(),
            )
        )
        Unit
    }

    override suspend fun clear(): Result<Unit> = runCatching {
        val col = collection(requireUid())
        val docs = col.get().await().documents
        docs.chunked(400).forEach { chunk ->
            val batch = firestoreProvider.get().batch()
            chunk.forEach { batch.delete(it.reference) }
            batch.commit().await()
        }
    }

    private fun requireUid(): String {
        if (!status.isConfigured) throw FirebaseNotConfiguredException()
        return auth.currentUserOrNull()?.uid ?: throw NotSignedInException()
    }

    private fun collection(uid: String) = firestoreProvider.get()
        .collection("users").document(uid)
        .collection("chats").document("main")
        .collection("messages")

    private companion object {
        const val MAX_MESSAGES = 100L
        const val MAX_TEXT = 4_000
    }
}
