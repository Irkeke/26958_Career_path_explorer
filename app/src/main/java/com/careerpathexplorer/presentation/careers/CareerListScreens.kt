package com.careerpathexplorer.presentation.careers

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.careerpathexplorer.ui.components.AppTopBar
import com.careerpathexplorer.ui.components.CareerCard
import com.careerpathexplorer.ui.components.ChipGroup
import com.careerpathexplorer.ui.components.EmptyState
import com.careerpathexplorer.ui.components.ErrorState
import com.careerpathexplorer.ui.components.LoadingState
import com.careerpathexplorer.ui.components.MatchRing
import com.careerpathexplorer.ui.components.SecondaryButton
import com.careerpathexplorer.ui.theme.BrandGradients
import com.careerpathexplorer.ui.theme.Lavender
import com.careerpathexplorer.ui.theme.Spacing

/** Shows favourite errors (for example, Firestore rules not published) as a snackbar. */
@Composable
private fun MessageSnackbar(message: String?, host: SnackbarHostState, onShown: () -> Unit) {
    LaunchedEffect(message) {
        if (message != null) {
            host.showSnackbar(message)
            onShown()
        }
    }
}

@Composable
private fun ListScaffold(
    title: String,
    onBack: (() -> Unit)?,
    state: CareerListsUiState,
    viewModel: CareerListsViewModel,
    content: @Composable (PaddingValues) -> Unit,
) {
    val snackbar = remember { SnackbarHostState() }
    MessageSnackbar(state.message, snackbar, viewModel::messageShown)
    Scaffold(
        topBar = { AppTopBar(title = title, onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        when {
            state.isLoading -> LoadingState(modifier = Modifier.padding(padding))
            state.error != null -> ErrorState(state.error, onRetry = viewModel::load, modifier = Modifier.padding(padding))
            else -> content(padding)
        }
    }
}

// ---------------------------------------------------------------- Results

@Composable
fun ResultsScreen(
    onOpenCareer: (String) -> Unit,
    onStartQuiz: () -> Unit,
    onBack: () -> Unit,
    viewModel: CareerListsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ListScaffold("Your results", onBack, state, viewModel) { padding ->
        if (state.rankedMatches.isEmpty()) {
            EmptyState(
                icon = Icons.Filled.Psychology,
                title = "No results yet",
                message = "Take the interests and strengths quiz to see careers ranked for you.",
                actionLabel = "Take the quiz",
                onAction = onStartQuiz,
                modifier = Modifier.padding(padding),
            )
            return@ListScaffold
        }
        val top = state.rankedMatches.first()
        LazyColumn(
            contentPadding = PaddingValues(start = Spacing.screenHorizontal, end = Spacing.screenHorizontal, top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .background(BrandGradients.Bold)
                        .padding(Spacing.xl),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Your best match", style = MaterialTheme.typography.labelLarge, color = Lavender)
                        Text(top.career.title, style = MaterialTheme.typography.titleLarge, color = Color.White)
                        if (top.reasons.isNotEmpty()) {
                            Text(
                                "Because you scored high on " + top.reasons.joinToString(", ") { it.label.lowercase() },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                            )
                        }
                    }
                    Spacer(Modifier.width(Spacing.md))
                    MatchRing(top.percent, size = 72.dp, color = Color.White, trackColor = Color.White.copy(alpha = 0.25f), textColor = Color.White)
                }
            }
            if (state.strengths.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Text("Your strongest areas", style = MaterialTheme.typography.titleMedium)
                        ChipGroup(state.strengths.map { it.label }, pink = true)
                    }
                }
            }
            item {
                Text(
                    "Match percentages show how closely each career fits your answers (50% means no particular fit). They are guidance, not a prediction of success.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            itemsIndexed(state.rankedMatches, key = { _, m -> m.career.id }) { index, match ->
                CareerCard(
                    title = match.career.title,
                    category = match.career.category,
                    overview = match.career.overview,
                    rank = index + 1,
                    percent = match.percent,
                    reasons = match.reasons.map { it.label },
                    isFavourite = match.career.id in state.favouriteIds,
                    onToggleFavourite = { viewModel.toggleFavourite(match.career.id) },
                    onClick = { onOpenCareer(match.career.id) },
                )
            }
            item { SecondaryButton("Retake the quiz", onClick = onStartQuiz) }
        }
    }
}

// ---------------------------------------------------------------- Browse

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CareersScreen(onOpenCareer: (String) -> Unit, viewModel: CareerListsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ListScaffold("Explore careers", null, state, viewModel) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::onQuery,
                placeholder = { Text("Search careers or skills") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.screenHorizontal),
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = Spacing.screenHorizontal, vertical = Spacing.md),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                items(state.categories) { category ->
                    FilterChip(
                        selected = state.category == category,
                        onClick = { viewModel.onCategory(category) },
                        label = { Text(category) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    )
                }
            }
            val list = state.filteredCareers
            if (list.isEmpty()) {
                EmptyState(Icons.Filled.SearchOff, "No careers found", "Try a different word or clear the category filter.")
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = Spacing.screenHorizontal, end = Spacing.screenHorizontal, bottom = Spacing.xl),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    items(list, key = { it.id }) { career ->
                        val match = state.matches[career.id]
                        CareerCard(
                            title = career.title,
                            category = career.category,
                            overview = career.overview,
                            percent = match?.percent,
                            isFavourite = career.id in state.favouriteIds,
                            onToggleFavourite = { viewModel.toggleFavourite(career.id) },
                            onClick = { onOpenCareer(career.id) },
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Favourites

@Composable
fun FavouritesScreen(onOpenCareer: (String) -> Unit, onBrowse: () -> Unit, viewModel: CareerListsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ListScaffold("Favourites", null, state, viewModel) { padding ->
        val list = state.favouriteCareers
        if (list.isEmpty()) {
            EmptyState(
                icon = Icons.Filled.FavoriteBorder,
                title = "No favourites yet",
                message = "Tap the heart on any career to save it here. Favourites sync to your account.",
                actionLabel = "Browse careers",
                onAction = onBrowse,
                modifier = Modifier.padding(padding),
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = Spacing.screenHorizontal, end = Spacing.screenHorizontal, top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + Spacing.xl),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                item {
                    Text("${list.size} saved", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(Spacing.xs))
                }
                items(list, key = { it.id }) { career ->
                    CareerCard(
                        title = career.title,
                        category = career.category,
                        overview = career.overview,
                        percent = state.matches[career.id]?.percent,
                        isFavourite = true,
                        onToggleFavourite = { viewModel.toggleFavourite(career.id) },
                        onClick = { onOpenCareer(career.id) },
                    )
                }
            }
        }
    }
}
