package org.ichderbuchhalter.generation

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.ichderbuchhalter.content.main as generateSite
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.readText
import kotlin.io.path.writeText

class ContentGenerationValidationTest {
    @TempDir
    lateinit var directory: Path

    @ParameterizedTest
    @CsvSource("unknown-account, Невідомий рахунок 9090", "unbalanced, Суми еталона не збігаються")
    fun invalidPostingReportsItsSourceAndLeavesThePreviousSiteIntact(mutation: String, message: String) {
        val source = copySource()
        val output = directory.resolve("site")
        generateSite(arrayOf(source.toString(), output.toString(), "false"))
        val page = output.resolve("courses/de/uk/first/theory/index.html")
        val previous = page.readText()
        changeLessons(source) {
            when (mutation) {
                "unknown-account" -> it.replace("\"1010\"", "\"9090\"")
                else -> it.replaceFirst("сума: \"600.00\"", "сума: \"500.00\"")
            }
        }

        assertThatThrownBy { generateSite(arrayOf(source.toString(), output.toString(), "false")) }
            .hasMessageContaining("first/practice.").hasMessageContaining("Вправа 1").hasMessageContaining(message)
        assertThat(page.readText()).isEqualTo(previous)
    }

    @Test
    fun anUnreviewedTranslationKeepsTheWholeLessonOutOfPublicArtifacts() {
        val source = copySource()
        val file = source.resolve("de/lessons/first/theory.uk.md")
        file.writeText(file.readText().replace("статус: перевірено", "статус: чернетка"))
        val output = directory.resolve("site")

        generateSite(arrayOf(source.toString(), output.toString(), "false"))

        listOf("de", "uk").forEach { language ->
            assertThat(output.resolve("courses/de/$language/first/theory/index.html")).doesNotExist()
            assertThat(output.resolve("courses/de/$language/contents/index.html").readText())
                .doesNotContain("/$language/first/")
        }
    }

    @Test
    fun rebuildingForProductionRemovesPreviouslyGeneratedPreviews() {
        val source = copySource()
        val output = directory.resolve("site")
        generateSite(arrayOf(source.toString(), output.toString(), "true"))
        assertThat(output.resolve("preview/courses/de/uk/draft/theory/index.html")).exists()

        generateSite(arrayOf(source.toString(), output.toString(), "false"))

        assertThat(output.resolve("preview")).doesNotExist()
        assertThat(output.resolve("courses/de/uk/first/theory/index.html")).exists()
    }

    private fun copySource(): Path {
        val source = Path.of("src/test/fixtures/learning-site").toAbsolutePath()
        val target = directory.resolve("source")
        Files.walk(source).use { paths -> paths.forEach { path ->
            val destination = target.resolve(source.relativize(path))
            if (Files.isDirectory(path)) destination.createDirectories() else Files.copy(path, destination)
        } }
        return target
    }

    private fun changeLessons(source: Path, change: (String) -> String) {
        listOf("de", "uk").forEach { language ->
            val file = source.resolve("de/lessons/first/practice.$language.md")
            file.writeText(change(file.readText()))
        }
    }
}
