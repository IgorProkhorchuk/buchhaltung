package org.ichderbuchhalter.generation

import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.nio.file.Path
import kotlin.io.path.readText

class LinkedPostingDependencyGenerationTest {
    @TempDir
    lateinit var directory: Path

    @ParameterizedTest
    @ValueSource(strings = ["fixed", "unordered"])
    fun numericDependenciesReachTheTrainerWithStableStepAndReferenceRowIdentities(chronology: String) {
        val fixture = LinkedPostingDependencyFixture(directory)
        fixture.author(chronology = chronology)

        fixture.content.lesson.generate()

        val specification = fixture.content.specification()
        assertThat(specification.getValue("follow_through").jsonPrimitive.content)
            .isEqualTo("submitted_dependencies")
        assertThat(specification.getValue("chronology").jsonPrimitive.content).isEqualTo(chronology)
        val steps = specification.getValue("steps").jsonArray.map { it.jsonObject }
        assertThat(steps.map { it.getValue("id").jsonPrimitive.content }).containsExactly("cash-out", "bank-in")
        assertThat(steps[0]["dependencies"]).isNull()
        assertThat(fixture.generatedDependencies()).isEqualTo(
            LinkedPostingDependencyFixture.expectedDependencies(LinkedPostingDependencyFixture.stepAmount),
        )
        assertThat(specification.getValue("scoring").jsonObject.getValue("policy").jsonPrimitive.content)
            .isEqualTo("sum_children")
    }

    @ParameterizedTest
    @ValueSource(strings = ["constant", "add", "subtract", "multiply", "divide", "round"])
    fun allowedExpressionsKeepTheirDecimalStringsArgumentsAndExplicitRounding(operation: String) {
        val fixture = LinkedPostingDependencyFixture(directory)
        val expression = expression(operation)
        fixture.author(expression)

        fixture.content.lesson.generate()

        assertThat(fixture.generatedDependencies())
            .isEqualTo(LinkedPostingDependencyFixture.expectedDependencies(expression))
    }

    @Test
    fun translationsPreserveDependenciesAndRevisionWhileKeepingTheirOwnPrompt() {
        val fixture = LinkedPostingDependencyFixture(directory)
        fixture.author()

        fixture.content.lesson.generate()

        val uk = fixture.content.exercise("uk")
        val de = fixture.content.exercise("de")
        listOf("id", "revision", "specification").forEach { assertThat(de.getValue(it)).isEqualTo(uk.getValue(it)) }
        assertThat(fixture.generatedDependencies("de")).isEqualTo(fixture.generatedDependencies("uk"))
        assertThat(de.getValue("prompt").jsonObject.getValue("de").jsonPrimitive.content)
            .isEqualTo("Buche die zwei Schritte getrennt.")
        assertThat(uk.getValue("prompt").jsonObject.getValue("uk").jsonPrimitive.content)
            .isEqualTo("Відобрази два етапи окремо.")
    }

    @Test
    fun numericDependenciesAreArchivedAndChangingTheirSourceCreatesANewImmutableRevision() {
        val fixture = LinkedPostingDependencyFixture(directory)
        fixture.author()
        fixture.content.lesson.generate()
        val revisions = fixture.content.revisions
        val previousRevision = revisions.revision()
        val previousSnapshot = revisions.archive(fixture.content.lesson.source, previousRevision).readText()
        val expression = LinkedPostingDependencyFixture.stepAmount.replace("\"reference_row\":0", "\"reference_row\":1")
        fixture.author(expression)

        fixture.content.lesson.generate()

        val currentRevision = revisions.revision()
        assertThat(currentRevision).isNotEqualTo(previousRevision)
        listOf(fixture.content.lesson.source, fixture.content.lesson.output).forEach { root ->
            assertThat(revisions.archive(root, previousRevision).readText()).isEqualTo(previousSnapshot)
            val archived = revisions.snapshot(root, currentRevision).getValue("exercise").jsonObject
            assertThat(archived.getValue("specification")).isEqualTo(fixture.content.specification())
        }
        val freshOutput = revisions.buildFromSourceCheckout(directory.resolve("fresh-checkout"))
        listOf(previousRevision, currentRevision).forEach { revision ->
            assertThat(revisions.snapshot(freshOutput, revision))
                .isEqualTo(revisions.snapshot(fixture.content.lesson.source, revision))
        }
    }

    private fun expression(operation: String): String {
        val source = LinkedPostingDependencyFixture.stepAmount
        return when (operation) {
            "constant" -> """{"constant":"2000.00"}"""
            "round" -> """{"op":"round","args":[$source],"scale":2,"rounding":"half_up"}"""
            "divide" -> """{"op":"divide","args":[$source,{"constant":"1"}],"scale":8,"rounding":"half_up"}"""
            "add", "subtract" -> """{"op":"$operation","args":[$source,{"constant":"0.00"}]}"""
            "multiply" -> """{"op":"multiply","args":[$source,{"constant":"1"}]}"""
            else -> error("Unknown expression case: $operation")
        }
    }
}
