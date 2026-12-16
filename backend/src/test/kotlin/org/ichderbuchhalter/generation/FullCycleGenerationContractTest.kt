package org.ichderbuchhalter.generation

import kotlinx.serialization.json.*
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class FullCycleGenerationContractTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun completeCycleReachesTheTrainerWithOpeningOperationsClosingAndFinalBalance() {
        val fixture = FullCycleContentFixture(directory)
        fixture.author()

        fixture.lesson.generate()

        val exercise = fixture.exercise()
        assertThat(exercise.getValue("type").jsonPrimitive.int).isEqualTo(5)
        assertThat(exercise.getValue("id").jsonPrimitive.content).isEqualTo("first-ex1")
        val specification = fixture.specification()
        listOf("opening", "closing_reference", "balance_reference", "follow_through", "scoring").forEach {
            assertThat(specification.getValue(it)).describedAs(it).isEqualTo(FullCycleContentFixture.sourceSpecification.getValue(it))
        }
        val operations = specification.getValue("operations").jsonArray.map { it.jsonObject }
        assertThat(operations.map { it.getValue("id").jsonPrimitive.content }).containsExactly("out", "back")
        operations.forEachIndexed { index, operation ->
            val posting = operation.getValue("posting").jsonObject
            assertThat(posting.getValue("allowed_account_ids").jsonArray.map { it.jsonPrimitive.content })
                .containsExactlyInAnyOrder("synthetic-a", "synthetic-b", "synthetic-c")
            assertThat(posting.getValue("duplicate_policy").jsonPrimitive.content).isEqualTo("reject")
            val rows = posting.getValue("references").jsonArray.single().jsonObject.getValue("rows").jsonArray
            val expected = if (index == 0) listOf(
                FullCycleContentFixture.line("synthetic-b", "debit", "200.00"),
                FullCycleContentFixture.line("synthetic-a", "credit", "200.00"),
            ) else listOf(FullCycleContentFixture.line("synthetic-a", "debit", "100.00"),
                FullCycleContentFixture.line("synthetic-b", "credit", "100.00"))
            assertThat(rows.toList()).containsExactlyElementsOf(expected)
            assertThat(posting.getValue("scoring").jsonObject.getValue("policy").jsonPrimitive.content)
                .isEqualTo("posting_components")
        }
        assertThat(fixture.lesson.model().getValue("accounts").jsonObject.getValue("accounts").jsonArray).hasSize(3)
    }

    @Test
    fun operationPromptsAndExerciseHelpAreLocalizedWithoutChangingAccountingRules() {
        val fixture = FullCycleContentFixture(directory)
        fixture.author()

        fixture.lesson.generate()

        assertThat(fixture.exercise("de").getValue("revision")).isEqualTo(fixture.exercise("uk").getValue("revision"))
        listOf("de", "uk").forEach { language ->
            val exercise = fixture.exercise(language)
            assertThat(exercise.getValue("prompt").jsonObject.getValue(language).jsonPrimitive.content)
                .isEqualTo("CYCLE-PROMPT-$language")
            assertThat(exercise.getValue("hints").jsonArray.single().jsonObject.getValue("text").jsonObject
                .getValue(language).jsonPrimitive.content).isEqualTo("HINT-$language")
            assertThat(exercise.getValue("solution_explanation").jsonObject.getValue(language).jsonPrimitive.content)
                .isEqualTo("SOLUTION-$language")
            val operations = fixture.specification(language).getValue("operations").jsonArray.map { it.jsonObject }
            assertThat(operations[0].getValue("prompt").jsonObject.getValue(language).jsonPrimitive.content)
                .isEqualTo("OP-out-$language")
            assertThat(operations[1].getValue("prompt").jsonObject.getValue(language).jsonPrimitive.content)
                .isEqualTo("OP-back-$language")
        }
        val uk = fixture.specification("uk")
        val de = fixture.specification("de")
        assertThat(JsonObject(de - "operations")).isEqualTo(JsonObject(uk - "operations"))
        assertThat(de.getValue("operations").jsonArray.map { JsonObject(it.jsonObject - "prompt") })
            .isEqualTo(uk.getValue("operations").jsonArray.map { JsonObject(it.jsonObject - "prompt") })
    }

    @Test
    fun requiredClosedAccountWithZeroBalanceUsesItsCatalogueNormalSide() {
        val fixture = FullCycleContentFixture(directory)
        val source = FullCycleContentFixture.closedCycle()
        fixture.author(source)

        fixture.lesson.generate()

        listOf("closing_reference", "balance_reference", "must_close_account_ids").forEach {
            assertThat(fixture.specification().getValue(it)).isEqualTo(source.getValue(it))
        }
    }

    @Test
    fun negativeNetAssetBalanceIsRepresentedOnTheCreditSideWithPositiveAmount() {
        val fixture = FullCycleContentFixture(directory)
        val source = JsonObject(FullCycleContentFixture.sourceSpecification + mapOf(
            "operations" to JsonArray(listOf(FullCycleContentFixture.operation("out", "2020", "1010", "1200.00"))),
            "closing_reference" to JsonArray(listOf(
                FullCycleContentFixture.closing("synthetic-a", "0.00", "1200.00", "credit", "200.00"),
                FullCycleContentFixture.closing("synthetic-b", "1200.00", "0.00", "debit", "1200.00"),
                FullCycleContentFixture.closing("synthetic-c", "0.00", "0.00", "credit", "1000.00"))),
            "balance_reference" to JsonArray(listOf(FullCycleContentFixture.line("synthetic-a", "credit", "200.00"),
                FullCycleContentFixture.line("synthetic-b", "debit", "1200.00"),
                FullCycleContentFixture.line("synthetic-c", "credit", "1000.00"))),
        ))
        fixture.author(source)

        fixture.lesson.generate()

        assertThat(fixture.specification().getValue("closing_reference")).isEqualTo(source.getValue("closing_reference"))
        assertThat(fixture.specification().getValue("balance_reference")).isEqualTo(source.getValue("balance_reference"))
    }

    @Test
    fun publishedRevisionArchivesBothOperationPromptsAndTheAccountCatalogue() {
        val fixture = FullCycleContentFixture(directory)
        fixture.author()

        fixture.lesson.generate()

        val revision = fixture.revisions.revision()
        listOf(fixture.lesson.source, fixture.lesson.output).forEach { root ->
            val snapshot = fixture.revisions.snapshot(root, revision)
            val exercise = snapshot.getValue("exercise").jsonObject
            assertThat(exercise.getValue("type").jsonPrimitive.int).isEqualTo(5)
            val specification = exercise.getValue("specification").jsonObject
            assertThat(specification.getValue("closing_reference")).isEqualTo(fixture.specification().getValue("closing_reference"))
            val prompts = specification.getValue("operations").jsonArray[0].jsonObject.getValue("prompt").jsonObject
            assertThat(prompts.keys).containsExactlyInAnyOrder("de", "uk")
            listOf("de", "uk").forEach { language ->
                assertThat(prompts.getValue(language).jsonPrimitive.content).isEqualTo("OP-out-$language")
            }
            assertThat(snapshot.getValue("accounts")).isEqualTo(fixture.lesson.model().getValue("accounts"))
        }
    }

    @Test
    fun draftCycleHasOnlyPreviewPagesAndDoesNotCreatePublishedSnapshots() {
        val fixture = FullCycleContentFixture(directory)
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
