package com.careerpathexplorer.presentation.authentication

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.careerpathexplorer.ui.components.PrimaryButton
import com.careerpathexplorer.ui.components.TextLinkButton
import com.careerpathexplorer.ui.theme.BrandGradients
import com.careerpathexplorer.ui.theme.Lavender
import com.careerpathexplorer.ui.theme.Purple
import com.careerpathexplorer.ui.theme.PurpleDeep
import com.careerpathexplorer.ui.theme.Spacing
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(onNavigate: (String) -> Unit, viewModel: SplashViewModel = hiltViewModel()) {
    val destination by viewModel.destination.collectAsStateWithLifecycle()
    LaunchedEffect(destination) { destination?.let(onNavigate) }

    Column(
        modifier = Modifier.fillMaxSize().background(BrandGradients.Dreamy),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(104.dp).background(Purple, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, tint = Lavender, modifier = Modifier.size(56.dp))
        }
        Spacer(Modifier.height(Spacing.xl))
        Text("Career Path Explorer", style = MaterialTheme.typography.headlineMedium, color = PurpleDeep)
        Spacer(Modifier.height(Spacing.xs))
        Text("Find the path that fits you", style = MaterialTheme.typography.bodyLarge, color = PurpleDeep)
    }
}

private data class OnboardingPage(val icon: ImageVector, val title: String, val body: String)

private val pages = listOf(
    OnboardingPage(
        Icons.Filled.Psychology,
        "Discover your strengths",
        "Answer 20 quick questions about what you enjoy, how you solve problems and where you like to work.",
    ),
    OnboardingPage(
        Icons.Filled.Explore,
        "See careers that fit you",
        "Get careers ranked by how well they match your answers, with a clear explanation of why.",
    ),
    OnboardingPage(
        Icons.Filled.School,
        "Plan what to study",
        "Explore subjects, university and TVET routes, compare careers side by side and save your favourites.",
    ),
)

@Composable
fun OnboardingScreen(onFinished: () -> Unit, viewModel: OnboardingViewModel = hiltViewModel()) {
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val isLast = pagerState.currentPage == pages.lastIndex
    val finish = { viewModel.complete(onFinished) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BrandGradients.Dreamy)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.lg),
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Spacer(Modifier.weight(1f))
            if (!isLast) TextLinkButton("Skip", onClick = finish)
        }
        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { index ->
            val page = pages[index]
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier.size(180.dp).background(MaterialTheme.colorScheme.surface, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(page.icon, contentDescription = null, tint = Purple, modifier = Modifier.size(88.dp))
                }
                Spacer(Modifier.height(Spacing.xxl))
                Text(page.title, style = MaterialTheme.typography.headlineMedium, color = PurpleDeep, textAlign = TextAlign.Center)
                Spacer(Modifier.height(Spacing.md))
                Text(page.body, style = MaterialTheme.typography.bodyLarge, color = PurpleDeep, textAlign = TextAlign.Center)
            }
        }
        Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.lg)) {
            pages.indices.forEach { i ->
                Box(
                    modifier = Modifier
                        .padding(horizontal = Spacing.xs)
                        .size(width = if (i == pagerState.currentPage) 24.dp else 8.dp, height = 8.dp)
                        .background(if (i == pagerState.currentPage) Purple else MaterialTheme.colorScheme.surface, CircleShape),
                )
            }
        }
        PrimaryButton(
            text = if (isLast) "Get started" else "Next",
            onClick = {
                if (isLast) finish() else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
            },
        )
        Spacer(Modifier.width(Spacing.sm))
    }
}
