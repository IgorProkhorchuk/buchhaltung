package org.ichderbuchhalter.generation

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import java.nio.file.Path
import kotlin.io.path.readText

/** Optional authoring fields extend the existing single-reference posting syntax. */
internal class PostingOptionsFixture(directory: Path) {
    val revisions = ExerciseRevisionFixture(directory)
    val lesson = revisions.lesson

    fun author(alternatives: List<String> = emptyList(), options: String = "", primaryReference: String = primary) {
        listOf("de", "uk").forEach { language ->
            lesson.change("practice", language) { source ->
                val extra = if (alternatives.isEmpty()) "" else "альтернативні_еталони:\n" +
                    alternatives.joinToString("\n") { "  -\n" + it.prependIndent("    ") }
                source.substringBefore("еталон:") + "еталон:\n" + primaryReference.prependIndent("  ") +
                    "\n$extra\n$options\n```\n"
            }
        }
    }

    fun change(transform: (String) -> String) {
        listOf("de", "uk").forEach { lesson.change("practice", it, transform) }
    }

    fun specification(language: String = "uk"): JsonObject =
        lesson.model(language).getValue("exercise").jsonObject.getValue("specification").jsonObject

    fun assertRejectedWithoutChangingPublication(field: String, mutate: () -> Unit) {
        lesson.generate()
        val pages = listOf("de", "uk").associateWith { lesson.page("practice", it).readText() }
        val archive = revisions.archiveFiles(lesson.source)
        assertThat(archive).isNotEmpty()
        mutate()

        assertThatThrownBy { lesson.generate() }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("first/practice.").hasMessageContaining("Вправа 1")
            .hasMessageContaining(field)

        pages.forEach { (language, previous) -> assertThat(lesson.page("practice", language).readText()).isEqualTo(previous) }
        assertThat(revisions.archiveFiles(lesson.source)).isEqualTo(archive)
        assertThat(revisions.archiveFiles(lesson.output)).isEqualTo(archive)
    }

    companion object {
        val primary = """
            дебет:
              - рахунок: "1010"
                сума: "600.00"
            кредит:
              - рахунок: "2020"
                сума: "600.00"
        """.trimIndent()

        val alternative = primary.replace("1010", "3030").replace("600.00", "700.00")
    }
}
