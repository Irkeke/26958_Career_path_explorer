package com.careerpathexplorer.domain.assistant

import com.careerpathexplorer.data.local.SeedParser
import com.careerpathexplorer.domain.models.Career
import com.careerpathexplorer.domain.models.EducationRoute
import com.careerpathexplorer.domain.models.RouteType
import com.careerpathexplorer.domain.scoring.ScoringEngine
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AssistantPromptTest {

    private val careers = SeedParser.parseCareers(File("src/main/assets/seed/careers.json").readText()).careers
    private val questions = SeedParser.parseQuestions(File("src/main/assets/seed/questions.json").readText()).questions

    @Test
    fun everyCareerIsIncludedAsGroundingData() {
        val prompt = AssistantPrompt.systemInstruction(careers, results = null)
        careers.forEach { assertTrue("missing ${it.title}", prompt.contains("### ${it.title}")) }
        assertTrue(prompt.contains("CAREER DATA (${careers.size} careers"))
    }

    @Test
    fun rulesForbidInventingInstitutionsAndSuccessPredictions() {
        val prompt = AssistantPrompt.systemInstruction(careers, results = null)
        assertTrue(prompt.contains("Never invent institutions"))
        assertTrue(prompt.contains("Never present them as a probability"))
    }

    @Test
    fun unverifiedRoutesAreMarkedForTheModel() {
        val career = Career(
            id = "x", title = "X",
            educationRoutes = listOf(
                EducationRoute(type = RouteType.TVET, institution = "A College", programme = "Diploma", verified = false),
                EducationRoute(type = RouteType.UNIVERSITY, institution = "B University", programme = "Degree", verified = true),
            ),
        )
        val text = AssistantPrompt.describe(career)
        assertTrue(text.contains("A College: Diploma [needs verification]"))
        assertTrue(text.contains("B University: Degree [verified]"))
    }

    @Test
    fun missingFieldsAreOmittedNotPrintedEmpty() {
        val text = AssistantPrompt.describe(Career(id = "bare", title = "Bare"))
        assertFalse(text.contains("Skills:"))
        assertTrue(text.contains("Education routes: none recorded"))
    }

    @Test
    fun quizResultsAreOnlyIncludedWhenShared() {
        val withoutConsent = AssistantPrompt.systemInstruction(careers, results = null)
        assertTrue(withoutConsent.contains("STUDENT RESULTS: not shared"))

        val answers = questions.associate { it.id to it.options.first().id }
        val result = ScoringEngine.calculate(questions, answers, careers, completedAtMillis = 0)
        val withConsent = AssistantPrompt.systemInstruction(careers, result)
        assertTrue(withConsent.contains("shared with the student's permission"))
        assertTrue(withConsent.contains("1. ${result.matches.first().career.title}: ${result.matches.first().percent}% match"))
    }

    @Test
    fun historyStartsWithTheStudentAndAlternates() {
        fun m(id: String, role: ChatRole, text: String) = ChatMessage(id, role, text, 0)
        val history = listOf(
            m("1", ChatRole.ASSISTANT, "Welcome"),
            m("2", ChatRole.USER, "What does a nurse do?"),
            m("3", ChatRole.USER, "And a doctor?"), // previous answer failed
            m("4", ChatRole.ASSISTANT, "Doctors diagnose..."),
        )
        val prepared = AssistantPrompt.prepareHistory(history)
        assertEquals(listOf(ChatRole.USER, ChatRole.ASSISTANT), prepared.map { it.role })
        assertEquals("What does a nurse do?\n\nAnd a doctor?", prepared.first().text)
    }

    @Test
    fun historyIsLimitedToRecentTurns() {
        val many = (1..30).map { ChatMessage("$it", if (it % 2 == 1) ChatRole.USER else ChatRole.ASSISTANT, "msg $it", it.toLong()) }
        assertTrue(AssistantPrompt.prepareHistory(many).size <= AssistantPrompt.HISTORY_TURNS)
    }

    @Test
    fun questionValidation() {
        assertEquals("Type a question first.", AssistantPrompt.validateQuestion("   "))
        assertTrue(AssistantPrompt.validateQuestion("x".repeat(1_001))!!.contains("under"))
        assertNull(AssistantPrompt.validateQuestion("What does a nurse do?"))
    }
}
