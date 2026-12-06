package com.careerpathexplorer.data.remote

import com.careerpathexplorer.data.local.SeedParser
import com.careerpathexplorer.domain.models.Dimension
import com.careerpathexplorer.domain.scoring.ScoringEngine
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FirestoreMappingTest {

    @Test
    fun firestoreDocumentDecodesIntoCareerWithDefaultsForMissingFields() {
        // Firestore returns whole numbers as Long and may omit fields.
        val data: Map<String, Any?> = mapOf(
            "title" to "Pharmacist",
            "category" to "Health",
            "skills" to listOf("Chemistry", "Care"),
            "profile" to mapOf("CARING" to 1L, "ANALYTICAL" to 0.7),
            "createdAt" to Any(), // e.g. a Timestamp: unsupported types are ignored
            "unknownFutureField" to "ignored",
        )
        val career = SeedParser.careerFrom(FirestoreJson.document("pharmacist", data))
        assertEquals("pharmacist", career.id)
        assertEquals("Pharmacist", career.title)
        assertEquals(listOf("Chemistry", "Care"), career.skills)
        assertEquals(1.0, career.profile.getValue(Dimension.CARING), 1e-9)
        assertTrue(career.responsibilities.isEmpty())
        assertTrue(career.educationRoutes.isEmpty())
    }

    @Test
    fun documentIdOverridesStoredIdField() {
        val career = SeedParser.careerFrom(FirestoreJson.document("real-id", mapOf("id" to "stale-id", "title" to "X")))
        assertEquals("real-id", career.id)
    }

    @Test
    fun quizResultRoundTripKeepsAnswersAndTime() {
        val careers = SeedParser.parseCareers(File("src/main/assets/seed/careers.json").readText()).careers
        val questions = SeedParser.parseQuestions(File("src/main/assets/seed/questions.json").readText()).questions
        val answers = questions.associate { it.id to it.options.first().id }
        val result = ScoringEngine.calculate(questions, answers, careers, completedAtMillis = 1_700_000_000_000)

        val stored = QuizResultMapper.toFirestore(result)
        assertEquals(QuizResultMapper.MAX_STORED_MATCHES, (stored["topMatches"] as List<*>).size)
        assertEquals(20L, stored["totalQuestions"])

        val back = QuizResultMapper.fromFirestore(stored)!!
        assertEquals(answers, back.answers)
        assertEquals(1_700_000_000_000, back.completedAtMillis)

        // Recalculating from the stored answers reproduces the same ranking.
        val rebuilt = ScoringEngine.calculate(questions, back.answers, careers, back.completedAtMillis)
        assertEquals(result.matches.map { it.career.id to it.percent }, rebuilt.matches.map { it.career.id to it.percent })
    }

    @Test
    fun malformedResultDocumentsAreRejected() {
        assertNull(QuizResultMapper.fromFirestore(emptyMap()))
        assertNull(QuizResultMapper.fromFirestore(mapOf("answers" to mapOf<String, String>(), "completedAtMillis" to 1L)))
        assertNull(QuizResultMapper.fromFirestore(mapOf("answers" to mapOf("q01" to "q01a"))))
    }
}
