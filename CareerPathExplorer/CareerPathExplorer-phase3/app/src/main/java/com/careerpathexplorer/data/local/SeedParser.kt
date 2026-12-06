package com.careerpathexplorer.data.local

import com.careerpathexplorer.domain.models.Career
import com.careerpathexplorer.domain.models.Question
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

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
}
