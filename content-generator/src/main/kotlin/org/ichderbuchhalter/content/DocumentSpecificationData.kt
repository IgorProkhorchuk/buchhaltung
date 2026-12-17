package org.ichderbuchhalter.content

import kotlinx.serialization.json.*

internal class DocumentSpecificationData(private val accounts: AccountCatalogue, private val postings: PostingSpecificationData) {
    fun from(data: Map<String, Any?>, language: String): JsonObject {
        require("document" in data) { "document: потрібен навчальний документ" }
        val document = TrainingDocumentData.from(mapping(data["document"]), language)
        val fieldIds = document.getValue("fields").jsonArray.map { it.jsonObject.getValue("id").jsonPrimitive.content }.toSet()
        val questions = DocumentQuestionsData(fieldIds).from(data, language)
        val scoring = mapping(data["scoring"])
        require(scoring.text("policy") == "sum_children") { "scoring: потрібне sum_children" }
        require(scoring["question_points"] == 1) { "scoring: question_points має дорівнювати 1" }
        require(accounts.data != null) { "accounts.json: проведення потребує довідника рахунків" }
        val posting = try {
            postings.from(mapping(data["posting"]))
        } catch (error: Exception) {
            throw IllegalArgumentException("posting: ${error.message}", error)
        }
        return buildJsonObject {
            put("document", document)
            put("questions", questions)
            put("posting", posting)
            putJsonObject("scoring") {
                put("policy", "sum_children")
                put("question_points", 1)
            }
        }
    }

    companion object {
        fun reference(data: Map<String, Any?>): List<Any?> {
            val document = data["document"] as? Map<*, *>
            return listOf(
                document?.get("id"), document?.get("template"),
                (document?.get("fields") as? List<*>)?.map { mapping(it) - setOf("label", "value") },
                (data["questions"] as? List<*>)?.map { value ->
                    val question = mapping(value)
                    (question - setOf("label", "options")) + ("options" to
                        (question["options"] as? List<*>)?.map { mapping(it) - "label" })
                },
                data["posting"], data["scoring"],
            )
        }
    }
}
