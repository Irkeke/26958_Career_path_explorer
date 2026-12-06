package com.careerpathexplorer.data.repositories

import com.careerpathexplorer.data.remote.FirebaseStatus
import com.careerpathexplorer.utils.FirebaseNotConfiguredException
import com.careerpathexplorer.utils.NotSignedInException
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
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

interface FavouritesRepository {
    /** Career ids the signed-in user has saved. Empty when signed out. */
    val favouriteIds: Flow<Set<String>>
    suspend fun add(careerId: String): Result<Unit>
    suspend fun remove(careerId: String): Result<Unit>
}

/**
 * Stored at users/{uid}/favourites/{careerId}. Using the career id as the document id
 * makes duplicates impossible: saving twice overwrites the same document.
 * Firestore's offline cache keeps favourites visible without a connection and syncs later.
 */
@Singleton
class FirestoreFavouritesRepository @Inject constructor(
    private val status: FirebaseStatus,
    private val auth: AuthRepository,
    private val firestoreProvider: Provider<FirebaseFirestore>,
) : FavouritesRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override val favouriteIds: Flow<Set<String>> = auth.currentUser.flatMapLatest { user ->
        if (user == null || !status.isConfigured) {
            flowOf(emptySet())
        } else {
            callbackFlow {
                val registration = collection(user.uid).addSnapshotListener { snapshot, error ->
                    if (error == null) trySend(snapshot?.documents?.map { it.id }?.toSet() ?: emptySet())
                }
                awaitClose { registration.remove() }
            }
        }
    }

    override suspend fun add(careerId: String): Result<Unit> = runCatching {
        collection(requireUid()).document(careerId).set(
            mapOf("careerId" to careerId, "createdAt" to FieldValue.serverTimestamp())
        ).await()
        Unit
    }

    override suspend fun remove(careerId: String): Result<Unit> = runCatching {
        collection(requireUid()).document(careerId).delete().await()
        Unit
    }

    private fun requireUid(): String {
        if (!status.isConfigured) throw FirebaseNotConfiguredException()
        return auth.currentUserOrNull()?.uid ?: throw NotSignedInException()
    }

    private fun collection(uid: String) =
        firestoreProvider.get().collection("users").document(uid).collection("favourites")
}
