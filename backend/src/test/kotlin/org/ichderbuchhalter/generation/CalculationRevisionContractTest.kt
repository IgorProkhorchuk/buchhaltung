package org.ichderbuchhalter.generation

import kotlinx.serialization.json.*
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.readText

class CalculationRevisionContractTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun publishedRevisionArchivesLocalizedLabelsFormulasHelpAndOptionalPostingContext() {
        val fixture = CalculationContentFixture(directory)
        fixture.author(CalculationContentFixture.with("posting", CalculationContentFixture.posting))

        fixture.lesson.generate()

        val revision = fixture.revisions.revision()
        listOf(fixture.lesson.source, fixture.lesson.output).forEach { root ->
            val snapshot = fixture.revisions.snapshot(root, revision)
            val exercise = snapshot.getValue("exercise").jsonObject
            assertThat(exercise.getValue("type").jsonPrimitive.int).isEqualTo(6)
            val fields = exercise.getValue("specification").jsonObject.getValue("fields").jsonArray
            assertThat(fields[0].jsonObject.getValue("formula")).isEqualTo(CalculationContentFixture.discount)
            val labels = fields[0].jsonObject.getValue("label").jsonObject
            assertThat(labels.keys).containsExactlyInAnyOrder("de", "uk")
            listOf("de", "uk").forEach { language ->
                assertThat(labels.getValue(language).jsonPrimitive.content).isEqualTo("FIELD-discount-$language")
                assertThat(exercise.getValue("solution_explanation").jsonObject.getValue(language).jsonPrimitive.content)
                    .isEqualTo("SOLUTION-$language")
            }
            assertThat(exercise.getValue("specification").jsonObject.getValue("posting"))
                .isEqualTo(fixture.generated().getValue("posting"))
            assertThat(snapshot.getValue("accounts")).isEqualTo(fixture.lesson.model().getValue("accounts"))
        }
    }

    @Test
    fun changedFormulaCreatesANewRevisionAndFreshBuildRetainsBothOriginalContracts() {
        val fixture = CalculationContentFixture(directory)
        fixture.author()
        fixture.lesson.generate()
        val old = fixture.revisions.revision()
        val original = fixture.revisions.archive(fixture.lesson.source, old).readText()
        fixture.author(CalculationContentFixture.first("formula", CalculationExpressions.valid("add")))

        fixture.lesson.generate()

        val current = fixture.revisions.revision()
        assertThat(current).isNotEqualTo(old)
        val output = fixture.revisions.buildFromSourceCheckout(directory.resolve("fresh"))
        listOf(fixture.lesson.source, fixture.lesson.output, output).forEach { root ->
            assertThat(fixture.revisions.archive(root, old).readText()).isEqualTo(original)
            val snapshot = fixture.revisions.snapshot(root, current).getValue("exercise").jsonObject
            assertThat(snapshot.getValue("specification").jsonObject.getValue("fields").jsonArray[0]
                .jsonObject.getValue("formula")).isEqualTo(CalculationExpressions.valid("add"))
        }
    }
}
