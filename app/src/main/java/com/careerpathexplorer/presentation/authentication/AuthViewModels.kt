package com.careerpathexplorer.presentation.authentication

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.careerpathexplorer.data.repositories.AuthRepository
import com.careerpathexplorer.domain.validation.Validators
import com.careerpathexplorer.utils.toUserMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val emailError: String? = null,
    val passwordError: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val signedIn: Boolean = false,
)

@HiltViewModel
class LoginViewModel @Inject constructor(private val auth: AuthRepository) : ViewModel() {
    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    fun onEmail(v: String) = _state.update { it.copy(email = v, emailError = null, errorMessage = null) }
    fun onPassword(v: String) = _state.update { it.copy(password = v, passwordError = null, errorMessage = null) }

    fun submit() {
        val s = _state.value
        if (s.isLoading) return
        val emailError = Validators.email(s.email)
        val passwordError = Validators.loginPassword(s.password)
        if (emailError != null || passwordError != null) {
            _state.update { it.copy(emailError = emailError, passwordError = passwordError) }
            return
        }
        _state.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            auth.signIn(s.email, s.password)
                .onSuccess { _state.update { it.copy(isLoading = false, signedIn = true) } }
                .onFailure { e -> _state.update { it.copy(isLoading = false, errorMessage = e.toUserMessage()) } }
        }
    }
}

data class RegisterUiState(
    val fullName: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val nameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmError: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val registered: Boolean = false,
)

@HiltViewModel
class RegisterViewModel @Inject constructor(private val auth: AuthRepository) : ViewModel() {
    private val _state = MutableStateFlow(RegisterUiState())
    val state: StateFlow<RegisterUiState> = _state.asStateFlow()

    fun onName(v: String) = _state.update { it.copy(fullName = v, nameError = null, errorMessage = null) }
    fun onEmail(v: String) = _state.update { it.copy(email = v, emailError = null, errorMessage = null) }
    fun onPassword(v: String) = _state.update { it.copy(password = v, passwordError = null, errorMessage = null) }
    fun onConfirm(v: String) = _state.update { it.copy(confirmPassword = v, confirmError = null, errorMessage = null) }

    fun submit() {
        val s = _state.value
        if (s.isLoading) return
        val errors = s.copy(
            nameError = Validators.fullName(s.fullName),
            emailError = Validators.email(s.email),
            passwordError = Validators.newPassword(s.password),
            confirmError = Validators.confirmPassword(s.password, s.confirmPassword),
        )
        if (listOf(errors.nameError, errors.emailError, errors.passwordError, errors.confirmError).any { it != null }) {
            _state.value = errors
            return
        }
        _state.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            auth.register(s.fullName, s.email, s.password)
                .onSuccess { _state.update { it.copy(isLoading = false, registered = true) } }
                .onFailure { e -> _state.update { it.copy(isLoading = false, errorMessage = e.toUserMessage()) } }
        }
    }
}

data class ForgotPasswordUiState(
    val email: String = "",
    val emailError: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val sent: Boolean = false,
)

@HiltViewModel
class ForgotPasswordViewModel @Inject constructor(private val auth: AuthRepository) : ViewModel() {
    private val _state = MutableStateFlow(ForgotPasswordUiState())
    val state: StateFlow<ForgotPasswordUiState> = _state.asStateFlow()

    fun onEmail(v: String) = _state.update { it.copy(email = v, emailError = null, errorMessage = null, sent = false) }

    fun submit() {
        val s = _state.value
        if (s.isLoading) return
        val emailError = Validators.email(s.email)
        if (emailError != null) {
            _state.update { it.copy(emailError = emailError) }
            return
        }
        _state.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            auth.sendPasswordReset(s.email)
                .onSuccess { _state.update { it.copy(isLoading = false, sent = true) } }
                .onFailure { e -> _state.update { it.copy(isLoading = false, errorMessage = e.toUserMessage()) } }
        }
    }
}
