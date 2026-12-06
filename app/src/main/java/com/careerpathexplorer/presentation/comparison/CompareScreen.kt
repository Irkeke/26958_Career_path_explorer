package com.careerpathexplorer.presentation.comparison

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.careerpathexplorer.domain.models.Career
import com.careerpathexplorer.domain.models.RouteType
import com.careerpathexplorer.ui.components.AppTopBar
import com.careerpathexplorer.ui.components.ErrorState
import com.careerpathexplorer.ui.components.LoadingState
import com.careerpathexplorer.ui.components.MatchRing
import com.careerpathexplorer.ui.theme.Spacing

@Composable
fun CompareScreen(onBack: () -> Unit, onOpenCareer: (String) -> Unit, viewModel: CompareViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            AppTopBar("Compare careers", onBack = onBack, actions = {
                if (state.careerA != null && state.careerB != null) {
                    IconButton(onClick = viewModel::swap) { Icon(Icons.Filled.SwapHoriz, contentDescription = "Swap careers") }
                }
            })
        },
    ) { padding ->
        when {
            state.isLoading -> LoadingState(modifier = Modifier.padding(padding))
            state.error != null -> ErrorState(state.error!!, onRetry = viewModel::load, modifier = Modifier.padding(padding))
            else -> Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Spacing.screenHorizontal)
                    .padding(bottom = Spacing.xl),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md), modifier = Modifier.height(IntrinsicSize.Min)) {
                    SlotCard(state.careerA, state.careerA?.let { state.matches[it.id]?.percent }, { viewModel.openPicker(Slot.A) }, Modifier.weight(1f))
                    SlotCard(state.careerB, state.careerB?.let { state.matches[it.id]?.percent }, { viewModel.openPicker(Slot.B) }, Modifier.weight(1f))
                }
                val a = state.careerA
                val b = state.careerB
                if (!state.canCompare || a == null || b == null) {
                    Text(
                        "Choose two different careers to see them side by side. Tap a card to change it.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    if (state.matches.isEmpty()) {
                        Text(
                            "Take the quiz to add your personal match scores to this comparison.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    CompareRow("Overview", a.overview, b.overview)
                    CompareRow("Description", a.description, b.description)
                    CompareRow("Required skills", a.skills.bullets(), b.skills.bullets())
                    CompareRow("School subjects", a.subjects.bullets(), b.subjects.bullets())
                    CompareRow("Qualifications", a.qualifications.bullets(), b.qualifications.bullets())
                    CompareRow("University routes", a.routes(RouteType.UNIVERSITY), b.routes(RouteType.UNIVERSITY))
                    CompareRow("TVET routes", a.routes(RouteType.TVET), b.routes(RouteType.TVET))
                    CompareRow("Daily responsibilities", a.responsibilities.bullets(), b.responsibilities.bullets())
                    CompareRow("Opportunities", a.opportunities.bullets(), b.opportunities.bullets())
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        TextButton(onClick = { onOpenCareer(a.id) }, modifier = Modifier.weight(1f)) { Text("Open ${a.title}", textAlign = TextAlign.Center) }
                        TextButton(onClick = { onOpenCareer(b.id) }, modifier = Modifier.weight(1f)) { Text("Open ${b.title}", textAlign = TextAlign.Center) }
                    }
                }
            }
        }
    }

    state.pickingSlot?.let { slot ->
        val otherId = if (slot == Slot.A) state.careerBId else state.careerAId
        AlertDialog(
            onDismissRequest = viewModel::closePicker,
            title = { Text(if (slot == Slot.A) "Choose the first career" else "Choose the second career") },
            text = {
                Column {
                    state.selectionError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(Spacing.sm))
                    }
                    LazyColumn(Modifier.heightIn(max = 420.dp)) {
                        items(state.careers, key = { it.id }) { career ->
                            val isOther = career.id == otherId
                            Text(
                                text = if (isOther) "${career.title} (already selected)" else career.title,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (isOther) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.pick(career.id) }
                                    .padding(vertical = Spacing.md),
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = viewModel::closePicker) { Text("Cancel") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SlotCard(career: Career?, percent: Int?, onClick: () -> Unit, modifier: Modifier) {
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (career == null) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.fillMaxHeight(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().padding(Spacing.md),
        ) {
            if (career == null) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Choose a career", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            } else {
                if (percent != null) {
                    MatchRing(percent, size = 52.dp, strokeWidth = 5.dp)
                    Spacer(Modifier.height(Spacing.sm))
                }
                Text(career.title, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
                Text("Tap to change", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** One comparison topic: a heading, then the two careers side by side. */
@Composable
private fun CompareRow(label: String, left: String, right: String) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(Modifier.padding(Spacing.md)) {
            Text(label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(Spacing.sm))
            Row(Modifier.height(IntrinsicSize.Min)) {
                Text(left.ifBlank { "Not available" }, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                VerticalDivider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(horizontal = Spacing.sm))
                Text(right.ifBlank { "Not available" }, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            }
        }
    }
}

private fun List<String>.bullets(): String = joinToString("\n") { "• $it" }

private fun Career.routes(type: RouteType): String =
    educationRoutes.filter { it.type == type }.joinToString("\n") { route ->
        "• ${route.institution}: ${route.programme}" + if (route.verified) "" else " (needs verification)"
    }
