package com.careerpathexplorer.ui

import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.careerpathexplorer.MainActivity
import com.careerpathexplorer.fakes.FakeAssistantService
import com.careerpathexplorer.fakes.FakeAuthRepository
import com.careerpathexplorer.fakes.FakeNetworkMonitor
import com.careerpathexplorer.navigation.Routes
import com.careerpathexplorer.ui.components.TestTags
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import javax.inject.Inject
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * End-to-end UI tests on a real Android emulator, using fake repositories (TestRepositoryModule)
 * so results are repeatable and no real accounts or data are touched.
 * Each test saves screenshots as evidence (see Screenshots).
 */
@OptIn(ExperimentalTestApi::class)
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class AppFlowTest {

    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)
    @get:Rule(order = 1) val compose = createEmptyComposeRule()

    @Inject lateinit var auth: FakeAuthRepository
    @Inject lateinit var network: FakeNetworkMonitor

    private var scenario: ActivityScenario<MainActivity>? = null

    @Before
    fun setUp() {
        hilt.inject()
    }

    @After
    fun tearDown() {
        scenario?.close()
    }

    private fun launch() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
    }

    /**
     * Scrolls the element into view first, like a user would, then taps it.
     * performClick alone does not scroll, so a button below the fold receives no tap.
     * Elements that are not inside a scrolling container are tapped directly.
     */
    private fun SemanticsNodeInteraction.tap() {
        runCatching { performScrollTo() }
        compose.waitForIdle()
        performClick()
    }

    /**
     * Same as the system Back gesture, sent straight to the app. Espresso.pressBack() first waits
     * for the window to have focus, which a slow CI emulator sometimes does not give in time.
     */
    private fun goBack() {
        compose.waitForIdle()
        scenario!!.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    /** CI emulators are slow, so waits are generous. A timeout names the step and saves a screenshot. */
    private fun waitUntilFound(description: String, timeoutMs: Long = 30_000, found: () -> Boolean) {
        try {
            compose.waitUntil(timeoutMs) { found() }
        } catch (e: ComposeTimeoutException) {
            Screenshots.capture(compose, "FAILED_" + description.replace(Regex("[^A-Za-z0-9]+"), "_").take(60))
            throw AssertionError("Timed out after ${timeoutMs / 1000}s waiting for: $description", e)
        }
    }

    private fun waitForText(text: String, substring: Boolean = false, timeoutMs: Long = 30_000) =
        waitUntilFound("text '$text'", timeoutMs) {
            compose.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()
        }

    private fun waitForDescription(description: String, timeoutMs: Long = 30_000) =
        waitUntilFound("icon '$description'", timeoutMs) {
            compose.onAllNodesWithContentDescription(description).fetchSemanticsNodes().isNotEmpty()
        }

    // ------------------------------------------------------------------ authentication

    @Test
    fun loginValidatesInputThenSignsIn() {
        auth.signOut()
        launch()
        // First run shows onboarding; later runs on the same emulator go straight to login.
        compose.waitUntil(15_000) {
            compose.onAllNodesWithText("Skip").fetchSemanticsNodes().isNotEmpty() ||
                compose.onAllNodesWithText("Welcome back").fetchSemanticsNodes().isNotEmpty()
        }
        if (compose.onAllNodesWithText("Skip").fetchSemanticsNodes().isNotEmpty()) {
            Screenshots.capture(compose, "01_onboarding")
            compose.onNodeWithText("Skip").tap()
        }
        waitForText("Welcome back")

        compose.onNodeWithText("Sign in").tap()
        waitForText("Email is required")
        waitForText("Password is required")
        Screenshots.capture(compose, "02_login_validation")

        compose.onNodeWithText("Email").also { runCatching { it.performScrollTo() } }.performTextInput("alice@example.com")
        compose.onNodeWithText("Password").also { runCatching { it.performScrollTo() } }.performTextInput("career2026")
        compose.onNodeWithText("Sign in").tap()
        waitForText("Hello, Alice!")
        Screenshots.capture(compose, "03_home_signed_in")
    }

    // ------------------------------------------------------------------ quiz, results, details, favourites

    @Test
    fun completingTheQuizShowsRankedResultsAndCareerCanBeSaved() {
        launch()
        waitForText("Hello, Alice!")
        compose.onNodeWithText("Take the quiz").tap()

        waitForText("Start the quiz")
        Screenshots.capture(compose, "04_quiz_intro")
        compose.onNodeWithText("Start the quiz").tap()

        // Required answers: Next without choosing shows an error and stays on question 1.
        waitForText("Question 1 of 20")
        compose.onNodeWithText("Next").tap()
        waitForText("Please choose an answer to continue.")
        Screenshots.capture(compose, "05_quiz_validation")

        for (number in 1..20) {
            waitForText("Question $number of 20")
            compose.onAllNodesWithTag(TestTags.ANSWER_OPTION)[0].tap()
            if (number == 10) Screenshots.capture(compose, "06_quiz_question")
            compose.onNodeWithText(if (number == 20) "See my results" else "Next").tap()
        }

        waitForText("Your best match")
        Screenshots.capture(compose, "07_results")
        compose.onNodeWithText("Your strongest areas").assertExists()

        compose.onNodeWithText("#1").tap()
        waitForText("Why this matches you")
        Screenshots.capture(compose, "08_career_details")

        compose.waitForIdle() // let the screen transition finish so only this screen's heart exists
        waitForDescription("Save to favourites")
        compose.onAllNodesWithContentDescription("Save to favourites")[0].tap()
        // The heart's state is the reliable signal; the confirmation snackbar only shows for a few seconds.
        waitForDescription("Remove from favourites")

        goBack() // details -> results
        waitForText("Your best match")
        goBack() // results -> home
        waitForText("Your top matches")
        Screenshots.capture(compose, "09_home_with_results")

        compose.onNodeWithTag(TestTags.tab(Routes.FAVOURITES)).tap()
        waitForText("1 saved")
        Screenshots.capture(compose, "10_favourites")
    }

    // ------------------------------------------------------------------ comparison

    @Test
    fun comparisonRejectsTheSameCareerTwice() {
        launch()
        waitForText("Hello, Alice!")
        compose.onNodeWithText("Compare").tap()

        waitForText("Choose a career")
        compose.onAllNodesWithText("Choose a career")[0].tap()
        waitForText("Choose the first career")
        compose.onNodeWithText("Software Developer").tap()

        waitForText("Choose a career")
        compose.onNodeWithText("Choose a career").tap()
        waitForText("Software Developer (already selected)")
        compose.onNodeWithText("Software Developer (already selected)").tap()
        waitForText("Choose two different careers")
        Screenshots.capture(compose, "11_compare_same_career_blocked")

        compose.onNodeWithText("Data Analyst").tap()
        waitForText("Required skills")
        waitForText("School subjects")
        Screenshots.capture(compose, "12_compare_side_by_side")
    }

    // ------------------------------------------------------------------ AI assistant

    @Test
    fun assistantAnswersASuggestedQuestion() {
        launch()
        waitForText("Hello, Alice!")
        compose.onNodeWithTag(TestTags.tab(Routes.CHAT)).tap()

        waitForText("Use my quiz results")
        compose.onNodeWithText("What does a software developer do?").tap()
        compose.waitUntil(15_000) {
            compose.onAllNodes(hasText(FakeAssistantService.FAKE_ANSWER)).fetchSemanticsNodes().isNotEmpty()
        }
        Screenshots.capture(compose, "13_assistant_answer")
    }

    // ------------------------------------------------------------------ offline handling

    @Test
    fun offlineBannerAppearsAndDisappears() {
        launch()
        waitForText("Hello, Alice!")
        network.online.value = false
        waitForText("You're offline.", substring = true)
        Screenshots.capture(compose, "14_offline_banner")
        network.online.value = true
        compose.waitUntil(15_000) {
            compose.onAllNodesWithText("You're offline.", substring = true).fetchSemanticsNodes().isEmpty()
        }
    }
}
