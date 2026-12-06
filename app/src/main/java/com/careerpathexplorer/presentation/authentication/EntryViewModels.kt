package com.careerpathexplorer.presentation.authentication

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.careerpathexplorer.data.local.AppPreferences
import com.careerpathexplorer.data.repositories.AuthRepository
import com.careerpathexplorer.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Decides where the app opens: home if signed in, login if onboarding was seen, else onboarding. */
@HiltViewModel
class SplashViewModel @Inject constructor(
    auth: AuthRepository,
    preferences: AppPreferences,
) : ViewModel() {
    val destination: StateFlow<String?> = flow {
        val onboardingDone = preferences.onboardingDone.first()
        emit(
            when {
                auth.currentUserOrNull() != null -> Routes.HOME
                onboardingDone -> Routes.LOGIN
                else -> Routes.ONBOARDING
            }
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)
}

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val preferences: AppPreferences,
) : ViewModel() {
    fun complete(onDone: () -> Unit) {
        viewModelScope.launch {
            preferences.setOnboardingDone()
            onDone()
        }
    }
}
