package com.careerpathexplorer.data.local

import com.careerpathexplorer.domain.models.Dimension
import com.careerpathexplorer.domain.scoring.ScoringEngine
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Validates the real bundled seed files. Unit tests run with the :app module as the
 * working directory, so the assets are read straight from src/main/assets.
 */
class SeedDataTest {

    private val careers = SeedParser.parseCareers(File("src/main/assets/seed/careers.json").readText()).careers
    private val questions = SeedParser.parseQuestions(File("src/main/assets/seed/questions.json").readText()).questions

    @Test
    fun quizHasTwentyQuestionsWithUniqueIds() {
        assertEquals(20, questions.size)
        assertEquals(questions.size, questions.map { it.id }.toSet().size)
        val optionIds = questions.flatMap { q -> q.options.map { it.id } }
        assertEquals(optionIds.size, optionIds.toSet().size)
    }

    @Test
    fun everyAnswerIsBalancedAndTouchesAtLeastOneDimension() {
        questions.forEach { q ->
            assertTrue("${q.id} needs at least 2 options", q.options.size >= 2)
            q.options.forEach { o ->
                assertTrue("${o.id} has no weights", o.weights.isNotEmpty())
                assertEquals("${o.id} weights must total 3", 3.0, o.weights.values.sum(), 1e-9)
            }
        }
    }

    @Test
    fun everyCareerIsCompleteAndProfilesCoverAllDimensions() {
        assertTrue(careers.size >= 10)
        assertEquals(careers.size, careers.map { it.id }.toSet().size)
        careers.forEach { c ->
            assertTrue("${c.id} title", c.title.isNotBlank())
            assertTrue("${c.id} description", c.description.isNotBlank())
            assertTrue("${c.id} responsibilities", c.responsibilities.isNotEmpty())
            assertTrue("${c.id} day in life", c.dayInLife.isNotBlank())
            assertTrue("${c.id} skills", c.skills.isNotEmpty())
            assertTrue("${c.id} subjects", c.subjects.isNotEmpty())
            assertTrue("${c.id} routes", c.educationRoutes.isNotEmpty())
            assertEquals("${c.id} profile", Dimension.entries.toSet(), c.profile.keys)
            c.profile.values.forEach { assertTrue(it in 0.0..1.0) }
        }
    }

    @Test
    fun unverifiedEducationRoutesCarryAWarning() {
        careers.flatMap { it.educationRoutes }.filter { !it.verified }.forEach {
            assertTrue("Unverified route at ${it.institution} needs a note", it.notes.isNotBlank())
        }
    }

    @Test
    fun answeringEveryQuestionTheSameWayStillProducesAFullRanking() {
        val firstOptions = questions.associate { it.id to it.options.first().id }
        val result = ScoringEngine.calculate(questions, firstOptions, careers, completedAtMillis = 0)
        assertEquals(careers.size, result.matches.size)
        assertFalse(result.strengths.isEmpty())
    }
}
