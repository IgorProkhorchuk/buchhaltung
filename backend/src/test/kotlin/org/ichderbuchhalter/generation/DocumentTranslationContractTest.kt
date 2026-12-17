package org.ichderbuchhalter.generation

import kotlinx.serialization.json.*
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.nio.file.Path

class DocumentTranslationContractTest {
    @TempDir
    lateinit var directory: Path

    @ParameterizedTest
    @ValueSource(strings = ["document-id", "template", "field-id", "field-order", "question-id", "question-order",
        "option-id", "option-order", "reference", "field-links", "posting-policy", "posting-reference"])
    fun individuallyValidTranslationsCannotPublishDifferentDocumentOrAssessmentContracts(case: String) {
        val fixture = DocumentContentFixture(directory)
        fixture.lesson.generate()
        val publication = fixture.publication()
        val archive = fixture.revisions.archiveFiles(fixture.lesson.source)
        fixture.author()
        fixture.author(language = "uk") { different(it, case) }

        assertThatThrownBy { fixture.lesson.generate() }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("first").hasMessageContaining("переклад")

        assertThat(fixture.publication()).isEqualTo(publication)
        assertThat(fixture.revisions.archiveFiles(fixture.lesson.source)).isEqualTo(archive)
        assertThat(fixture.revisions.archiveFiles(fixture.lesson.output)).isEqualTo(archive)
    }

    private fun different(source: JsonObject, case: String): JsonObject = when (case) {
        "document-id" -> DocumentContentFixture.document(source) { JsonObject(it + ("id" to JsonPrimitive("another-document"))) }
        "template" -> DocumentContentFixture.document(source) { JsonObject(it + ("template" to JsonPrimitive("invoice"))) }
        "field-id" -> {
            var changed = DocumentContentFixture.field(source) { JsonObject(it + ("id" to JsonPrimitive("operation-date"))) }
            changed = DocumentContentFixture.question(changed, 1) {
                JsonObject(it + ("document_field_ids" to DocumentContentFixture.strings("operation-date", "description")))
            }
            changed
        }
        "field-order" -> DocumentContentFixture.document(source) {
            JsonObject(it + ("fields" to JsonArray(it.getValue("fields").jsonArray.reversed())))
        }
        "question-id" -> DocumentContentFixture.question(source) { JsonObject(it + ("id" to JsonPrimitive("another-question"))) }
        "question-order" -> JsonObject(source + ("questions" to JsonArray(source.getValue("questions").jsonArray.reversed())))
        "option-id" -> {
            val changed = DocumentContentFixture.option(source) { JsonObject(it + ("id" to JsonPrimitive("transfer"))) }
            DocumentContentFixture.question(changed) { JsonObject(it + ("reference" to DocumentContentFixture.strings("transfer"))) }
        }
        "option-order" -> DocumentContentFixture.question(source) {
            JsonObject(it + ("options" to JsonArray(it.getValue("options").jsonArray.reversed())))
        }
        "reference" -> DocumentContentFixture.question(source) { JsonObject(it + ("reference" to DocumentContentFixture.strings("cash"))) }
        "field-links" -> DocumentContentFixture.question(source) { JsonObject(it + ("document_field_ids" to DocumentContentFixture.strings("date"))) }
        "posting-policy" -> JsonObject(source + ("posting" to JsonObject(source.getValue("posting").jsonObject +
            ("дублікати" to JsonPrimitive("aggregate")))))
        "posting-reference" -> JsonObject(source + ("posting" to Json.parseToJsonElement(
            source.getValue("posting").toString().replace("200.00", "201.00"))))
        else -> error("Unknown translation defect: $case")
    }
}
