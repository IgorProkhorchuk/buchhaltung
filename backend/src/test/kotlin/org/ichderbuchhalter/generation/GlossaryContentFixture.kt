package org.ichderbuchhalter.generation

import kotlinx.serialization.json.*
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.io.path.writeText

/** A reviewed synthetic glossary linked from both theory and the exercise prompt. */
internal class GlossaryContentFixture(directory: Path) {
    val revisions = ExerciseRevisionFixture(directory)
    val lesson = revisions.lesson
    val glossary: Path = lesson.source.resolve("de/glossary.json")

    init {
        glossary.writeText("""
            {
              "schema_version": 1, "kind": "glossary", "track_id": "DE", "version": 1,
              "review_status": "verified",
              "terms": [{
                "id": "de-transit", "original_language": "de", "original_term": "Geldtransit",
                "names": {"de": "Geldtransit", "uk": "Кошти в дорозі"},
                "definitions": {"de": "DE-DEFINITION", "uk": "UK-DEFINITION"},
                "examples": {"de": "DE-EXAMPLE", "uk": "UK-EXAMPLE"},
                "no_exact_equivalent": true,
                "difference_explanation": {"de": "DE-DIFFERENCE", "uk": "UK-DIFFERENCE"}
              }]
            }
        """.trimIndent())
        listOf("de", "uk").forEach { language ->
            lesson.change("theory", language) { "$it\n\n[TERM-$language](glossary:de-transit)\n" }
            lesson.change("practice", language) {
                it.replace("умова: PRACTICE-ONLY-$language", "умова: \"[TERM-$language](glossary:de-transit)\"")
            }
        }
    }

    fun changeGlossary(transform: (JsonObject) -> JsonObject) {
        glossary.writeText(transform(Json.parseToJsonElement(glossary.readText()).jsonObject).toString())
    }

    fun changeTerm(transform: (JsonObject) -> JsonObject) = changeGlossary { data ->
        JsonObject(data + ("terms" to JsonArray(data.getValue("terms").jsonArray.map { transform(it.jsonObject) })))
    }

    fun model(kind: String, language: String, preview: Boolean = false): JsonObject {
        val source = lesson.page(kind, language, preview).readText()
        val html = io.restassured.path.xml.XmlPath(io.restassured.path.xml.XmlPath.CompatibilityMode.HTML, source)
        assertThat(html.getList<String>("**.findAll { it.name() == 'script' }.@id"))
            .describedAs("$kind/$language must supply the glossary card data").contains("glossary-model")
        val payload = html.getString("**.find { it.name() == 'script' && it.@id == 'glossary-model' }.text()")
        assertThat(payload).describedAs("$kind/$language must supply the glossary card data").isNotBlank()
        return Json.parseToJsonElement(payload).jsonObject
    }

    fun assertRejected(field: String, mutate: () -> Unit) {
        lesson.generate()
        val pages = listOf("theory", "practice").flatMap { kind ->
            listOf("de", "uk").map { language -> lesson.page(kind, language) }
        }.associateWith { it.readText() }
        val archive = revisions.archiveFiles(lesson.source)
        mutate()

        assertThatThrownBy { lesson.generate() }
            .isInstanceOf(IllegalArgumentException::class.java).hasMessageContaining(field)

        pages.forEach { (page, previous) -> assertThat(page.readText()).isEqualTo(previous) }
        assertThat(revisions.archiveFiles(lesson.source)).isEqualTo(archive)
        assertThat(revisions.archiveFiles(lesson.output)).isEqualTo(archive)
    }
}
