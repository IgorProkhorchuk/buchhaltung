package org.ichderbuchhalter.generation

import io.restassured.path.xml.XmlPath
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.assertj.core.api.Assertions.assertThat
import org.ichderbuchhalter.content.main as generateSite
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.readText
import kotlin.io.path.writeText

/** A choice-only course needs no account catalogue; authored correct flags determine the selection mode. */
internal class ChoiceContentFixture(private val directory: Path) {
    fun generate(multiple: Boolean): Path {
        val source = directory.resolve("source")
        val lessons = source.resolve("de/lessons/choice").createDirectories()
        listOf("de", "uk").forEach { language ->
            source.resolve("de/contents.$language.md").writeText("""
                ---
                курс: DE
                мова: $language
                назва: Choice fixture
                ---

                ## Choice section

                - [Choice lesson](lessons/choice/theory.$language.md)
            """.trimIndent())
            lessons.resolve("theory.$language.md").writeText("""
                ---
                мова: $language
                назва: Choice lesson
                статус: перевірено
                ---

                ## Theory

                Synthetic theory for the choice fixture.
            """.trimIndent().let(::withVerifiedLessonMetadata))
            lessons.resolve("practice.$language.md").writeText(practice(language, multiple))
        }
        val output = directory.resolve("site")
        generateSite(arrayOf(source.toString(), output.toString(), "false"))
        return output
    }

    fun model(output: Path, language: String): JsonObject {
        val file = output.resolve("courses/de/$language/choice/practice/index.html")
        assertThat(file).describedAs("Practice page for an authored choice exercise").exists()
        val page = XmlPath(XmlPath.CompatibilityMode.HTML, file.readText())
        val payload = page.getString("**.find { it.name() == 'script' && it.@id == 'practice-models' }.text()")
        return Json.parseToJsonElement(payload).jsonArray.single().jsonObject
    }

    private fun practice(language: String, multiple: Boolean): String {
        val labels = if (language == "uk") listOf("Варіант А", "Варіант Б", "Варіант В")
            else listOf("Antwort A", "Antwort B", "Antwort C")
        return """
            ---
            мова: $language
            статус: перевірено
            ---

            ```practice
            тип: тест
            питання: Choose the reference answers.
            варіанти:
              - текст: ${labels[0]}
                правильно: так
              - текст: ${labels[1]}
                правильно: ні
              - текст: ${labels[2]}
                правильно: ${if (multiple) "так" else "ні"}
            ```
        """.trimIndent().let(::withVerifiedExerciseMetadata)
    }
}
