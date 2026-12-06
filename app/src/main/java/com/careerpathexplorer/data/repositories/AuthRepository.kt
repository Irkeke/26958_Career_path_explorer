package com.careerpathexplorer.data.repositories

import com.careerpathexplorer.data.remote.FirebaseStatus
import com.careerpathexplorer.domain.models.AppUser
import com.careerpathexplorer.utils.FirebaseNotConfiguredException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

interface AuthRepository {
    /** Emits the signed-in user, or null when signed out. */
    val currentUser: Flow<AppUser?>
    fun currentUserOrNull(): AppUser?
    suspend fun signIn(email: String, password: String): Result<Unit>
    suspend fun register(fullName: String, email: String, password: String): Result<Unit>
    suspend fun sendPasswordReset(email: String): Result<Unit>
    fun signOut()
}

/**
 * Firebase Authentication. FirebaseAuth is injected through a Provider so it is only
 * created once Firebase is confirmed to be configured; otherwise calls fail with a
 * clear message instead of crashing.
 */
@Singleton
class FirebaseAuthRepository @Inject constructor(
    private val status: FirebaseStatus,
    private val authProvider: Provider<FirebaseAuth>,
    private val firestoreProvider: Provider<FirebaseFirestore>,
) : AuthRepository {

    // Bumped after profile changes, because FirebaseAuth does not re-emit on displayName updates.
    private val profileVersion = MutableStateFlow(0)

    override val currentUser: Flow<AppUser?> =
        if (!status.isConfigured) {
            flowOf(null)
        } else {
            val authState = callbackFlow {
                val auth = authProvider.get()
                val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.toAppUser()) }
                auth.addAuthStateListener(listener)
                awaitClose { auth.removeAuthStateListener(listener) }
            }
            combine(authState, profileVersion) { _, _ -> currentUserOrNull() }
        }

    override fun currentUserOrNull(): AppUser? =
        if (status.isConfigured) authProvider.get().currentUser?.toAppUser() else null

    override suspend fun signIn(email: String, password: String): Result<Unit> = runCatching {
        val user = auth().signInWithEmailAndPassword(email.trim(), password).await().user
        // Not fatal: signing in must still work if the profile sync is slow or offline.
        if (user != null) runCatching { withTimeout(PROFILE_SYNC_TIMEOUT_MS) { ensureProfile(user) } }
        Unit
    }

    /**
     * Creates users/{uid} if it is missing (for example, if registration lost its connection
     * after the account was created), otherwise records the login time.
     * Field names match the validation in firestore.rules.
     */
    private suspend fun ensureProfile(user: FirebaseUser) {
        val doc = firestoreProvider.get().collection("users").document(user.uid)
        if (doc.get().await().exists()) {
            doc.update("lastLoginAt", FieldValue.serverTimestamp()).await()
        } else {
            val email = user.email.orEmpty()
            val name = user.displayName?.takeIf { it.isNotBlank() } ?: email.substringBefore('@').ifBlank { "Student" }
            doc.set(
                mapOf(
                    "userId" to user.uid,
                    "fullName" to name,
                    "email" to email,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    override suspend fun register(fullName: String, email: String, password: String): Result<Unit> = runCatching {
        val result = auth().createUserWithEmailAndPassword(email.trim(), password).await()
        val user = result.user ?: error("Account was not created. Please try again.")
        user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(fullName.trim()).build()).await()
        // Profile document. Not fatal if it fails: the account already exists and Phase 4 re-syncs it.
        runCatching {
            firestoreProvider.get().collection("users").document(user.uid).set(
                mapOf(
                    "userId" to user.uid,
                    "fullName" to fullName.trim(),
                    "email" to email.trim(),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
        profileVersion.value++
        Unit
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> = runCatching {
        auth().sendPasswordResetEmail(email.trim()).await()
        Unit
    }

    override fun signOut() {
        if (status.isConfigured) authProvider.get().signOut()
    }

    private fun auth(): FirebaseAuth {
        if (!status.isConfigured) throw FirebaseNotConfiguredException()
        return authProvider.get()
    }

    private fun FirebaseUser.toAppUser() = AppUser(uid = uid, name = displayName, email = email)

    private companion object {
        const val PROFILE_SYNC_TIMEOUT_MS = 5_000L
    }
}
