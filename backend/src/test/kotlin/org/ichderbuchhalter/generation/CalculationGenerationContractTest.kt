package org.ichderbuchhalter.generation

import kotlinx.serialization.json.*
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.readText

class CalculationGenerationContractTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun orderedNumericFieldsReachTheTrainerWithParametersFormulasAndPerFieldScoring() {
        val fixture = CalculationContentFixture(directory)
        fixture.author()

        fixture.lesson.generate()

        val exercise = fixture.exercise()
        assertThat(exercise.getValue("type").jsonPrimitive.int).isEqualTo(6)
        assertThat(exercise.getValue("id").jsonPrimitive.content).isEqualTo("first-ex1")
        val generated = fixture.generated()
        listOf("parameters", "follow_through", "scoring").forEach {
            assertThat(generated.getValue(it)).isEqualTo(CalculationContentFixture.specification.getValue(it))
        }
        val fields = generated.getValue("fields").jsonArray.map { it.jsonObject }
        assertThat(fields.map { it.getValue("id").jsonPrimitive.content }).containsExactly("discount", "payable")
        fields.forEachIndexed { index, field ->
            assertThat(JsonObject(field - "label"))
                .isEqualTo(CalculationContentFixture.specification.getValue("fields").jsonArray[index])
        }
        assertThat(generated.keys).doesNotContain("posting", "numeric_policy")
    }

    @Test
    fun fieldLabelsAndHelpAreLocalizedWhileTheRevisionAndArithmeticRemainShared() {
        val fixture = CalculationContentFixture(directory)
        fixture.author()

        fixture.lesson.generate()

        assertThat(fixture.exercise("de").getValue("revision")).isEqualTo(fixture.exercise("uk").getValue("revision"))
        listOf("de", "uk").forEach { language ->
            val exercise = fixture.exercise(language)
            assertThat(exercise.getValue("prompt").jsonObject.getValue(language).jsonPrimitive.content)
                .isEqualTo("CALC-PROMPT-$language")
            assertThat(exercise.getValue("hints").jsonArray.single().jsonObject.getValue("text").jsonObject
                .getValue(language).jsonPrimitive.content).isEqualTo("HINT-$language")
            assertThat(exercise.getValue("solution_explanation").jsonObject.getValue(language).jsonPrimitive.content)
                .isEqualTo("SOLUTION-$language")
            val fields = fixture.generated(language).getValue("fields").jsonArray
            assertThat(fields[0].jsonObject.getValue("label").jsonObject.getValue(language).jsonPrimitive.content)
                .isEqualTo("FIELD-discount-$language")
        }
    }

    @ParameterizedTest
    @CsvSource(
        "constant, 100.00", "add, 100.00", "subtract, 100.00", "multiply, 100.00",
        "divide, 333.33", "round, 1.01", "negative-round, -1.01", "large-exact, 9007199254740993.01",
    )
    fun exactExpressionsPreserveTheirStringsArgumentsAndExplicitRounding(case: String, reference: String) {
        val fixture = CalculationContentFixture(directory)
        val formula = CalculationExpressions.valid(case)
        fixture.author(CalculationContentFixture.single(reference, formula))

        fixture.lesson.generate()

        val field = fixture.generated().getValue("fields").jsonArray.single().jsonObject
        assertThat(field.getValue("formula")).isEqualTo(formula)
        assertThat(field.getValue("reference").jsonPrimitive.content).isEqualTo(reference)
    }

    @Test
    fun decimalFieldKeepsItsOwnScaleAndSignedReferenceWithoutMoneyNormalization() {
        val fixture = CalculationContentFixture(directory)
        fixture.author(CalculationContentFixture.single("-0.125", CalculationContentFixture.json("""{"constant":"-0.125"}"""), "decimal", 3))

        fixture.lesson.generate()

        val field = fixture.generated().getValue("fields").jsonArray.single().jsonObject
        assertThat(field.getValue("input_kind").jsonPrimitive.content).isEqualTo("decimal")
        assertThat(field.getValue("scale").jsonPrimitive.int).isEqualTo(3)
        assertThat(field.getValue("reference").jsonPrimitive.content).isEqualTo("-0.125")
    }

    @ParameterizedTest
    @ValueSource(strings = ["none", "submitted_dependencies"])
    fun explicitFollowThroughPolicySurvivesGeneration(policy: String) {
        val fixture = CalculationContentFixture(directory)
        fixture.author(CalculationContentFixture.with("follow_through", JsonPrimitive(policy)))

        fixture.lesson.generate()

        assertThat(fixture.generated().getValue("follow_through").jsonPrimitive.content).isEqualTo(policy)
    }

    @Test
    fun explicitToleranceIsPreservedButDoesNotRewriteReferenceValues() {
        val fixture = CalculationContentFixture(directory)
        fixture.author(CalculationContentFixture.with("numeric_policy", CalculationContentFixture.numericPolicy))

        fixture.lesson.generate()

        assertThat(fixture.generated().getValue("numeric_policy")).isEqualTo(CalculationContentFixture.numericPolicy)
        assertThat(fixture.generated().getValue("fields").jsonArray[0].jsonObject.getValue("reference").jsonPrimitive.content)
            .isEqualTo("100.00")
    }

    @Test
    fun numericOnlyExercisePublishesWithoutAnAccountCatalogue() {
        val fixture = CalculationContentFixture(directory)
        fixture.author()
        Files.delete(fixture.lesson.source.resolve("de/accounts.json"))

        fixture.lesson.generate()

        assertThat(fixture.lesson.model().keys).doesNotContain("accounts")
        assertThat(fixture.generated().getValue("fields").jsonArray).hasSize(2)
    }

    @Test
    fun optionalFinalPostingUsesTheExistingPostingContractAndAccountContext() {
        val fixture = CalculationContentFixture(directory)
        fixture.author(CalculationContentFixture.with("posting", CalculationContentFixture.posting))

        fixture.lesson.generate()

        val posting = fixture.generated().getValue("posting").jsonObject
        assertThat(posting.getValue("duplicate_policy").jsonPrimitive.content).isEqualTo("reject")
        assertThat(posting.getValue("references").jsonArray.single().jsonObject.getValue("rows")).isEqualTo(
            Json.parseToJsonElement("""[{"account_id":"synthetic-a","side":"debit","amount":"900.00"},{"account_id":"synthetic-b","side":"credit","amount":"900.00"}]"""),
        )
        assertThat(posting.getValue("scoring").jsonObject.getValue("policy").jsonPrimitive.content).isEqualTo("posting_components")
        assertThat(fixture.lesson.model().getValue("accounts").jsonObject.getValue("accounts").jsonArray).hasSize(3)
    }

    @Test
    fun draftCalculationAppearsOnlyInPreviewWithoutPublishedSnapshots() {
        val fixture = CalculationContentFixture(directory)
        fixture.author()
        fixture.revisions.draft()

        fixture.lesson.generate(preview = true)

        listOf("de", "uk").forEach { language ->
            assertThat(fixture.lesson.page("practice", language, preview = true)).exists()
            assertThat(fixture.lesson.page("practice", language)).doesNotExist()
            assertThat(fixture.lesson.page("practice", language, preview = true).readText()).contains("CALC-PROMPT-$language")
        }
        assertThat(fixture.revisions.archiveFiles(fixture.lesson.source)).isEmpty()
        assertThat(fixture.revisions.archiveFiles(fixture.lesson.output)).isEmpty()
    }
}
