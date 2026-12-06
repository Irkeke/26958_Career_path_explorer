package com.careerpathexplorer.presentation.careers

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Stairs
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.careerpathexplorer.domain.models.Career
import com.careerpathexplorer.domain.models.CareerMatch
import com.careerpathexplorer.domain.models.EducationRoute
import com.careerpathexplorer.ui.components.AppTopBar
import com.careerpathexplorer.ui.components.BulletList
import com.careerpathexplorer.ui.components.ChipGroup
import com.careerpathexplorer.ui.components.ErrorState
import com.careerpathexplorer.ui.components.FavouriteButton
import com.careerpathexplorer.ui.components.InfoChip
import com.careerpathexplorer.ui.components.LoadingState
import com.careerpathexplorer.ui.components.MatchRing
import com.careerpathexplorer.ui.components.PrimaryButton
import com.careerpathexplorer.ui.components.SectionCard
import com.careerpathexplorer.ui.components.VerificationBadge
import com.careerpathexplorer.ui.theme.BrandGradients
import com.careerpathexplorer.ui.theme.PurpleDeep
import com.careerpathexplorer.ui.theme.Spacing

@Composable
fun CareerDetailsScreen(
    onBack: () -> Unit,
    onCompare: (String) -> Unit,
    onStartQuiz: () -> Unit,
    viewModel: CareerDetailsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.message) {
        state.message?.let { snackbar.showSnackbar(it); viewModel.messageShown() }
    }

    Scaffold(
        topBar = {
            AppTopBar(title = state.career?.title ?: "Career", onBack = onBack, actions = {
                if (state.career != null) FavouriteButton(state.isFavourite, viewModel::toggleFavourite)
            })
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val career = state.career
        when {
            state.isLoading -> LoadingState(modifier = Modifier.padding(padding))
            state.error != null || career == null ->
                ErrorState(state.error ?: "This career could not be found.", onRetry = viewModel::load, modifier = Modifier.padding(padding))
            else -> CareerDetailsContent(
                career = career,
                match = state.match,
                onCompare = { onCompare(career.id) },
                onStartQuiz = onStartQuiz,
                modifier = Modifier.padding(padding),
            )
        }
    }
}

@Composable
private fun CareerDetailsContent(
    career: Career,
    match: CareerMatch?,
    onCompare: () -> Unit,
    onStartQuiz: () -> Unit,
    modifier: Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.screenHorizontal)
            .padding(bottom = Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        // Hero
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .background(BrandGradients.Soft)
                .padding(Spacing.xl),
        ) {
            Column(Modifier.weight(1f)) {
                if (career.category.isNotBlank()) {
                    Text(career.category.uppercase(), style = MaterialTheme.typography.labelMedium, color = PurpleDeep)
                }
                Text(career.title, style = MaterialTheme.typography.headlineSmall, color = PurpleDeep)
                Spacer(Modifier.height(Spacing.xs))
                Text(career.overview, style = MaterialTheme.typography.bodyMedium, color = PurpleDeep)
            }
            if (match != null) {
                Spacer(Modifier.width(Spacing.md))
                MatchRing(match.percent, size = 68.dp, textColor = PurpleDeep)
            }
        }

        SectionCard("Why this matches you", Icons.Filled.AutoAwesome) {
            WhyItMatches(match, onStartQuiz)
        }
        SectionCard("About the profession", Icons.Filled.Description) {
            Text(career.description.ifBlank { "Description not available yet." }, style = MaterialTheme.typography.bodyMedium)
        }
        SectionCard("Main responsibilities", Icons.Filled.Checklist) { BulletList(career.responsibilities) }
        SectionCard("A day in the life", Icons.Filled.WbSunny) {
            Text(career.dayInLife.ifBlank { "Information not available yet." }, style = MaterialTheme.typography.bodyMedium)
        }
        SectionCard("Skills and strengths", Icons.Filled.Build) {
            if (career.skills.isEmpty()) BulletList(emptyList()) else ChipGroup(career.skills)
        }
        SectionCard("School subjects", Icons.Filled.MenuBook) {
            if (career.subjects.isEmpty()) BulletList(emptyList()) else ChipGroup(career.subjects, pink = true)
        }
        SectionCard("Where to study", Icons.Filled.School) { EducationRoutes(career.educationRoutes) }
        SectionCard("Courses and qualifications", Icons.Filled.WorkspacePremium) { BulletList(career.qualifications) }
        SectionCard("Career opportunities", Icons.Filled.Work) { BulletList(career.opportunities) }
        SectionCard("Career progression", Icons.Filled.Stairs) { BulletList(career.progression.mapIndexed { i, s -> "${i + 1}. $s" }) }

        PrimaryButton("Compare with another career", onClick = onCompare)
    }
}

@Composable
private fun WhyItMatches(match: CareerMatch?, onStartQuiz: () -> Unit) {
    if (match == null) {
        Text(
            "Take the quiz to see how well this career fits your interests and strengths.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(Spacing.md))
        PrimaryButton("Take the quiz", onClick = onStartQuiz)
        return
    }
    Text("${match.percent}% match with your answers.", style = MaterialTheme.typography.titleSmall)
    Spacer(Modifier.height(Spacing.sm))
    if (match.reasons.isEmpty()) {
        Text(
            "Your answers don't line up strongly with what this career needs. It may still interest you, so read on.",
            style = MaterialTheme.typography.bodyMedium,
        )
    } else {
        Text(
            "Your answers show strength in areas this career relies on:",
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(Spacing.sm))
        ChipGroup(match.reasons.map { it.label }, pink = true)
    }
}

@Composable
private fun EducationRoutes(routes: List<EducationRoute>) {
    if (routes.isEmpty()) {
        BulletList(emptyList(), emptyText = "Education routes have not been added yet.")
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        routes.forEachIndexed { index, route ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Row(verticalAlignment = Alignment.CenterVertically) {
                InfoChip(route.type.label)
                Spacer(Modifier.width(Spacing.sm))
                VerificationBadge(route.verified)
            }
            Text(route.institution, style = MaterialTheme.typography.titleSmall)
            Text(route.programme, style = MaterialTheme.typography.bodyMedium)
            if (route.notes.isNotBlank()) {
                Text(route.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
