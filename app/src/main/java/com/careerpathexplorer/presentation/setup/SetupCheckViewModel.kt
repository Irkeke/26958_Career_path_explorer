package com.careerpathexplorer.presentation.setup

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.careerpathexplorer.BuildConfig
import com.careerpathexplorer.appcheck.AppCheckSetup
import com.careerpathexplorer.data.remote.AssistantService
import com.careerpathexplorer.data.remote.FirebaseStatus
import com.careerpathexplorer.data.repositories.AuthRepository
import com.careerpathexplorer.data.repositories.ContentStore
import com.careerpathexplorer.utils.toUserMessage
import com.google.firebase.appcheck.FirebaseAppCheck
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

data class SetupCheckUiState(
    val hiltInjectionWorks: Boolean = false,
    val firebaseConfigured: Boolean = false,
    val firebaseProjectId: String? = null,
    val signedInEmail: String? = null,
    val careersSummary: String? = null,
    val questionsSummary: String? = null,
    val careersFromFirestore: Boolean = false,
    val appCheckProvider: String = AppCheckSetup.PROVIDER_NAME,
    val appCheckOk: Boolean? = null,
    val appCheckDetail: String = "Checking...",
    val debugToken: String? = null,
    val debugTokenBuiltIn: Boolean = false,
    val aiTesting: Boolean = false,
    val aiOk: Boolean? = null,
    val aiDetail: String = "Not tested yet. Tap \"Test the assistant\".",
    val versionName: String = "",
    val checksRun: Int = 0,
)

/**
 * App diagnostics: build wiring, Firebase connection, sign-in state and where the
 * careers and quiz questions were loaded from (Firestore or the bundled copy).
 */
@HiltViewModel
class SetupCheckViewModel @Inject constructor(
    private val firebaseStatus: FirebaseStatus,
    private val auth: AuthRepository,
    private val content: ContentStore,
    private val assistant: AssistantService,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SetupCheckUiState())
    val uiState: StateFlow<SetupCheckUiState> = _uiState.asStateFlow()

    init {
        runChecks()
    }

    fun runChecks() {
        _uiState.update {
            it.copy(
                // Reaching this line means Hilt constructed the ViewModel and its dependencies.
                hiltInjectionWorks = true,
                firebaseConfigured = firebaseStatus.isConfigured,
                firebaseProjectId = firebaseStatus.projectId,
                signedInEmail = auth.currentUserOrNull()?.email,
                versionName = BuildConfig.VERSION_NAME,
                checksRun = it.checksRun + 1,
            )
        }
        viewModelScope.launch { checkAppCheck() }
        viewModelScope.launch {
            val careers = runCatching { content.careers().size }.getOrNull()
            val questions = runCatching { content.questions().size }.getOrNull()
            _uiState.update {
                it.copy(
                    careersSummary = careers?.let { n -> "$n careers from ${content.careersSource?.label}" } ?: "Careers could not be loaded",
                    questionsSummary = questions?.let { n -> "$n questions from ${content.questionsSource?.label}" } ?: "Questions could not be loaded",
                    careersFromFirestore = content.careersSource?.name == "FIRESTORE",
                )
            }
        }
    }

    /** Asks App Check for a token. Fails when this build's debug token isn't registered. */
    private suspend fun checkAppCheck() {
        if (!firebaseStatus.isConfigured) {
            _uiState.update { it.copy(appCheckOk = false, appCheckDetail = "Firebase is not configured.") }
            return
        }
        val result = runCatching { withTimeout(15_000) { FirebaseAppCheck.getInstance().getAppCheckToken(false).await() } }
        _uiState.update {
            it.copy(
                appCheckOk = result.isSuccess,
                appCheckDetail = if (result.isSuccess) "Token issued: AI requests will be accepted."
                else "No valid token. Register this build's debug token in Firebase (App Check > Apps > Manage debug tokens).",
                debugToken = AppCheckSetup.debugTokenInUse(context),
                debugTokenBuiltIn = AppCheckSetup.tokenWasBuiltIn(),
            )
        }
    }

    /** Sends one tiny question to the assistant to prove the whole AI path works. */
    fun testAssistant() {
        if (_uiState.value.aiTesting) return
        _uiState.update { it.copy(aiTesting = true, aiOk = null, aiDetail = "Asking the assistant...") }
        viewModelScope.launch {
            val result = assistant.reply(
                history = emptyList(),
                question = "Reply with the single word OK.",
                systemInstruction = "You are a connection test. Reply with the single word OK.",
            )
            _uiState.update {
                it.copy(
                    aiTesting = false,
                    aiOk = result.isSuccess,
                    aiDetail = result.fold({ answer -> "Working. The assistant replied: \"${answer.take(40)}\"" }, { e -> e.toUserMessage() }),
                )
            }
        }
    }
}
