package com.careerpathexplorer.presentation

import com.careerpathexplorer.domain.assistant.ChatRole
import com.careerpathexplorer.domain.scoring.ScoringEngine
import com.careerpathexplorer.presentation.chat.ChatViewModel
import com.careerpathexplorer.testing.FakeAssistantService
import com.careerpathexplorer.testing.FakeAssistantSettings
import com.careerpathexplorer.testing.FakeCareerRepository
import com.careerpathexplorer.testing.FakeChatRepository
import com.careerpathexplorer.testing.FakeNetworkMonitor
import com.careerpathexplorer.testing.FakeResultsRepository
import com.careerpathexplorer.testing.MainDispatcherRule
import com.careerpathexplorer.testing.TestData
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** AI chat requests: grounding, consent, validation, offline handling and retry. */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelTest {

    @get:Rule val mainRule = MainDispatcherRule()

    private val chat = FakeChatRepository()
    private val assistant = FakeAssistantService()
    private val results = FakeResultsRepository()
    private val settings = FakeAssistantSettings()
    private val network = FakeNetworkMonitor()

    private fun viewModel() = ChatViewModel(chat, assistant, FakeCareerRepository(), results, settings, network)

    @Test
    fun sendingStoresTheQuestionAndTheAnswer() = runTest {
        val vm = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }
        vm.onInput("What does a nurse do?")
        vm.send()
        advanceUntilIdle()

        assertEquals(listOf(ChatRole.USER, ChatRole.ASSISTANT), chat.stored.value.map { it.role })
        assertEquals("A nurse cares for patients.", chat.stored.value.last().text)
        assertEquals("", vm.state.value.input)
        assertFalse(vm.state.value.isSending)
    }

    @Test
    fun everyRequestIsGroundedInTheAppsCareers() = runTest {
        val vm = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }
        vm.send("What does a developer do?")
        advanceUntilIdle()
        val instruction = assistant.calls.single().third
        assertTrue(instruction.contains("### Developer"))
        assertTrue(instruction.contains("### Nurse"))
        assertTrue(instruction.contains("Never invent institutions"))
    }

    @Test
    fun quizResultsAreSharedOnlyAfterTheStudentAllowsIt() = runTest {
        results.save(ScoringEngine.calculate(TestData.questions, TestData.questions.associate { it.id to "${it.id}a" }, TestData.careers, 0))
        val vm = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }

        vm.send("Why was this recommended?")
        advanceUntilIdle()
        assertTrue(assistant.calls.last().third.contains("STUDENT RESULTS: not shared"))

        vm.setShareResults(true)
        advanceUntilIdle()
        vm.send("Why was this recommended?")
        advanceUntilIdle()
        assertTrue(assistant.calls.last().third.contains("shared with the student's permission"))
    }

    @Test
    fun blankQuestionsAreNotSent() = runTest {
        val vm = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }
        vm.onInput("   ")
        vm.send()
        advanceUntilIdle()
        assertEquals("Type a question first.", vm.state.value.error)
        assertTrue(assistant.calls.isEmpty())
        assertTrue(chat.stored.value.isEmpty())
    }

    @Test
    fun offlineQuestionsAreNotSent() = runTest {
        network.online.value = false
        val vm = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }
        advanceUntilIdle()
        vm.send("What does a nurse do?")
        advanceUntilIdle()
        assertNotNull(vm.state.value.error)
        assertTrue(assistant.calls.isEmpty())
    }

    @Test
    fun aFailedAnswerShowsAnErrorAndRetryDoesNotDuplicateTheQuestion() = runTest {
        assistant.answer = Result.failure(IllegalStateException("The assistant is unavailable right now."))
        val vm = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }
        vm.send("What does a nurse do?")
        advanceUntilIdle()
        assertEquals("The assistant is unavailable right now.", vm.state.value.error)
        assertEquals("What does a nurse do?", vm.state.value.failedQuestion)
        assertEquals(1, chat.stored.value.size)

        assistant.answer = Result.success("Nurses care for patients.")
        vm.retry()
        advanceUntilIdle()
        assertNull(vm.state.value.error)
        assertEquals(listOf(ChatRole.USER, ChatRole.ASSISTANT), chat.stored.value.map { it.role })
        // The retried request must not contain the question twice.
        assertTrue(assistant.calls.last().first.none { it.text == "What does a nurse do?" })
    }

    @Test
    fun clearingNeedsConfirmation() = runTest {
        val vm = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }
        vm.send("Hello")
        advanceUntilIdle()
        vm.askToClear()
        advanceUntilIdle()
        assertTrue(vm.state.value.confirmClear)
        vm.clear()
        advanceUntilIdle()
        assertTrue(chat.stored.value.isEmpty())
        assertFalse(vm.state.value.confirmClear)
    }
}
