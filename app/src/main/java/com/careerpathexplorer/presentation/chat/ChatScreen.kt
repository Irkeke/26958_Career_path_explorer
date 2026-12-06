package com.careerpathexplorer.presentation.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.careerpathexplorer.domain.assistant.ChatMessage
import com.careerpathexplorer.domain.assistant.ChatRole
import com.careerpathexplorer.ui.components.AppTopBar
import com.careerpathexplorer.ui.theme.Spacing

private val suggestions = listOf(
    "What does a software developer do?",
    "Which subjects do I need to become a doctor?",
    "What is the difference between a software developer and a data analyst?",
    "Where can I study to become an electrician?",
    "Why was my top career recommended to me?",
    "What skills should I develop?",
)

@Composable
fun ChatScreen(viewModel: ChatViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    // Keep the newest message in view.
    LaunchedEffect(state.messages.size, state.isSending) {
        val lastIndex = state.messages.size + (if (state.isSending) 1 else 0)
        if (lastIndex > 0) listState.animateScrollToItem(lastIndex)
    }

    Scaffold(
        topBar = {
            AppTopBar("Career assistant", actions = {
                if (state.messages.isNotEmpty()) {
                    IconButton(onClick = viewModel::askToClear) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear conversation")
                    }
                }
            })
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().imePadding()) {
            ConsentRow(
                checked = state.shareResults,
                hasResults = state.hasResults,
                onChange = viewModel::setShareResults,
            )
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = Spacing.screenHorizontal, vertical = Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                item { Intro(showSuggestions = state.messages.isEmpty(), onSuggestion = { viewModel.send(it) }) }
                items(state.messages, key = { it.id }) { Bubble(it) }
                if (state.isSending) item { TypingBubble() }
            }
            state.error?.let { error ->
                ErrorStrip(
                    message = error,
                    canRetry = state.failedQuestion != null,
                    onRetry = viewModel::retry,
                    onDismiss = viewModel::dismissError,
                )
            }
            InputRow(
                text = state.input,
                enabled = state.isOnline,
                canSend = state.canSend,
                onText = viewModel::onInput,
                onSend = { viewModel.send() },
            )
        }
    }

    if (state.confirmClear) {
        AlertDialog(
            onDismissRequest = viewModel::cancelClear,
            title = { Text("Clear the conversation?") },
            text = { Text("This deletes your chat history with the assistant from your account.") },
            confirmButton = { TextButton(onClick = viewModel::clear) { Text("Clear") } },
            dismissButton = { TextButton(onClick = viewModel::cancelClear) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ConsentRow(checked: Boolean, hasResults: Boolean, onChange: (Boolean) -> Unit) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.sm),
        ) {
            Column(Modifier.weight(1f)) {
                Text("Use my quiz results", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                Text(
                    if (hasResults) "Lets the assistant explain your matches. Off by default." else "Take the quiz first to share results.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
            Switch(checked = checked, onCheckedChange = onChange)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Intro(showSuggestions: Boolean, onSuggestion: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(
            "Ask about careers, school subjects, where to study and skills to build. Answers come from the career information in this app. Always confirm admission details with the institution.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (showSuggestions) {
            Text("Try asking:", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                suggestions.forEach { s ->
                    AssistChip(onClick = { onSuggestion(s) }, label = { Text(s, style = MaterialTheme.typography.bodySmall) })
                }
            }
        }
    }
}

@Composable
private fun Bubble(message: ChatMessage) {
    val isUser = message.role == ChatRole.USER
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart) {
        Surface(
            color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
            contentColor = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            shape = MaterialTheme.shapes.medium,
            border = if (isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.widthIn(max = 310.dp),
        ) {
            SelectionContainer {
                Text(message.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(Spacing.md))
            }
        }
    }
}

@Composable
private fun TypingBubble() {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(Spacing.md)) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(Spacing.sm))
            Text("Thinking...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ErrorStrip(message: String, canRetry: Boolean, onRetry: () -> Unit, onDismiss: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = Spacing.screenHorizontal, end = Spacing.xs, top = Spacing.xs, bottom = Spacing.xs),
        ) {
            Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.weight(1f))
            if (canRetry) TextButton(onClick = onRetry) { Text("Try again") }
            TextButton(onClick = onDismiss) { Text("Dismiss") }
        }
    }
}

@Composable
private fun InputRow(text: String, enabled: Boolean, canSend: Boolean, onText: (String) -> Unit, onSend: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.sm),
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = onText,
            enabled = enabled,
            placeholder = { Text(if (enabled) "Ask about a career..." else "You're offline") },
            maxLines = 4,
            shape = MaterialTheme.shapes.large,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { if (canSend) onSend() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            ),
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(Spacing.sm))
        FilledIconButton(onClick = onSend, enabled = enabled && canSend) {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
        }
    }
}
