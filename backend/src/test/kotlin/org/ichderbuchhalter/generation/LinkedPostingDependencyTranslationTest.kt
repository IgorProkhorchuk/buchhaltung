package org.ichderbuchhalter.generation

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.nio.file.Path

class LinkedPostingDependencyTranslationTest {
    @TempDir
    lateinit var directory: Path

    @ParameterizedTest
    @ValueSource(strings = ["source-row", "target-row", "expression", "follow-through"])
    fun translationsCannotPublishDifferentDependencyRulesOrModifyThePreviousPublication(case: String) {
        val fixture = LinkedPostingDependencyFixture(directory)
        fixture.content.author()
        fixture.content.lesson.generate()
        val previous = fixture.publication()
        val archive = fixture.content.revisions.archiveFiles(fixture.content.lesson.source)
        fixture.author()
        fixture.content.lesson.change("practice", "uk") { source ->
            when (case) {
                "source-row" -> source.replace("\"reference_row\":0", "\"reference_row\":1")
                "target-row" -> source.replace("\"target_row\":0", "\"target_row\":temporary")
                    .replace("\"target_row\":1", "\"target_row\":0")
                    .replace("\"target_row\":temporary", "\"target_row\":1")
                "expression" -> source.replace(LinkedPostingDependencyFixture.stepAmount, """{"constant":"2000.00"}""")
                "follow-through" -> source.replace("follow_through: submitted_dependencies", "follow_through: none")
                else -> error("Unknown translation defect: $case")
            }
        }

        assertThatThrownBy { fixture.content.lesson.generate() }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("first").hasMessageContaining("переклад")

        assertThat(fixture.publication()).isEqualTo(previous)
        assertThat(fixture.content.revisions.archiveFiles(fixture.content.lesson.source)).isEqualTo(archive)
        assertThat(fixture.content.revisions.archiveFiles(fixture.content.lesson.output)).isEqualTo(archive)
    }
}
