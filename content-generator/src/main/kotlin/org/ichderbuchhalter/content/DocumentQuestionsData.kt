package org.ichderbuchhalter.content

import kotlinx.serialization.json.*

internal class DocumentQuestionsData(private val fieldIds: Set<String>) {
    fun from(data: Map<String, Any?>, language: String): JsonArray {
        val questions = data.items("questions")
        require(questions.isNotEmpty()) { "questions: потрібне щонайменше одне запитання" }
        val ids = mutableSetOf<String>()
        return JsonArray(questions.map { value ->
            val question = mapping(value)
            val id = question.text("id")
            require(ids.add(id)) { "questions: повторний id «$id»" }
            val options = options(question, language)
            val optionIds = options.map { it.jsonObject.getValue("id").jsonPrimitive.content }.toSet()
            buildJsonObject {
                put("id", id)
                putJsonObject("label") { put(language, question.text("label")) }
                put("options", options)
                put("reference", references(question, "reference", optionIds))
                put("document_field_ids", references(question, "document_field_ids", fieldIds))
            }
        })
    }

    private fun options(question: Map<String, Any?>, language: String): JsonArray {
        val options = question.items("options")
        require(options.isNotEmpty()) { "options: потрібен щонайменше один варіант" }
        val ids = mutableSetOf<String>()
        return JsonArray(options.map { value ->
            val option = mapping(value)
            val id = option.text("id")
            require(ids.add(id)) { "options: повторний id «$id»" }
            buildJsonObject {
                put("id", id)
                putJsonObject("label") { put(language, option.text("label")) }
            }
        })
    }

    private fun references(data: Map<String, Any?>, key: String, allowed: Set<String>): JsonArray {
        val values = data.items(key)
        require(values.isNotEmpty()) { "$key: потрібне щонайменше одне посилання" }
        val ids = mutableSetOf<String>()
        return JsonArray(values.map { value ->
            require(value is String && value in allowed) { "$key: невідоме посилання «$value»" }
            require(ids.add(value)) { "$key: повторне посилання «$value»" }
            JsonPrimitive(value)
        })
    }
}
