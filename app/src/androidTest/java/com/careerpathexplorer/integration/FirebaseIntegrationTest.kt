package com.careerpathexplorer.integration

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.careerpathexplorer.data.local.SeedDataSource
import com.careerpathexplorer.data.remote.FirebaseStatus
import com.careerpathexplorer.data.remote.RemoteContentSource
import com.careerpathexplorer.data.repositories.ContentStore
import com.careerpathexplorer.data.repositories.FirebaseAuthRepository
import com.careerpathexplorer.data.repositories.FirestoreChatRepository
import com.careerpathexplorer.data.repositories.FirestoreFavouritesRepository
import com.careerpathexplorer.data.repositories.FirestoreResultsRepository
import com.careerpathexplorer.domain.assistant.ChatRole
import com.careerpathexplorer.domain.scoring.ScoringEngine
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.UUID
import javax.inject.Provider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Integration tests: the app's REAL repositories talking to the Firebase Auth and Firestore
 * emulators, with the real firestore.rules loaded. Each test signs up a brand-new user.
 */
@RunWith(AndroidJUnit4::class)
class FirebaseIntegrationTest {

    private lateinit var context: Context
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var authRepo: FirebaseAuthRepository
    private lateinit var status: FirebaseStatus
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val authProvider = Provider { auth }
    private val dbProvider = Provider { db }

    private val email = "student-${UUID.randomUUID().toString().take(8)}@example.com"
    private val password = "career2026"

    @Before
    fun setUp() {
        FirebaseEmulators.assumeAvailable()
        context = InstrumentationRegistry.getInstrumentation().targetContext
        auth = FirebaseEmulators.auth(context)
        db = FirebaseEmulators.firestore(context)
        auth.signOut()
        status = FirebaseStatus(context)
        authRepo = FirebaseAuthRepository(status, authProvider, dbProvider)
    }

    @After
    fun tearDown() {
        scope.cancel()
        if (::auth.isInitialized) auth.signOut()
    }

    private fun <T> blocking(block: suspend () -> T): T = runBlocking { withTimeout(30_000) { block() } }

    private fun register() = blocking {
        authRepo.register("Aline Uwase", email, password).getOrThrow()
    }

    // ------------------------------------------------------------------ registration and login

    @Test
    fun registrationCreatesAccountAndProfileDocument() {
        register()
        val user = authRepo.currentUserOrNull()
        assertNotNull(user)
        assertEquals(email, user!!.email)

        val profile = blocking { db.collection("users").document(user.uid).get().await() }
        assertTrue(profile.exists())
        assertEquals("Aline Uwase", profile.getString("fullName"))
        assertEquals(user.uid, profile.getString("userId"))
    }

    @Test
    fun loginWorksWithTheRightPasswordOnly() {
        register()
        authRepo.signOut()
        assertEquals(null, authRepo.currentUserOrNull())

        val wrong = blocking { authRepo.signIn(email, "wrong-password1") }
        assertTrue("wrong password must fail", wrong.isFailure)

        val right = blocking { authRepo.signIn(email, password) }
        assertTrue(right.isSuccess)
        assertEquals(email, authRepo.currentUserOrNull()?.email)
    }

    @Test
    fun passwordResetRequestIsAccepted() {
        register()
        val result = blocking { authRepo.sendPasswordReset(email) }
        assertTrue(result.isSuccess)
    }

    // ------------------------------------------------------------------ favourites

    @Test
    fun favouritesAreSavedWithoutDuplicatesAndCanBeRemoved() {
        register()
        val favourites = FirestoreFavouritesRepository(status, authRepo, dbProvider)
        blocking {
            favourites.add("software-developer").getOrThrow()
            favourites.add("software-developer").getOrThrow() // same document: no duplicate
            favourites.add("registered-nurse").getOrThrow()
        }
        val ids = blocking { favourites.favouriteIds.first { it.size == 2 } }
        assertEquals(setOf("software-developer", "registered-nurse"), ids)

        blocking { favourites.remove("registered-nurse").getOrThrow() }
        val after = blocking { favourites.favouriteIds.first { it.size == 1 } }
        assertEquals(setOf("software-developer"), after)
    }

    // ------------------------------------------------------------------ quiz results and career data

    @Test
    fun quizResultIsStoredAndRestoredAfterRestart() {
        register()
        val seed = SeedDataSource(context, Dispatchers.IO)
        val content = ContentStore(seed, RemoteContentSource(dbProvider), status)

        val questions = blocking { content.questions() }
        val careers = blocking { content.careers() }
        // Career data is read from Firestore when seeded; the emulator is empty, so the bundled copy is used.
        assertTrue(careers.size >= 10)
        assertEquals(20, questions.size)

        val answers = questions.associate { it.id to it.options.first().id }
        val result = ScoringEngine.calculate(questions, answers, careers, completedAtMillis = System.currentTimeMillis())
        FirestoreResultsRepository(status, authRepo, dbProvider, content, scope).save(result)

        // Wait until the write reached the emulator.
        val uid = authRepo.currentUserOrNull()!!.uid
        blocking {
            while (db.collection("users").document(uid).collection("quizResults").get().await().isEmpty) {
                kotlinx.coroutines.delay(200)
            }
        }

        // A brand-new repository (as after an app restart) rebuilds the same ranking from Firestore.
        val restarted = FirestoreResultsRepository(status, authRepo, dbProvider, content, scope)
        val restored = blocking { restarted.latestResult.first { it != null } }!!
        assertEquals(result.matches.map { it.career.id to it.percent }, restored.matches.map { it.career.id to it.percent })
    }

    // ------------------------------------------------------------------ chat history

    @Test
    fun chatHistoryIsSavedInOrderAndCanBeCleared() {
        register()
        val chat = FirestoreChatRepository(status, authRepo, dbProvider)
        chat.add(ChatRole.USER, "What does a nurse do?").getOrThrow()
        chat.add(ChatRole.ASSISTANT, "Nurses care for patients.").getOrThrow()

        val messages = blocking { chat.messages.first { it.size == 2 } }
        assertEquals(listOf(ChatRole.USER, ChatRole.ASSISTANT), messages.map { it.role })

        blocking { chat.clear().getOrThrow() }
        blocking { chat.messages.first { it.isEmpty() } }
    }

    // ------------------------------------------------------------------ security rules from the app's side

    @Test
    fun aStudentCannotReadAnotherStudentsData() {
        register()
        val other = blocking {
            runCatching { db.collection("users").document("someone-else").get().await() }
        }
        assertTrue("reading another user's profile must be denied", other.isFailure)
    }
}
