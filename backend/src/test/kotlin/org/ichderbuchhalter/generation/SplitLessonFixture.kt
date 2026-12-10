package org.ichderbuchhalter.generation

import io.restassured.path.xml.XmlPath
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.assertj.core.api.Assertions.assertThat
import org.ichderbuchhalter.content.main as generateSite
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.readText
import kotlin.io.path.writeText

/** Complete two-language lesson whose practice owns its review status, not the lesson title. */
internal class SplitLessonFixture(directory: Path) {
    val source: Path = directory.resolve("source")
    val output: Path = directory.resolve("site")

    init {
        val course = source.resolve("de").createDirectories()
        Files.copy(Path.of("src/test/fixtures/learning-site/de/accounts.json"), course.resolve("accounts.json"))
        course.resolve("lessons/first").createDirectories()
        listOf("de", "uk").forEach { language ->
            course.resolve("contents.$language.md").writeText("""
                ---
                курс: DE
                мова: $language
                назва: Split course
                план_рахунків: TEST-DE
                ---
                ## Split section
                - [Split lesson](lessons/first/theory.$language.md)
            """.trimIndent())
            file("theory", language).writeText("""
                ---
                мова: $language
                назва: Split lesson $language
                статус: перевірено
                час: 12
                ---
                ## Theory heading
                THEORY-ONLY-$language
            """.trimIndent().let(::withVerifiedLessonMetadata))
            file("practice", language).writeText("""
                ---
                мова: $language
                статус: перевірено
                ---
                ```practice
                тип: проведення
                назва: Split exercise $language
                умова: PRACTICE-ONLY-$language
                еталон:
                  дебет:
                    - рахунок: "1010"
                      сума: "600.00"
                  кредит:
                    - рахунок: "2020"
                      сума: "600.00"
                ```
            """.trimIndent().let(::withVerifiedExerciseMetadata))
        }
    }

    fun file(kind: String, language: String): Path = source.resolve("de/lessons/first/$kind.$language.md")

    fun generate(preview: Boolean = false) {
        generateSite(arrayOf(source.toString(), output.toString(), preview.toString()))
    }

    fun page(kind: String, language: String = "uk", preview: Boolean = false): Path =
        output.resolve("${if (preview) "preview/" else ""}courses/de/$language/first/$kind/index.html")

    fun html(kind: String, language: String = "uk"): XmlPath {
        val file = page(kind, language)
        assertThat(file).describedAs("Generated $kind page at the existing lesson URL").exists()
        return XmlPath(XmlPath.CompatibilityMode.HTML, file.readText())
    }

    fun model(language: String = "uk"): JsonObject {
        val payload = html("practice", language)
            .getString("**.find { it.name() == 'script' && it.@id == 'practice-models' }.text()")
        return Json.parseToJsonElement(payload).jsonArray.single().jsonObject
    }

    fun change(kind: String, language: String, transform: (String) -> String) {
        val path = file(kind, language)
        path.writeText(transform(path.readText()))
    }
}
