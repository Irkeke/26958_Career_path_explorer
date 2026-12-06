package com.careerpathexplorer.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.careerpathexplorer.presentation.authentication.ForgotPasswordScreen
import com.careerpathexplorer.presentation.authentication.LoginScreen
import com.careerpathexplorer.presentation.authentication.OnboardingScreen
import com.careerpathexplorer.presentation.authentication.RegisterScreen
import com.careerpathexplorer.presentation.authentication.SplashScreen
import com.careerpathexplorer.presentation.careers.CareerDetailsScreen
import com.careerpathexplorer.presentation.careers.CareersScreen
import com.careerpathexplorer.presentation.careers.FavouritesScreen
import com.careerpathexplorer.presentation.careers.ResultsScreen
import com.careerpathexplorer.presentation.chat.ChatScreen
import com.careerpathexplorer.presentation.comparison.CompareScreen
import com.careerpathexplorer.presentation.home.HomeScreen
import com.careerpathexplorer.presentation.profile.ProfileScreen
import com.careerpathexplorer.presentation.quiz.QuizIntroScreen
import com.careerpathexplorer.presentation.quiz.QuizScreen
import com.careerpathexplorer.presentation.setup.SetupCheckScreen
import com.careerpathexplorer.ui.components.OfflineBanner

/** Switch tabs without piling up copies, and restore each tab's scroll state. */
private fun NavHostController.navigateToTab(route: String) = navigate(route) {
    popUpTo(Routes.HOME) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

/** Used after sign-in and sign-out so Back cannot return to the previous session. */
private fun NavHostController.navigateClearingStack(route: String) = navigate(route) {
    popUpTo(graph.id) { inclusive = true }
    launchSingleTop = true
}

@Composable
fun AppNavHost(
    navController: NavHostController = rememberNavController(),
    appViewModel: AppViewModel = hiltViewModel(),
) {
    val isOnline by appViewModel.isOnline.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = TopLevelTabs.any { it.route == currentRoute }
    val openCareer: (String) -> Unit = { id -> navController.navigate(Routes.careerDetails(id)) }
    val goBack: () -> Unit = { navController.popBackStack() }

    Scaffold(
        bottomBar = {
            Column {
                if (!isOnline) {
                    OfflineBanner(if (showBottomBar) Modifier else Modifier.navigationBarsPadding())
                }
                if (showBottomBar) AppBottomBar(currentRoute) { navController.navigateToTab(it) }
            }
        },
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.SPLASH,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        ) {
            // Entry and authentication
            composable(Routes.SPLASH) {
                SplashScreen(onNavigate = { route ->
                    navController.navigate(route) { popUpTo(Routes.SPLASH) { inclusive = true } }
                })
            }
            composable(Routes.ONBOARDING) {
                OnboardingScreen(onFinished = {
                    navController.navigate(Routes.LOGIN) { popUpTo(Routes.ONBOARDING) { inclusive = true } }
                })
            }
            composable(Routes.LOGIN) {
                LoginScreen(
                    onLoggedIn = { navController.navigateClearingStack(Routes.HOME) },
                    onRegister = { navController.navigate(Routes.REGISTER) },
                    onForgotPassword = { navController.navigate(Routes.FORGOT_PASSWORD) },
                )
            }
            composable(Routes.REGISTER) {
                RegisterScreen(onRegistered = { navController.navigateClearingStack(Routes.HOME) }, onBack = goBack)
            }
            composable(Routes.FORGOT_PASSWORD) { ForgotPasswordScreen(onBack = goBack) }

            // Bottom-bar tabs
            composable(Routes.HOME) {
                HomeScreen(
                    onStartQuiz = { navController.navigate(Routes.QUIZ_INTRO) },
                    onContinueQuiz = { navController.navigate(Routes.QUIZ) },
                    onOpenResults = { navController.navigate(Routes.RESULTS) },
                    onOpenCareer = openCareer,
                    onBrowseCareers = { navController.navigateToTab(Routes.CAREERS) },
                    onCompare = { navController.navigate(Routes.compare()) },
                    onOpenFavourites = { navController.navigateToTab(Routes.FAVOURITES) },
                    onOpenChat = { navController.navigateToTab(Routes.CHAT) },
                )
            }
            composable(Routes.CAREERS) { CareersScreen(onOpenCareer = openCareer) }
            composable(Routes.FAVOURITES) {
                FavouritesScreen(onOpenCareer = openCareer, onBrowse = { navController.navigateToTab(Routes.CAREERS) })
            }
            composable(Routes.CHAT) { ChatScreen() }
            composable(Routes.PROFILE) {
                ProfileScreen(
                    onRetakeQuiz = { navController.navigate(Routes.QUIZ_INTRO) },
                    onViewResults = { navController.navigate(Routes.RESULTS) },
                    onOpenDiagnostics = { navController.navigate(Routes.DIAGNOSTICS) },
                    onSignedOut = { navController.navigateClearingStack(Routes.LOGIN) },
                )
            }

            // Quiz flow
            composable(Routes.QUIZ_INTRO) {
                QuizIntroScreen(
                    onStart = { navController.navigate(Routes.QUIZ) { popUpTo(Routes.QUIZ_INTRO) { inclusive = true } } },
                    onBack = goBack,
                )
            }
            composable(Routes.QUIZ) {
                QuizScreen(
                    // Replace the quiz with results so Back goes home, not into a finished quiz.
                    onFinished = { navController.navigate(Routes.RESULTS) { popUpTo(Routes.QUIZ) { inclusive = true } } },
                    onExit = goBack,
                )
            }
            composable(Routes.RESULTS) {
                ResultsScreen(
                    onOpenCareer = openCareer,
                    onStartQuiz = { navController.navigate(Routes.QUIZ_INTRO) },
                    onBack = goBack,
                )
            }

            // Details and comparison
            composable(
                route = Routes.CAREER_DETAILS,
                arguments = listOf(navArgument(Routes.ARG_CAREER_ID) { type = NavType.StringType }),
            ) {
                CareerDetailsScreen(
                    onBack = goBack,
                    onCompare = { id -> navController.navigate(Routes.compare(careerA = id)) },
                    onStartQuiz = { navController.navigate(Routes.QUIZ_INTRO) },
                )
            }
            composable(
                route = Routes.COMPARE,
                arguments = listOf(
                    navArgument(Routes.ARG_CAREER_A) { type = NavType.StringType; nullable = true; defaultValue = null },
                    navArgument(Routes.ARG_CAREER_B) { type = NavType.StringType; nullable = true; defaultValue = null },
                ),
            ) {
                CompareScreen(onBack = goBack, onOpenCareer = openCareer)
            }

            composable(Routes.DIAGNOSTICS) { SetupCheckScreen() }
        }
    }
}
