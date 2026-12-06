package com.careerpathexplorer.domain.scoring

import com.careerpathexplorer.domain.models.AnswerOption
import com.careerpathexplorer.domain.models.Career
import com.careerpathexplorer.domain.models.Dimension
import com.careerpathexplorer.domain.models.Dimension.ANALYTICAL
import com.careerpathexplorer.domain.models.Dimension.CARING
import com.careerpathexplorer.domain.models.Dimension.CREATIVE
import com.careerpathexplorer.domain.models.Dimension.SOCIAL
import com.careerpathexplorer.domain.models.Dimension.TECHNICAL
import com.careerpathexplorer.domain.models.Question
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class ScoringEngineTest {

    // Four questions, each with a "tech" answer (a) and a "care" answer (b).
    private val questions = (1..4).map { i ->
        Question(
            id = "q$i",
            text = "Question $i",
            options = listOf(
                AnswerOption("q${i}a", "Tech", mapOf(TECHNICAL to 2.0, ANALYTICAL to 1.0)),
                AnswerOption("q${i}b", "Care", mapOf(CARING to 2.0, SOCIAL to 1.0)),
            ),
        )
    }

    private fun profile(vararg pairs: Pair<Dimension, Double>): Map<Dimension, Double> =
        Dimension.entries.associateWith { 0.1 } + pairs.toMap()

    private val developer = Career("dev", "Developer", profile = profile(TECHNICAL to 1.0, ANALYTICAL to 0.8))
    private val nurse = Career("nurse", "Nurse", profile = profile(CARING to 1.0, SOCIAL to 0.9))
    private val designer = Career("design", "Designer", profile = profile(CREATIVE to 1.0, TECHNICAL to 0.5))
    private val careers = listOf(nurse, designer, developer)

    private val allTech = questions.associate { it.id to "${it.id}a" }
    private val allCare = questions.associate { it.id to "${it.id}b" }

    @Test
    fun profileSumsWeightsOfChosenAnswers() {
        val p = ScoringEngine.buildProfile(questions, allTech)
        assertEquals(8.0, p.getValue(TECHNICAL), 1e-9)
        assertEquals(4.0, p.getValue(ANALYTICAL), 1e-9)
        assertEquals(0.0, p.getValue(CARING), 1e-9)
        assertEquals(Dimension.entries.size, p.size)
    }

    @Test
    fun techAnswersRankDeveloperFirstAndNurseLast() {
        val result = ScoringEngine.calculate(questions, allTech, careers, completedAtMillis = 0)
        assertEquals(listOf("dev", "design", "nurse"), result.matches.map { it.career.id })
    }

    @Test
    fun careAnswersRankNurseFirst() {
        val result = ScoringEngine.calculate(questions, allCare, careers, completedAtMillis = 0)
        assertEquals("nurse", result.matches.first().career.id)
    }

    @Test
    fun percentagesAreBetweenZeroAndHundredAndSortedDescending() {
        val result = ScoringEngine.calculate(questions, allTech, careers, completedAtMillis = 0)
        result.matches.forEach { assertTrue(it.percent in 0..100) }
        assertEquals(result.matches.map { it.percent }.sortedDescending(), result.matches.map { it.percent })
    }

    @Test
    fun identicalAnswersGiveIdenticalResults() {
        val a = ScoringEngine.calculate(questions, allTech, careers, completedAtMillis = 0)
        val b = ScoringEngine.calculate(questions, allTech, careers.reversed(), completedAtMillis = 0)
        assertEquals(a.matches.map { it.career.id to it.percent }, b.matches.map { it.career.id to it.percent })
    }

    @Test
    fun unansweredAndUnknownAnswersAreIgnored() {
        val partial = mapOf("q1" to "q1a", "q2" to "q2a", "q3" to "q3a", "q4" to "not-an-option", "ghost" to "x")
        assertEquals(3, ScoringEngine.countValidAnswers(questions, partial))
        val p = ScoringEngine.buildProfile(questions, partial)
        assertEquals(6.0, p.getValue(TECHNICAL), 1e-9)
    }

    @Test
    fun tooFewAnswersAreRejected() {
        // 4 questions * 0.75 = 3 required; 2 answered must fail.
        val two = mapOf("q1" to "q1a", "q2" to "q2a")
        try {
            ScoringEngine.calculate(questions, two, careers, completedAtMillis = 0)
            fail("Expected InsufficientAnswersException")
        } catch (e: InsufficientAnswersException) {
            assertEquals(2, e.answered)
            assertEquals(3, e.required)
        }
    }

    @Test
    fun reasonsNameSharedHighDimensions() {
        val p = ScoringEngine.buildProfile(questions, allTech)
        val match = ScoringEngine.match(p, developer)
        assertEquals(TECHNICAL, match.reasons.first())
        assertTrue(ANALYTICAL in match.reasons)
        assertFalse(CARING in match.reasons)
    }

    @Test
    fun flatProfileGivesNeutralFiftyPercent() {
        val flat = Dimension.entries.associateWith { 1.0 }
        val match = ScoringEngine.match(flat, developer)
        assertEquals(50, match.percent)
        assertTrue(match.reasons.isEmpty())
    }

    @Test
    fun strengthsAreTopDimensions() {
        val p = ScoringEngine.buildProfile(questions, allTech)
        assertEquals(listOf(TECHNICAL, ANALYTICAL), ScoringEngine.strengths(p))
    }
}
