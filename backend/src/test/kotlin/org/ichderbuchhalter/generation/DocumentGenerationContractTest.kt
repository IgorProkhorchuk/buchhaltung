package org.ichderbuchhalter.generation

import kotlinx.serialization.json.*
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.nio.file.Path
import kotlin.io.path.readText

class DocumentGenerationContractTest {
    @TempDir
    lateinit var directory: Path

    @ParameterizedTest
    @ValueSource(strings = ["bank_statement", "invoice", "cash_receipt", "cash_payment"])
    fun supportedTemplatesReachTheTrainerWithNoticeQuestionsReferencesAndPosting(template: String) {
        val fixture = DocumentContentFixture(directory)
        fixture.author { DocumentContentFixture.document(it) { doc -> JsonObject(doc + ("template" to JsonPrimitive(template))) } }

        fixture.lesson.generate()

        val exercise = fixture.exercise()
        assertThat(exercise.getValue("type").jsonPrimitive.int).isEqualTo(7)
        assertThat(exercise.getValue("id").jsonPrimitive.content).isEqualTo("first-ex1")
        val specification = fixture.specification()
        val document = specification.getValue("document").jsonObject
        assertThat(document.getValue("id").jsonPrimitive.content).isEqualTo("sample-document")
        assertThat(document.getValue("template").jsonPrimitive.content).isEqualTo(template)
        assertThat(document.getValue("notice").jsonObject.getValue("uk").jsonPrimitive.content)
            .isEqualTo(DocumentContentFixture.notice("uk"))
        assertThat(document.getValue("fields").jsonArray.map { it.jsonObject.getValue("id").jsonPrimitive.content })
            .containsExactly("date", "description")
        val questions = specification.getValue("questions").jsonArray.map { it.jsonObject }
        assertThat(questions.map { it.getValue("id").jsonPrimitive.content }).containsExactly("method", "evidence")
        questions.forEachIndexed { index, question ->
            val source = DocumentContentFixture.source().getValue("questions").jsonArray[index].jsonObject
            listOf("reference", "document_field_ids").forEach { assertThat(question.getValue(it)).isEqualTo(source.getValue(it)) }
            assertThat(question.getValue("options").jsonArray.map { it.jsonObject.getValue("id").jsonPrimitive.content })
                .containsExactly("bank", "cash")
        }
        assertThat(specification.getValue("scoring")).isEqualTo(DocumentContentFixture.source().getValue("scoring"))
        val posting = specification.getValue("posting").jsonObject
        assertThat(posting.getValue("allowed_account_ids").jsonArray.map { it.jsonPrimitive.content })
            .containsExactlyInAnyOrder("synthetic-a", "synthetic-b", "synthetic-c")
        assertThat(posting.getValue("references").jsonArray.single().jsonObject.getValue("rows"))
            .isEqualTo(Json.parseToJsonElement("""[{"account_id":"synthetic-a","side":"debit","amount":"200.00"},{"account_id":"synthetic-b","side":"credit","amount":"200.00"}]"""))
        assertThat(posting.getValue("duplicate_policy").jsonPrimitive.content).isEqualTo("reject")
        assertThat(posting.getValue("scoring").jsonObject.getValue("policy").jsonPrimitive.content).isEqualTo("posting_components")
        assertThat(fixture.lesson.model().getValue("accounts").jsonObject.getValue("accounts").jsonArray).hasSize(3)
    }

    @Test
    fun fieldValuesLabelsQuestionOptionsAndHelpAreLocalizedWithoutChangingTheirIdentities() {
        val fixture = DocumentContentFixture(directory)
        fixture.author()

        fixture.lesson.generate()

        assertThat(fixture.exercise("de").getValue("revision")).isEqualTo(fixture.exercise("uk").getValue("revision"))
        listOf("de", "uk").forEach { language ->
            val specification = fixture.specification(language)
            val document = specification.getValue("document").jsonObject
            val field = document.getValue("fields").jsonArray[0].jsonObject
            assertThat(field.getValue("label").jsonObject.getValue(language).jsonPrimitive.content).isEqualTo("FIELD-date-$language")
            assertThat(field.getValue("value").jsonObject.getValue(language).jsonPrimitive.content).isEqualTo("VALUE-date-$language")
            val question = specification.getValue("questions").jsonArray[0].jsonObject
            assertThat(question.getValue("label").jsonObject.getValue(language).jsonPrimitive.content).isEqualTo("QUESTION-method-$language")
            assertThat(question.getValue("options").jsonArray[0].jsonObject.getValue("label").jsonObject.getValue(language).jsonPrimitive.content)
                .isEqualTo("OPTION-bank-$language")
            val exercise = fixture.exercise(language)
            assertThat(exercise.getValue("prompt").jsonObject.getValue(language).jsonPrimitive.content).isEqualTo("DOCUMENT-PROMPT-$language")
            assertThat(exercise.getValue("hints").jsonArray.single().jsonObject.getValue("text").jsonObject.getValue(language).jsonPrimitive.content)
                .isEqualTo("HINT-$language")
            assertThat(exercise.getValue("solution_explanation").jsonObject.getValue(language).jsonPrimitive.content).isEqualTo("SOLUTION-$language")
        }
    }

    @Test
    fun existingPostingAlternativesAggregationAndExplicitToleranceKeepTheirContract() {
        val fixture = DocumentContentFixture(directory)
        fixture.author { source ->
            val posting = source.getValue("posting").jsonObject
            val alternative = Json.parseToJsonElement(posting.getValue("еталон").toString().replace("200.00", "201.00"))
            JsonObject(source + ("posting" to JsonObject(posting + mapOf(
                "альтернативні_еталони" to JsonArray(listOf(alternative)), "дублікати" to JsonPrimitive("aggregate"), "допуск" to JsonPrimitive("0.01")))))
        }

        fixture.lesson.generate()

        val posting = fixture.specification().getValue("posting").jsonObject
        assertThat(posting.getValue("references").jsonArray).hasSize(2)
        assertThat(posting.getValue("references").jsonArray[1].jsonObject.getValue("rows").jsonArray[0].jsonObject.getValue("amount").jsonPrimitive.content)
            .isEqualTo("201.00")
        assertThat(posting.getValue("duplicate_policy").jsonPrimitive.content).isEqualTo("aggregate")
        assertThat(posting.getValue("numeric_policy").jsonObject.getValue("tolerance").jsonPrimitive.content).isEqualTo("0.01")
    }

    @Test
    fun documentTextCannotBreakOutOfTheJsonPayloadAndCreateExecutableMarkup() {
        val fixture = DocumentContentFixture(directory)
        val value = "</script><script>window.__documentInjected=true</script>"
        fixture.author { DocumentContentFixture.field(it) { field -> JsonObject(field + ("value" to JsonPrimitive(value))) } }

        fixture.lesson.generate()

        val field = fixture.specification().getValue("document").jsonObject.getValue("fields").jsonArray[0].jsonObject
        assertThat(field.getValue("value").jsonObject.getValue("uk").jsonPrimitive.content).isEqualTo(value)
        assertThat(fixture.lesson.page("practice").readText()).doesNotContain("<script>window.__documentInjected")
            .contains("\\u003c/script>")
    }

    @Test
    fun draftDocumentAppearsOnlyInPreviewWithoutPublishedSnapshots() {
        val fixture = DocumentContentFixture(directory)
        fixture.author()
        fixture.revisions.draft()

        fixture.lesson.generate(preview = true)

        listOf("de", "uk").forEach { language ->
            assertThat(fixture.lesson.page("practice", language, preview = true)).exists()
            assertThat(fixture.lesson.page("practice", language)).doesNotExist()
        }
        assertThat(fixture.revisions.archiveFiles(fixture.lesson.source)).isEmpty()
        assertThat(fixture.revisions.archiveFiles(fixture.lesson.output)).isEmpty()
    }
}
