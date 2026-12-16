package org.ichderbuchhalter.generation

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.nio.file.Path

class LinkedPostingDependencyValidationTest {
    @TempDir
    lateinit var directory: Path

    @ParameterizedTest
    @ValueSource(strings = [
        "unknown-step", "self-reference", "negative-source-row", "missing-source-row",
        "negative-target-row", "missing-target-row", "duplicate-target-row",
        "unknown-operation", "wrong-arity", "invalid-decimal", "ambiguous-expression",
        "missing-division-scale", "invalid-rounding", "division-by-zero",
    ])
    fun invalidDependenciesReportTheirOwningStepAndPreserveThePublishedSiteAndArchive(case: String) {
        val fixture = LinkedPostingDependencyFixture(directory)
        fixture.content.author()
        fixture.content.lesson.generate()
        val previous = fixture.publication()
        val revisions = fixture.content.revisions
        val archive = revisions.archiveFiles(fixture.content.lesson.source)
        assertThat(archive).isNotEmpty()
        fixture.author(dependencies = invalidDependencies(case))

        assertThatThrownBy { fixture.content.lesson.generate() }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("first/practice.").hasMessageContaining("Вправа 1")
            .hasMessageContaining("bank-in").hasMessageContaining("dependencies")

        assertThat(fixture.publication()).isEqualTo(previous)
        assertThat(revisions.archiveFiles(fixture.content.lesson.source)).isEqualTo(archive)
        assertThat(revisions.archiveFiles(fixture.content.lesson.output)).isEqualTo(archive)
    }

    @Test
    fun aReferenceToALaterStepIsRejectedWithoutReplacingThePreviousPublication() {
        val fixture = LinkedPostingDependencyFixture(directory)
        fixture.content.author()
        fixture.content.lesson.generate()
        val previous = fixture.publication()
        val archive = fixture.content.revisions.archiveFiles(fixture.content.lesson.source)
        fixture.author()
        fixture.content.change { source ->
            // Move the entire dependent block before its prerequisite, keeping unique IDs.
            val first = source.indexOf("  - id: cash-out")
            val second = source.indexOf("  - id: bank-in")
            val end = source.indexOf("\nпідказка:", second)
            source.substring(0, first) + source.substring(second, end) + "\n" +
                source.substring(first, second).trimEnd() + source.substring(end)
        }

        assertThatThrownBy { fixture.content.lesson.generate() }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("bank-in").hasMessageContaining("dependencies")

        assertThat(fixture.publication()).isEqualTo(previous)
        assertThat(fixture.content.revisions.archiveFiles(fixture.content.lesson.source)).isEqualTo(archive)
        assertThat(fixture.content.revisions.archiveFiles(fixture.content.lesson.output)).isEqualTo(archive)
    }

    private fun invalidDependencies(case: String): String {
        val source = LinkedPostingDependencyFixture.stepAmount
        val expression = when (case) {
            "unknown-step" -> source.replace("cash-out", "missing-document")
            "self-reference" -> source.replace("cash-out", "bank-in")
            "negative-source-row" -> source.replace("\"reference_row\":0", "\"reference_row\":-1")
            "missing-source-row" -> source.replace("\"reference_row\":0", "\"reference_row\":2")
            "unknown-operation" -> """{"op":"eval","args":[{"constant":"2000.00"}]}"""
            "wrong-arity" -> """{"op":"add","args":[$source]}"""
            "invalid-decimal" -> """{"constant":"not-a-number"}"""
            "ambiguous-expression" -> """{"constant":"2000.00","step_amount":{"step_id":"cash-out","reference_row":0}}"""
            "missing-division-scale" -> """{"op":"divide","args":[$source,{"constant":"1"}],"rounding":"half_up"}"""
            "invalid-rounding" -> """{"op":"round","args":[$source],"scale":2,"rounding":"truncate"}"""
            "division-by-zero" -> """{"op":"divide","args":[$source,{"constant":"0"}],"scale":8,"rounding":"half_up"}"""
            "negative-target-row", "missing-target-row", "duplicate-target-row" -> source
            else -> error("Unknown dependency defect: $case")
        }
        val dependencies = LinkedPostingDependencyFixture.dependencies(expression)
        return when (case) {
            "negative-target-row" -> dependencies.replace("\"target_row\":0", "\"target_row\":-1")
            "missing-target-row" -> dependencies.replace("\"target_row\":0", "\"target_row\":2")
            "duplicate-target-row" -> dependencies.replace("\"target_row\":1", "\"target_row\":0")
            else -> dependencies
        }
    }
}
