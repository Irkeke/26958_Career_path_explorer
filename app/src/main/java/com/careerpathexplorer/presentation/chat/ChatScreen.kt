package com.careerpathexplorer.presentation.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.careerpathexplorer.ui.components.AppTopBar
import com.careerpathexplorer.ui.theme.Spacing

private val exampleQuestions = listOf(
    "What does a software developer do?",
    "Which subjects do I need to become a doctor?",
    "Why was this career recommended to me?",
)

/**
 * Chat interface. The assistant itself is built in Phase 6 behind a secure backend.
 * Until then the screen states that plainly instead of pretending to answer.
 */
@Composable
fun ChatScreen() {
    Scaffold(topBar = { AppTopBar("Career assistant") }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().imePadding()) {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(Spacing.screenHorizontal),
            ) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(Spacing.lg)) {
                            Text("Assistant not connected yet", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
                            Text(
                                "The AI career assistant needs a secure server to be set up (Phase 6). Until then, career details, the quiz and comparison all work without it.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }
                    }
                }
                item {
                    Bubble(
                        "Hi! Once I'm connected, I'll answer questions about careers, subjects and where to study, using the careers in this app and your quiz results. You'll be able to ask things like:",
                    )
                }
                items(exampleQuestions) { Bubble(it, isExample = true) }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.sm),
            ) {
                OutlinedTextField(
                    value = "",
                    onValueChange = {},
                    enabled = false,
                    placeholder = { Text("Available after Phase 6") },
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = {}, enabled = false) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send (not available yet)")
                }
            }
        }
    }
}

@Composable
private fun Bubble(text: String, isExample: Boolean = false) {
    Surface(
        color = if (isExample) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = if (isExample) null else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.widthIn(max = 300.dp),
    ) {
        Text(
            if (isExample) "\"$text\"" else text,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(Spacing.md),
        )
    }
}
