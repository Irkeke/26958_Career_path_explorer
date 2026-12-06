package com.careerpathexplorer.presentation.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.careerpathexplorer.data.repositories.AuthRepository
import com.careerpathexplorer.data.repositories.ResultsRepository
import com.careerpathexplorer.domain.models.AppUser
import com.careerpathexplorer.ui.components.GradientHeader
import com.careerpathexplorer.ui.components.PrimaryButton
import com.careerpathexplorer.ui.components.SecondaryButton
import com.careerpathexplorer.ui.components.SectionCard
import com.careerpathexplorer.ui.components.TextLinkButton
import com.careerpathexplorer.ui.theme.Purple
import com.careerpathexplorer.ui.theme.Spacing
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val auth: AuthRepository,
    private val results: ResultsRepository,
) : ViewModel() {
    val user: StateFlow<AppUser?> = auth.currentUser.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), auth.currentUserOrNull())

    fun signOut() {
        results.clear()
        auth.signOut()
    }
}

@Composable
fun ProfileScreen(
    onRetakeQuiz: () -> Unit,
    onViewResults: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onSignedOut: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val user by viewModel.user.collectAsStateWithLifecycle()
    var confirmSignOut by rememberSaveable { mutableStateOf(false) }
    val name = user?.name?.takeIf { it.isNotBlank() } ?: "Student"

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        GradientHeader(title = "Profile", subtitle = user?.email)
        Column(
            modifier = Modifier.padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Box(Modifier.size(80.dp).background(Purple, CircleShape), contentAlignment = Alignment.Center) {
                    Text(name.first().uppercase(), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onPrimary)
                }
                Spacer(Modifier.height(Spacing.sm))
                Text(name, style = MaterialTheme.typography.titleLarge)
            }
            PrimaryButton("Retake the quiz", onClick = onRetakeQuiz)
            SecondaryButton("View my results", onClick = onViewResults)
            SectionCard("About your results") {
                Text(
                    "Career matches compare your quiz answers with what each career involves. Use them to explore and talk with teachers, parents and counsellors. They are not a prediction of success.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            TextLinkButton("App diagnostics", onClick = onOpenDiagnostics, modifier = Modifier.align(Alignment.CenterHorizontally))
            SecondaryButton("Sign out", onClick = { confirmSignOut = true })
        }
    }

    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            title = { Text("Sign out?") },
            text = { Text("Your favourites stay saved in your account.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmSignOut = false
                    viewModel.signOut()
                    onSignedOut()
                }) { Text("Sign out") }
            },
            dismissButton = { TextButton(onClick = { confirmSignOut = false }) { Text("Cancel") } },
        )
    }
}
