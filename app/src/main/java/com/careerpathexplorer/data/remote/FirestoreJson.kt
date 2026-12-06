package com.careerpathexplorer.data.remote

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Converts a Firestore document (a Map of Strings, numbers, booleans, lists and maps)
 * into JSON so it can be decoded with the same parser as the bundled seed files.
 * This keeps one data model and one set of defaults for both sources.
 * Types JSON cannot express (timestamps, references) become null and are ignored.
 */
object FirestoreJson {

    fun toJson(value: Any?): JsonElement = when (value) {
        null -> JsonNull
        is String -> JsonPrimitive(value)
        is Boolean -> JsonPrimitive(value)
        is Number -> JsonPrimitive(value)
        is Map<*, *> -> JsonObject(
            value.entries
                .filter { it.key is String }
                .associate { (k, v) -> k as String to toJson(v) }
        )
        is List<*> -> JsonArray(value.map { toJson(it) })
        else -> JsonNull
    }

    fun document(id: String, data: Map<String, Any?>): JsonObject {
        val fields = (toJson(data) as JsonObject).toMutableMap()
        // The document id is authoritative, even if the stored "id" field is missing or different.
        fields["id"] = JsonPrimitive(id)
        return JsonObject(fields)
    }
}
