package com.careerpathexplorer.presentation.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.careerpathexplorer.ui.components.ChipGroup
import com.careerpathexplorer.ui.components.GradientHeader
import com.careerpathexplorer.ui.components.MatchRing
import com.careerpathexplorer.ui.components.PrimaryButton
import com.careerpathexplorer.ui.components.SecondaryButton
import com.careerpathexplorer.ui.theme.BrandGradients
import com.careerpathexplorer.ui.theme.Lavender
import com.careerpathexplorer.ui.theme.PillShape
import com.careerpathexplorer.ui.theme.Spacing

@Composable
fun HomeScreen(
    onStartQuiz: () -> Unit,
    onContinueQuiz: () -> Unit,
    onOpenResults: () -> Unit,
    onOpenCareer: (String) -> Unit,
    onBrowseCareers: () -> Unit,
    onCompare: () -> Unit,
    onOpenFavourites: () -> Unit,
    onOpenChat: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val greeting = if (state.firstName.isBlank()) "Hello!" else "Hello, ${state.firstName}!"

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        GradientHeader(title = greeting, subtitle = "Let's find a career path that fits you.")

        Column(
            modifier = Modifier.padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.xl),
        ) {
            if (state.hasQuizInProgress) {
                ContinueQuizCard(state.quizAnsweredSoFar, onContinueQuiz)
            }
            if (!state.hasResults) {
                if (!state.hasQuizInProgress) QuizPromptCard(onStartQuiz)
            } else {
                ResultsSummaryCard(state, onOpenCareer, onOpenResults)
                if (!state.hasQuizInProgress) SecondaryButton("Retake the quiz", onClick = onStartQuiz)
            }

            Text("Explore", style = MaterialTheme.typography.titleMedium)
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    ShortcutCard(Icons.Filled.Explore, "Browse careers", "All careers and details", MaterialTheme.colorScheme.secondaryContainer, onBrowseCareers, Modifier.weight(1f))
                    ShortcutCard(Icons.Filled.SwapHoriz, "Compare", "Two careers side by side", Lavender, onCompare, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    ShortcutCard(Icons.Filled.Favorite, "Favourites", "${state.favouriteCount} saved", MaterialTheme.colorScheme.tertiaryContainer, onOpenFavourites, Modifier.weight(1f))
                    ShortcutCard(Icons.Filled.Forum, "Ask the assistant", "Questions about careers", MaterialTheme.colorScheme.secondaryContainer, onOpenChat, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun QuizPromptCard(onStartQuiz: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(BrandGradients.Bold)
            .padding(Spacing.xl),
    ) {
        Text("Discover careers that fit you", style = MaterialTheme.typography.titleLarge, color = Color.White)
        Spacer(Modifier.height(Spacing.sm))
        Text(
            "20 questions, about 5 minutes. You'll get careers ranked by how well they match your interests and strengths.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White,
        )
        Spacer(Modifier.height(Spacing.lg))
        Button(
            onClick = onStartQuiz,
            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = MaterialTheme.colorScheme.primary),
            shape = PillShape,
        ) { Text("Take the quiz", style = MaterialTheme.typography.labelLarge) }
    }
}

@Composable
private fun ContinueQuizCard(answered: Int, onContinue: () -> Unit) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text("You have a quiz in progress", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(
                "$answered questions answered so far. Pick up where you left off.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            PrimaryButton("Continue the quiz", onClick = onContinue)
        }
    }
}

@Composable
private fun ResultsSummaryCard(state: HomeUiState, onOpenCareer: (String) -> Unit, onOpenResults: () -> Unit) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Text("Your top matches", style = MaterialTheme.typography.titleMedium)
            state.topMatches.forEach { match ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .clickable { onOpenCareer(match.career.id) }
                        .padding(vertical = Spacing.xs),
                ) {
                    MatchRing(percent = match.percent, size = 44.dp, strokeWidth = 4.dp)
                    Spacer(Modifier.size(Spacing.md))
                    Column(Modifier.weight(1f)) {
                        Text(match.career.title, style = MaterialTheme.typography.titleSmall)
                        Text(match.career.category, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (state.strengths.isNotEmpty()) {
                Text("Your strongest areas", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                ChipGroup(state.strengths.map { it.label }, pink = true)
            }
            PrimaryButton("See all results", onClick = onOpenResults)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShortcutCard(icon: ImageVector, title: String, subtitle: String, container: Color, onClick: () -> Unit, modifier: Modifier) {
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = container),
        modifier = modifier.height(116.dp),
    ) {
        Column(Modifier.padding(Spacing.lg)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.weight(1f))
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
