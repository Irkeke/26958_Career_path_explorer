package com.careerpathexplorer.presentation.quiz

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.careerpathexplorer.domain.models.Dimension
import com.careerpathexplorer.ui.components.AnswerOptionCard
import com.careerpathexplorer.ui.components.AppTopBar
import com.careerpathexplorer.ui.components.ChipGroup
import com.careerpathexplorer.ui.components.ErrorState
import com.careerpathexplorer.ui.components.GradientHeader
import com.careerpathexplorer.ui.components.LoadingState
import com.careerpathexplorer.ui.components.PrimaryButton
import com.careerpathexplorer.ui.components.QuizProgress
import com.careerpathexplorer.ui.components.SecondaryButton
import com.careerpathexplorer.ui.components.SectionCard
import com.careerpathexplorer.ui.theme.Spacing

@Composable
fun QuizIntroScreen(onStart: () -> Unit, onBack: () -> Unit, viewModel: QuizIntroViewModel = hiltViewModel()) {
    val answeredSoFar by viewModel.answeredSoFar.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        GradientHeader(
            title = "Interests and strengths quiz",
            subtitle = "20 questions · about 5 minutes",
            onBack = onBack,
        )
        Column(
            modifier = Modifier.padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.xl).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            SectionCard("What the quiz looks at") {
                ChipGroup(Dimension.entries.map { it.label })
            }
            SectionCard("How it works") {
                Text(
                    "Pick the answer that sounds most like you. There are no right or wrong answers. " +
                        "You can go back and change any answer before you finish.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Text(
                "Your match percentages show how closely each career fits your answers. They are guidance to help you explore, not a prediction of success.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (answeredSoFar > 0) {
                PrimaryButton("Continue ($answeredSoFar answered so far)", onClick = onStart)
                SecondaryButton("Start over", onClick = { viewModel.startOver(onStart) })
            } else {
                PrimaryButton("Start the quiz", onClick = onStart)
            }
        }
    }
}

@Composable
fun QuizScreen(onFinished: () -> Unit, onExit: () -> Unit, viewModel: QuizViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var confirmExit by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.finished) { if (state.finished) onFinished() }
    BackHandler(enabled = !state.isCalculating) { if (state.isFirst) confirmExit = true else viewModel.back() }

    Scaffold(
        topBar = {
            AppTopBar(title = "Quiz", actions = {
                IconButton(onClick = { confirmExit = true }) { Icon(Icons.Filled.Close, contentDescription = "Leave quiz") }
            })
        },
    ) { padding ->
        when {
            state.isLoading -> LoadingState(modifier = Modifier.padding(padding))
            state.loadError != null -> ErrorState(state.loadError!!, onRetry = viewModel::load, modifier = Modifier.padding(padding))
            state.isCalculating -> LoadingState("Calculating your matches...", Modifier.padding(padding))
            else -> {
                val question = state.current ?: return@Scaffold
                Column(
                    modifier = Modifier
                        .padding(padding)
                        .fillMaxSize()
                        .padding(horizontal = Spacing.screenHorizontal),
                ) {
                    QuizProgress(current = state.index + 1, total = state.questions.size)
                    Column(
                        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = Spacing.xl),
                        verticalArrangement = Arrangement.spacedBy(Spacing.md),
                    ) {
                        if (question.category.isNotBlank()) {
                            Text(question.category.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                        }
                        Text(question.text, style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(Spacing.sm))
                        question.options.forEach { option ->
                            AnswerOptionCard(
                                text = option.text,
                                selected = state.selectedOptionId == option.id,
                                onClick = { viewModel.select(option.id) },
                            )
                        }
                        state.validationError?.let {
                            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                        modifier = Modifier.padding(vertical = Spacing.lg),
                    ) {
                        SecondaryButton("Back", onClick = viewModel::back, enabled = !state.isFirst, modifier = Modifier.weight(1f))
                        PrimaryButton(if (state.isLast) "See my results" else "Next", onClick = viewModel::next, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }

    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            title = { Text("Leave the quiz?") },
            text = { Text("Your answers are saved on this phone. You can continue later from Home.") },
            confirmButton = { TextButton(onClick = { confirmExit = false; onExit() }) { Text("Leave") } },
            dismissButton = { TextButton(onClick = { confirmExit = false }) { Text("Keep going") } },
        )
    }

    state.submitError?.let { message ->
        AlertDialog(
            onDismissRequest = viewModel::dismissSubmitError,
            title = { Text("Couldn't calculate results") },
            text = { Text(message) },
            confirmButton = { TextButton(onClick = viewModel::dismissSubmitError) { Text("OK") } },
        )
    }
}
