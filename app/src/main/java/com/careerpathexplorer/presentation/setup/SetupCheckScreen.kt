package com.careerpathexplorer.presentation.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.careerpathexplorer.ui.theme.AppOutline
import com.careerpathexplorer.ui.theme.BabyBlue
import com.careerpathexplorer.ui.theme.BabyPink
import com.careerpathexplorer.ui.theme.BlueDeep
import com.careerpathexplorer.ui.theme.BrandGradients
import com.careerpathexplorer.ui.theme.CareerPathTheme
import com.careerpathexplorer.ui.theme.Lavender
import com.careerpathexplorer.ui.theme.PillShape
import com.careerpathexplorer.ui.theme.PinkDeep
import com.careerpathexplorer.ui.theme.Purple
import com.careerpathexplorer.ui.theme.PurpleDeep
import com.careerpathexplorer.ui.theme.Spacing
import com.careerpathexplorer.ui.theme.Success

@Composable
fun SetupCheckScreen(viewModel: SetupCheckViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SetupCheckContent(state = state, onRunChecks = viewModel::runChecks, onTestAssistant = viewModel::testAssistant)
}

@Composable
fun SetupCheckContent(state: SetupCheckUiState, onRunChecks: () -> Unit, onTestAssistant: () -> Unit = {}) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState()),
    ) {
        // Hero header using the soft brand gradient.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(BrandGradients.Soft)
                .statusBarsPadding()
                .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.xxl),
        ) {
            Column {
                Text(
                    text = "Career Path Explorer",
                    style = MaterialTheme.typography.headlineMedium,
                    color = PurpleDeep,
                )
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = "App diagnostics, version ${state.versionName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PurpleDeep,
                )
            }
        }

        Column(
            modifier = Modifier
                .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.xl)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(Spacing.xl),
        ) {
            SectionTitle("Build checks")
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.medium,
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    StatusRow(
                        ok = true,
                        label = "Compose, Navigation and theme",
                        detail = "This screen rendered",
                    )
                    StatusRow(
                        ok = state.hiltInjectionWorks,
                        label = "Dependency injection (Hilt)",
                        detail = if (state.hiltInjectionWorks) "ViewModel and FirebaseStatus injected" else "Not injected",
                    )
                    StatusRow(
                        ok = state.firebaseConfigured,
                        label = "Firebase",
                        detail = if (state.firebaseConfigured) {
                            "Connected to project ${state.firebaseProjectId ?: "(unknown id)"}"
                        } else {
                            "Not configured yet. Add app/google-services.json (see docs/SETUP.md) and rebuild."
                        },
                    )
                    StatusRow(
                        ok = state.signedInEmail != null,
                        label = "Signed in",
                        detail = state.signedInEmail ?: "Not signed in",
                    )
                    StatusRow(
                        ok = state.careersFromFirestore,
                        label = "Career data",
                        detail = (state.careersSummary ?: "Loading...") +
                            if (state.careersSummary != null && !state.careersFromFirestore) ". Run the Seed Firestore workflow to load it into the cloud." else "",
                    )
                    StatusRow(
                        ok = state.questionsSummary != null,
                        label = "Quiz questions",
                        detail = state.questionsSummary ?: "Loading...",
                    )
                    StatusRow(
                        ok = state.appCheckOk == true,
                        label = "App Check (${state.appCheckProvider})",
                        detail = state.appCheckDetail,
                    )
                    if (state.debugToken != null) {
                        SelectionContainer {
                            Text(
                                text = "Debug token in use" + (if (state.debugTokenBuiltIn) " (built in from CI)" else " (generated on this device)") + ":\n" + state.debugToken,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    StatusRow(
                        ok = state.aiOk == true,
                        label = "AI assistant",
                        detail = state.aiDetail,
                    )
                    Text(
                        text = "Checks run: ${state.checksRun}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Button(
                onClick = onRunChecks,
                shape = PillShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(Spacing.buttonHeight),
            ) {
                Text("Run checks again", style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = onTestAssistant,
                enabled = !state.aiTesting,
                shape = PillShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(Spacing.buttonHeight),
            ) {
                Text(if (state.aiTesting) "Testing..." else "Test the assistant", style = MaterialTheme.typography.labelLarge)
            }

            SectionTitle("Brand palette")
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Swatch(Purple, "Purple", Modifier.weight(1f))
                Swatch(PurpleDeep, "Deep", Modifier.weight(1f))
                Swatch(Lavender, "Lavender", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Swatch(BabyBlue, "Baby blue", Modifier.weight(1f))
                Swatch(BlueDeep, "Blue deep", Modifier.weight(1f))
                Swatch(BabyPink, "Baby pink", Modifier.weight(1f))
                Swatch(PinkDeep, "Pink deep", Modifier.weight(1f))
            }

            SectionTitle("Typography")
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text("92%", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
                Text("Headline medium", style = MaterialTheme.typography.headlineMedium)
                Text("Title large: Software Developer", style = MaterialTheme.typography.titleLarge)
                Text("Title medium: quiz question text", style = MaterialTheme.typography.titleMedium)
                Text("Body large: answer option text", style = MaterialTheme.typography.bodyLarge)
                Text("Body medium: descriptions and paragraphs", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Body small: captions and disclaimers",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text(
                text = "Diagnostics: confirms the build, dependency injection and Firebase connection.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text = text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
}

@Composable
private fun StatusRow(ok: Boolean, label: String, detail: String) {
    Row(verticalAlignment = Alignment.Top) {
        val (icon: ImageVector, tint: Color) =
            if (ok) Icons.Filled.CheckCircle to Success else Icons.Filled.Info to PinkDeep
        Icon(imageVector = icon, contentDescription = if (ok) "OK" else "Needs attention", tint = tint)
        Spacer(Modifier.size(Spacing.md))
        Column {
            Text(label, style = MaterialTheme.typography.titleSmall)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Swatch(color: Color, name: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(Spacing.xxxl)
                .background(color, MaterialTheme.shapes.small)
                .border(1.dp, AppOutline, MaterialTheme.shapes.small),
        )
        Spacer(Modifier.height(Spacing.xs))
        Text(name, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
    }
}

@Preview(showBackground = true, heightDp = 1400)
@Composable
private fun SetupCheckPreview() {
    CareerPathTheme {
        SetupCheckContent(
            state = SetupCheckUiState(hiltInjectionWorks = true, firebaseConfigured = false, versionName = "0.2.0", checksRun = 1),
            onRunChecks = {},
        )
    }
}
