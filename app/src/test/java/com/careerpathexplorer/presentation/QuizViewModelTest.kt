package com.careerpathexplorer.presentation

import androidx.lifecycle.SavedStateHandle
import com.careerpathexplorer.data.local.QuizProgress
import com.careerpathexplorer.presentation.quiz.QuizViewModel
import com.careerpathexplorer.testing.FakeAuthRepository
import com.careerpathexplorer.testing.FakeCareerRepository
import com.careerpathexplorer.testing.FakeQuizProgressStore
import com.careerpathexplorer.testing.FakeQuizRepository
import com.careerpathexplorer.testing.FakeResultsRepository
import com.careerpathexplorer.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Quiz answer processing: selection, navigation, validation, submission and saved progress. */
@OptIn(ExperimentalCoroutinesApi::class)
class QuizViewModelTest {

    @get:Rule val mainRule = MainDispatcherRule()

    private val results = FakeResultsRepository()
    private val progress = FakeQuizProgressStore()

    private fun viewModel() = QuizViewModel(
        quizRepository = FakeQuizRepository(),
        careerRepository = FakeCareerRepository(),
        resultsRepository = results,
        savedStateHandle = SavedStateHandle(),
        compute = mainRule.dispatcher,
        auth = FakeAuthRepository(),
        progressStore = progress,
    )

    @Test
    fun loadsQuestionsAndStartsAtTheFirst() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        val s = vm.state.value
        assertFalse(s.isLoading)
        assertEquals(4, s.questions.size)
        assertEquals(0, s.index)
        assertTrue(s.isFirst)
    }

    @Test
    fun nextWithoutAnAnswerShowsAnErrorAndStays() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.next()
        assertEquals(0, vm.state.value.index)
        assertNotNull(vm.state.value.validationError)
    }

    @Test
    fun answeringMovesForwardAndBackKeepsTheAnswer() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.select("q1a")
        assertNull(vm.state.value.validationError)
        vm.next()
        assertEquals(1, vm.state.value.index)
        vm.back()
        assertEquals(0, vm.state.value.index)
        assertEquals("q1a", vm.state.value.selectedOptionId)
    }

    @Test
    fun changingAnAnswerReplacesIt() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.select("q1a")
        vm.select("q1b")
        assertEquals(mapOf("q1" to "q1b"), vm.state.value.answers)
    }

    @Test
    fun finishingCalculatesSavesResultAndClearsProgress() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        listOf("q1a", "q2a", "q3a", "q4a").forEach { option ->
            vm.select(option)
            vm.next()
        }
        advanceUntilIdle()
        assertTrue(vm.state.value.finished)
        val result = results.latestResult.value
        assertNotNull(result)
        assertEquals("dev", result!!.matches.first().career.id)
        assertEquals(4, result.answeredCount)
        assertTrue(progress.saved.value.isEmpty())
    }

    @Test
    fun progressIsSavedAndRestoredInANewSession() = runTest {
        val first = viewModel()
        advanceUntilIdle()
        first.select("q1b")
        first.next()
        first.select("q2b")
        advanceUntilIdle()
        assertEquals(QuizProgress(mapOf("q1" to "q1b", "q2" to "q2b"), 1), progress.saved.value["alice"])

        val second = viewModel() // e.g. after the app was closed and reopened
        advanceUntilIdle()
        assertEquals(1, second.state.value.index)
        assertEquals(mapOf("q1" to "q1b", "q2" to "q2b"), second.state.value.answers)
    }

    @Test
    fun restoredAnswersThatNoLongerExistAreDropped() = runTest {
        progress.save("alice", QuizProgress(mapOf("q1" to "q1a", "q9" to "q9a", "q2" to "missing"), 7))
        val vm = viewModel()
        advanceUntilIdle()
        assertEquals(mapOf("q1" to "q1a"), vm.state.value.answers)
        assertEquals(3, vm.state.value.index) // clamped to the last question
    }
}
