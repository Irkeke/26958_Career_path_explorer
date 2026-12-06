package com.careerpathexplorer.presentation.setup

import androidx.lifecycle.ViewModel
import com.careerpathexplorer.BuildConfig
import com.careerpathexplorer.data.remote.FirebaseStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SetupCheckUiState(
    val hiltInjectionWorks: Boolean = false,
    val firebaseConfigured: Boolean = false,
    val firebaseProjectId: String? = null,
    val versionName: String = "",
    val checksRun: Int = 0,
)

/**
 * Phase 2 diagnostic. If this screen renders with "Dependency injection: OK", then
 * Compose, Navigation, Hilt, ViewModel and StateFlow are wired correctly.
 */
@HiltViewModel
class SetupCheckViewModel @Inject constructor(
    private val firebaseStatus: FirebaseStatus,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SetupCheckUiState())
    val uiState: StateFlow<SetupCheckUiState> = _uiState.asStateFlow()

    init {
        runChecks()
    }

    fun runChecks() {
        _uiState.value = SetupCheckUiState(
            // Reaching this line means Hilt constructed the ViewModel and its dependency.
            hiltInjectionWorks = true,
            firebaseConfigured = firebaseStatus.isConfigured,
            firebaseProjectId = firebaseStatus.projectId,
            versionName = BuildConfig.VERSION_NAME,
            checksRun = _uiState.value.checksRun + 1,
        )
    }
}
