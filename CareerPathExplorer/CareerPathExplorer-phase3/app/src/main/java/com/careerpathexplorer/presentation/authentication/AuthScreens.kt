package com.careerpathexplorer.presentation.authentication

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.careerpathexplorer.ui.components.AppTextField
import com.careerpathexplorer.ui.components.GradientHeader
import com.careerpathexplorer.ui.components.PasswordField
import com.careerpathexplorer.ui.components.PrimaryButton
import com.careerpathexplorer.ui.components.TextLinkButton
import com.careerpathexplorer.ui.theme.Spacing

/** Shared layout for auth screens: gradient header, scrolling form, keyboard-aware. */
@Composable
private fun AuthLayout(
    title: String,
    subtitle: String,
    onBack: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState()),
    ) {
        GradientHeader(title = title, subtitle = subtitle, onBack = onBack)
        Column(
            modifier = Modifier
                .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.xl)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) { content() }
    }
}

@Composable
private fun FormError(message: String?) {
    if (message == null) return
    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(Spacing.md),
        )
    }
}

@Composable
fun LoginScreen(
    onLoggedIn: () -> Unit,
    onRegister: () -> Unit,
    onForgotPassword: () -> Unit,
    viewModel: LoginViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.signedIn) { if (state.signedIn) onLoggedIn() }

    AuthLayout(title = "Welcome back", subtitle = "Sign in to continue exploring careers") {
        AppTextField(
            value = state.email, onValueChange = viewModel::onEmail, label = "Email",
            error = state.emailError, leadingIcon = Icons.Filled.Email,
            keyboardType = KeyboardType.Email, enabled = !state.isLoading,
        )
        PasswordField(
            value = state.password, onValueChange = viewModel::onPassword, label = "Password",
            error = state.passwordError, onImeAction = viewModel::submit, enabled = !state.isLoading,
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            Spacer(Modifier.weight(1f))
            TextLinkButton("Forgot password?", onClick = onForgotPassword)
        }
        FormError(state.errorMessage)
        PrimaryButton("Sign in", onClick = viewModel::submit, loading = state.isLoading)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = Spacing.sm)) {
            Spacer(Modifier.weight(1f))
            Text("New here?", style = MaterialTheme.typography.bodyMedium)
            TextLinkButton("Create an account", onClick = onRegister)
            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
fun RegisterScreen(
    onRegistered: () -> Unit,
    onBack: () -> Unit,
    viewModel: RegisterViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.registered) { if (state.registered) onRegistered() }

    AuthLayout(title = "Create your account", subtitle = "Save your results and favourite careers", onBack = onBack) {
        AppTextField(
            value = state.fullName, onValueChange = viewModel::onName, label = "Full name",
            error = state.nameError, leadingIcon = Icons.Filled.Person, enabled = !state.isLoading,
        )
        AppTextField(
            value = state.email, onValueChange = viewModel::onEmail, label = "Email",
            error = state.emailError, leadingIcon = Icons.Filled.Email,
            keyboardType = KeyboardType.Email, enabled = !state.isLoading,
        )
        PasswordField(
            value = state.password, onValueChange = viewModel::onPassword, label = "Password",
            error = state.passwordError, imeAction = ImeAction.Next, enabled = !state.isLoading,
        )
        if (state.passwordError == null) {
            Text(
                "At least 8 characters, with letters and numbers.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        PasswordField(
            value = state.confirmPassword, onValueChange = viewModel::onConfirm, label = "Confirm password",
            error = state.confirmError, onImeAction = viewModel::submit, enabled = !state.isLoading,
        )
        FormError(state.errorMessage)
        Spacer(Modifier.height(Spacing.sm))
        PrimaryButton("Create account", onClick = viewModel::submit, loading = state.isLoading)
    }
}

@Composable
fun ForgotPasswordScreen(onBack: () -> Unit, viewModel: ForgotPasswordViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    AuthLayout(title = "Reset password", subtitle = "We'll email you a link to choose a new password", onBack = onBack) {
        AppTextField(
            value = state.email, onValueChange = viewModel::onEmail, label = "Email",
            error = state.emailError, leadingIcon = Icons.Filled.Email,
            keyboardType = KeyboardType.Email, imeAction = ImeAction.Done,
            onImeAction = viewModel::submit, enabled = !state.isLoading,
        )
        FormError(state.errorMessage)
        if (state.sent) {
            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
                Text(
                    "If an account exists for ${state.email.trim()}, a reset link is on its way. Check your inbox and spam folder.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(Spacing.md),
                )
            }
        }
        Spacer(Modifier.height(Spacing.sm))
        PrimaryButton(if (state.sent) "Send again" else "Send reset link", onClick = viewModel::submit, loading = state.isLoading)
        TextLinkButton("Back to sign in", onClick = onBack, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}
