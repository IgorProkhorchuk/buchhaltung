package org.ichderbuchhalter.content

import kotlinx.serialization.json.*

/** Preserves author text and stable error codes in the existing localized help contract. */
internal object ExerciseHelpData {
    fun from(data: Map<String, Any?>, language: String): JsonObject {
        require(!("підказка" in data && "підказки" in data)) { "Використайте «підказка» або «підказки»" }
        val hints = when {
            "підказки" in data -> data.items("підказки").map {
                require(it is String && it.isNotBlank()) { "Підказка має бути непорожнім текстом" }
                it
            }
            "підказка" in data -> listOf(data.text("підказка"))
            else -> emptyList()
        }
        return buildJsonObject {
            putJsonArray("hints") {
                hints.forEachIndexed { index, text ->
                    addJsonObject {
                        put("id", "hint-${index + 1}")
                        putJsonObject("text") { put(language, text) }
                    }
                }
            }
            putJsonObject("solution_explanation") {
                if ("пояснення" in data) put(language, data.text("пояснення"))
            }
            putJsonObject("feedback") {
                if ("помилки" in data) {
                    val messages = mapping(data["помилки"])
                    messages.keys.forEach { code ->
                        putJsonObject(code) { put(language, messages.text(code)) }
                    }
                }
            }
        }
    }
}
