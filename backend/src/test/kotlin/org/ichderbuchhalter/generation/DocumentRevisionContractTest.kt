package org.ichderbuchhalter.generation

import kotlinx.serialization.json.*
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.readText

class DocumentRevisionContractTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun publishedRevisionArchivesBothDocumentTranslationsQuestionLinksAndAccountContext() {
        val fixture = DocumentContentFixture(directory)
        fixture.author()

        fixture.lesson.generate()

        val revision = fixture.revisions.revision()
        listOf(fixture.lesson.source, fixture.lesson.output).forEach { root ->
            val snapshot = fixture.revisions.snapshot(root, revision)
            val exercise = snapshot.getValue("exercise").jsonObject
            assertThat(exercise.getValue("type").jsonPrimitive.int).isEqualTo(7)
            val specification = exercise.getValue("specification").jsonObject
            val document = specification.getValue("document").jsonObject
            val field = document.getValue("fields").jsonArray[0].jsonObject
            assertThat(field.getValue("value").jsonObject.keys).containsExactlyInAnyOrder("de", "uk")
            listOf("de", "uk").forEach { language ->
                assertThat(document.getValue("notice").jsonObject.getValue(language).jsonPrimitive.content)
                    .isEqualTo(DocumentContentFixture.notice(language))
                assertThat(field.getValue("value").jsonObject.getValue(language).jsonPrimitive.content)
                    .isEqualTo("VALUE-date-$language")
                assertThat(field.getValue("label").jsonObject.getValue(language).jsonPrimitive.content)
                    .isEqualTo("FIELD-date-$language")
                val question = specification.getValue("questions").jsonArray[0].jsonObject
                assertThat(question.getValue("label").jsonObject.getValue(language).jsonPrimitive.content)
                    .isEqualTo("QUESTION-method-$language")
                assertThat(question.getValue("options").jsonArray[0].jsonObject.getValue("label").jsonObject
                    .getValue(language).jsonPrimitive.content).isEqualTo("OPTION-bank-$language")
                assertThat(exercise.getValue("solution_explanation").jsonObject.getValue(language).jsonPrimitive.content)
                    .isEqualTo("SOLUTION-$language")
            }
            assertThat(specification.getValue("posting")).isEqualTo(fixture.specification().getValue("posting"))
            assertThat(specification.getValue("questions").jsonArray[1].jsonObject.getValue("document_field_ids"))
                .isEqualTo(DocumentContentFixture.strings("date", "description"))
            assertThat(snapshot.getValue("accounts")).isEqualTo(fixture.lesson.model().getValue("accounts"))
        }
    }

    @Test
    fun changedDocumentValueCreatesANewRevisionAndFreshBuildRetainsTheOriginalDocument() {
        val fixture = DocumentContentFixture(directory)
        fixture.author()
        fixture.lesson.generate()
        val old = fixture.revisions.revision()
        val original = fixture.revisions.archive(fixture.lesson.source, old).readText()
        fixture.author { source -> DocumentContentFixture.field(source) { JsonObject(it + ("value" to JsonPrimitive("REVISED DOCUMENT VALUE"))) } }

        fixture.lesson.generate()

        val current = fixture.revisions.revision()
        assertThat(current).isNotEqualTo(old)
        val fresh = fixture.revisions.buildFromSourceCheckout(directory.resolve("fresh"))
        listOf(fixture.lesson.source, fixture.lesson.output, fresh).forEach { root ->
            assertThat(fixture.revisions.archive(root, old).readText()).isEqualTo(original)
            val exercise = fixture.revisions.snapshot(root, current).getValue("exercise").jsonObject
            val field = exercise.getValue("specification").jsonObject.getValue("document").jsonObject.getValue("fields").jsonArray[0].jsonObject
            assertThat(field.getValue("value").jsonObject.getValue("uk").jsonPrimitive.content).isEqualTo("REVISED DOCUMENT VALUE")
        }
    }
}
