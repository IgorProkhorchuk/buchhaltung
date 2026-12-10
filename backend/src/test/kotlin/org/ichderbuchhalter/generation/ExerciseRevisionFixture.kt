package org.ichderbuchhalter.generation

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.assertj.core.api.Assertions.assertThat
import org.ichderbuchhalter.content.main as generateSite
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.readText

/** Git-owned snapshots are inputs to a fresh build, independent of previous build outputs. */
internal class ExerciseRevisionFixture(directory: Path) {
    val lesson = SplitLessonFixture(directory)

    init {
        listOf("de", "uk").forEach { language ->
            lesson.change("practice", language) {
                it.substringBeforeLast("```") + """
                    підказка: HINT-$language
                    пояснення: SOLUTION-$language
                    помилки:
                      wrong_amount: AMOUNT-$language
                """.trimIndent() + "\n```\n"
            }
        }
    }

    fun revision(): String = lesson.model().getValue("exercise").jsonObject
        .getValue("revision").jsonPrimitive.content

    fun archive(root: Path, revision: String): Path =
        root.resolve("exercise-revisions/DE/first-ex1/$revision.json")

    fun snapshot(root: Path, revision: String): JsonObject {
        val file = archive(root, revision)
        assertThat(file).describedAs("Addressable exercise revision, including its original reference: $file").exists()
        return Json.parseToJsonElement(file.readText()).jsonObject
    }

    fun changeAmount(amount: String) {
        listOf("de", "uk").forEach { language ->
            lesson.change("practice", language) { it.replace("600.00", amount) }
        }
    }

    fun draft() {
        listOf("de", "uk").forEach { language ->
            lesson.change("practice", language) { it.replace("статус: перевірено", "статус: чернетка") }
        }
    }

    fun archiveFiles(root: Path): Map<String, String> {
        val archive = root.resolve("exercise-revisions")
        if (!Files.exists(archive)) return emptyMap()
        return Files.walk(archive).use { paths ->
            paths.filter { Files.isRegularFile(it) }.toList()
                .associate { archive.relativize(it).toString() to it.readText() }
        }
    }

    fun buildFromSourceCheckout(directory: Path): Path {
        val source = directory.resolve("content").createDirectories()
        Files.walk(lesson.source).use { paths -> paths.forEach { path ->
            val target = source.resolve(lesson.source.relativize(path))
            if (Files.isDirectory(path)) target.createDirectories() else Files.copy(path, target)
        } }
        val output = directory.resolve("site")
        generateSite(arrayOf(source.toString(), output.toString(), "false"))
        return output
    }
}
