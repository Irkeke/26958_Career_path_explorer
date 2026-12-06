package com.careerpathexplorer.presentation.setup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.careerpathexplorer.BuildConfig
import com.careerpathexplorer.data.remote.FirebaseStatus
import com.careerpathexplorer.data.repositories.AuthRepository
import com.careerpathexplorer.data.repositories.ContentStore
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SetupCheckUiState(
    val hiltInjectionWorks: Boolean = false,
    val firebaseConfigured: Boolean = false,
    val firebaseProjectId: String? = null,
    val signedInEmail: String? = null,
    val careersSummary: String? = null,
    val questionsSummary: String? = null,
    val careersFromFirestore: Boolean = false,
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
}
