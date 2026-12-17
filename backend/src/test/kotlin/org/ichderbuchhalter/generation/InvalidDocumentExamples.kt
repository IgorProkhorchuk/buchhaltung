package org.ichderbuchhalter.generation

import kotlinx.serialization.json.*

/** Input mutations only; validation and publication are always performed by the real generator. */
internal object InvalidDocumentExamples {
    fun source(source: JsonObject, case: String): JsonObject = when (case) {
        "missing-document" -> JsonObject(source - "document")
        "blank-document-id" -> doc(source, "id", JsonPrimitive(""))
        "unknown-template" -> doc(source, "template", JsonPrimitive("custom_html"))
        "missing-notice" -> DocumentContentFixture.document(source) { JsonObject(it - "notice") }
        "blank-notice" -> doc(source, "notice", JsonPrimitive(""))
        "non-educational-notice" -> doc(source, "notice", JsonPrimitive("Original invoice"))
        "raw-document-html" -> doc(source, "html", JsonPrimitive("<script>alert(1)</script>"))
        "missing-fields" -> DocumentContentFixture.document(source) { JsonObject(it - "fields") }
        "empty-fields" -> doc(source, "fields", JsonArray(emptyList()))
        "duplicate-field" -> DocumentContentFixture.document(source) {
            JsonObject(it + ("fields" to JsonArray(it.getValue("fields").jsonArray + it.getValue("fields").jsonArray[0])))
        }
        "blank-field-id" -> field(source, "id", JsonPrimitive(""))
        "missing-field-label" -> DocumentContentFixture.field(source) { JsonObject(it - "label") }
        "blank-field-label" -> field(source, "label", JsonPrimitive(""))
        "missing-field-value" -> DocumentContentFixture.field(source) { JsonObject(it - "value") }
        "blank-field-value" -> field(source, "value", JsonPrimitive(""))
        "numeric-field-value" -> field(source, "value", JsonPrimitive(200))
        "missing-questions" -> JsonObject(source - "questions")
        "empty-questions" -> JsonObject(source + ("questions" to JsonArray(emptyList())))
        "duplicate-question" -> JsonObject(source + ("questions" to
            JsonArray(source.getValue("questions").jsonArray + source.getValue("questions").jsonArray[0])))
        "blank-question-id" -> question(source, "id", JsonPrimitive(""))
        "missing-question-label" -> DocumentContentFixture.question(source) { JsonObject(it - "label") }
        "blank-question-label" -> question(source, "label", JsonPrimitive(""))
        "empty-options" -> question(source, "options", JsonArray(emptyList()))
        "duplicate-option" -> DocumentContentFixture.question(source) {
            JsonObject(it + ("options" to JsonArray(it.getValue("options").jsonArray + it.getValue("options").jsonArray[0])))
        }
        "blank-option-id" -> option(source, "id", JsonPrimitive(""))
        "missing-option-label" -> DocumentContentFixture.option(source) { JsonObject(it - "label") }
        "blank-option-label" -> option(source, "label", JsonPrimitive(""))
        "missing-reference" -> DocumentContentFixture.question(source) { JsonObject(it - "reference") }
        "empty-reference" -> question(source, "reference", DocumentContentFixture.strings())
        "unknown-reference" -> question(source, "reference", DocumentContentFixture.strings("absent-option"))
        "duplicate-reference" -> question(source, "reference", DocumentContentFixture.strings("bank", "bank"))
        "missing-field-links" -> DocumentContentFixture.question(source) { JsonObject(it - "document_field_ids") }
        "empty-field-links" -> question(source, "document_field_ids", DocumentContentFixture.strings())
        "unknown-field-link" -> question(source, "document_field_ids", DocumentContentFixture.strings("absent-field"))
        "duplicate-field-link" -> question(source, "document_field_ids", DocumentContentFixture.strings("date", "date"))
        "missing-posting" -> JsonObject(source - "posting")
        "unbalanced-posting" -> posting(source) { Json.parseToJsonElement(it.toString().replaceFirst("200.00", "199.00")).jsonObject }
        "unknown-posting-account" -> posting(source) { Json.parseToJsonElement(it.toString().replace("1010", "9090")).jsonObject }
        "negative-posting-amount" -> posting(source) { Json.parseToJsonElement(it.toString().replace("200.00", "-200.00")).jsonObject }
        "unknown-scoring" -> JsonObject(source + ("scoring" to buildJsonObject { put("policy", "per_field"); put("question_points", 1) }))
        "weighted-questions" -> JsonObject(source + ("scoring" to buildJsonObject { put("policy", "sum_children"); put("question_points", 2) }))
        else -> error("Unknown authoring defect: $case")
    }

    private fun doc(source: JsonObject, key: String, value: JsonElement) =
        DocumentContentFixture.document(source) { JsonObject(it + (key to value)) }
    private fun field(source: JsonObject, key: String, value: JsonElement) =
        DocumentContentFixture.field(source) { JsonObject(it + (key to value)) }
    private fun question(source: JsonObject, key: String, value: JsonElement) =
        DocumentContentFixture.question(source) { JsonObject(it + (key to value)) }
    private fun option(source: JsonObject, key: String, value: JsonElement) =
        DocumentContentFixture.option(source) { JsonObject(it + (key to value)) }
    private fun posting(source: JsonObject, change: (JsonObject) -> JsonObject) =
        JsonObject(source + ("posting" to change(source.getValue("posting").jsonObject)))
}
