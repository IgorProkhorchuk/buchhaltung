package org.ichderbuchhalter.content

import kotlinx.serialization.json.*
import org.commonmark.node.AbstractVisitor
import org.commonmark.node.Link
import org.commonmark.node.Node
import java.nio.file.Path
import kotlin.io.path.readText

/** Validates the course glossary and resolves references from lesson Markdown before publication. */
internal class GlossaryCatalogue(private val course: SiteCourse, private val reader: AuthoringReader) {
    private val path = course.path.parent.resolve("glossary.json")
    private val data: JsonObject by lazy { located(path) { read() } }

    fun forLesson(lesson: SiteLesson, preview: Boolean): JsonObject? {
        val theory = links(lesson.body)
        val practice = lesson.exercises.flatMap { exercise ->
            val prompt = exercise.text(if (exercise["тип"] == "тест") "питання" else "умова")
            links(reader.parse(prompt))
        }
        if (theory.isEmpty() && practice.isEmpty()) return null
        val ids = data.getValue("terms").jsonArray.map { it.jsonObject.getValue("id").jsonPrimitive.content }.toSet()
        requireKnown(theory, ids, lesson.theoryPath)
        requireKnown(practice, ids, lesson.practicePath)
        located(path) {
            require(preview || data.getValue("review_status").jsonPrimitive.content == "verified") {
                "Публічний урок потребує перевіреного глосарію"
            }
        }
        return data
    }

    private fun read(): JsonObject {
        val source = Json.parseToJsonElement(path.readText()).jsonObject
        require(source.getValue("schema_version").jsonPrimitive.int == 1) { "Невідома схема глосарію" }
        require(source.getValue("kind").jsonPrimitive.content == "glossary") { "Потрібен глосарій" }
        require(source.getValue("track_id").jsonPrimitive.content == course.track.uppercase()) { "Інший напрям" }
        require(source.getValue("version").jsonPrimitive.int > 0) { "Редакція має бути додатною" }
        require(source.getValue("review_status").jsonPrimitive.content in setOf("draft", "in_review", "verified", "deprecated")) {
            "Невідомий review_status глосарію"
        }
        val terms = source.getValue("terms").jsonArray.map { it.jsonObject }
        val ids = terms.map {
            val id = it.getValue("id").jsonPrimitive
            require(id.isString && id.content.matches(Regex("[A-Za-z0-9]+(?:-[A-Za-z0-9]+)*"))) { "Некоректний ID терміна" }
            id.content
        }
        require(ids.distinct().size == ids.size) { "ID термінів повторюються" }
        terms.forEach { term ->
            require(term.getValue("original_language").jsonPrimitive.content == if (course.track == "de") "de" else "uk") {
                "original_language не відповідає системі обліку"
            }
            val original = term.getValue("original_term").jsonPrimitive
            require(original.isString && original.content.isNotBlank()) { "Потрібен непорожній original_term" }
            listOf("names", "definitions", "examples").forEach { requireTranslations(term, it) }
            if (term.getValue("no_exact_equivalent").jsonPrimitive.boolean) requireTranslations(term, "difference_explanation")
        }
        return source
    }

    private fun requireTranslations(term: JsonObject, field: String) {
        val values = term.getValue(field).jsonObject
        courseLanguages.getValue(course.track).forEach { language ->
            val value = values[language] as? JsonPrimitive
            require(value != null && value.isString && value.content.isNotBlank()) {
                "${term.getValue("id")}: немає $field мовою $language"
            }
        }
    }

    private fun links(node: Node): List<String> {
        val ids = mutableListOf<String>()
        node.accept(object : AbstractVisitor() {
            override fun visit(link: Link) {
                if (link.destination.startsWith("glossary:")) ids += link.destination.removePrefix("glossary:")
                visitChildren(link)
            }
        })
        return ids
    }

    private fun requireKnown(references: List<String>, ids: Set<String>, source: Path) = located(source) {
        references.forEach { require(it in ids) { "Невідомий термін глосарію: $it" } }
    }
}
