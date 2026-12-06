package com.careerpathexplorer.data.local

import com.careerpathexplorer.domain.models.Career
import com.careerpathexplorer.domain.models.Question
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@Serializable
data class SeedCareers(val version: Int = 1, val careers: List<Career> = emptyList())

@Serializable
data class SeedQuestions(val version: Int = 1, val questions: List<Question> = emptyList())

/**
 * Parses the bundled JSON in assets/seed. Pure Kotlin so unit tests can validate the
 * real seed files. Unknown fields are ignored, so newer data never crashes an older app.
 */
object SeedParser {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    fun parseCareers(text: String): SeedCareers = json.decodeFromString(SeedCareers.serializer(), text)

    fun parseQuestions(text: String): SeedQuestions = json.decodeFromString(SeedQuestions.serializer(), text)

    /** Decodes one Firestore career document (already converted to JSON). */
    fun careerFrom(element: JsonElement): Career = json.decodeFromJsonElement(Career.serializer(), element)

    /** Decodes one Firestore question document (already converted to JSON). */
    fun questionFrom(element: JsonElement): Question = json.decodeFromJsonElement(Question.serializer(), element)
}
