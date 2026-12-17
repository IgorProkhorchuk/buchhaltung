package org.ichderbuchhalter.generation

import kotlinx.serialization.json.*
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.io.path.writeText

/** Synthetic document data authored through Markdown; no document parser or validator substitute. */
internal class DocumentContentFixture(directory: Path) {
    val revisions = ExerciseRevisionFixture(directory)
    val lesson = revisions.lesson

    fun author(language: String? = null, transform: (JsonObject) -> JsonObject = { it }) {
        (language?.let(::listOf) ?: listOf("de", "uk")).forEach { locale ->
            val source = transform(source(locale))
            val body = "тип: аналіз документа\nназва: DOCUMENT-$locale\nумова: DOCUMENT-PROMPT-$locale\n" +
                source.entries.joinToString("\n") { (key, value) -> "$key: $value" } +
                "\nпідказка: HINT-$locale\nпояснення: SOLUTION-$locale\n"
            lesson.file("practice", locale).writeText(
                "---\nмова: $locale\nстатус: перевірено\n---\n\n```practice\n" +
                    withVerifiedExerciseMetadata(body) + "```\n",
            )
        }
    }

    fun exercise(language: String = "uk") = lesson.model(language).getValue("exercise").jsonObject
    fun specification(language: String = "uk") = exercise(language).getValue("specification").jsonObject

    fun publication(): Map<String, String> = Files.walk(lesson.output).use { paths ->
        paths.filter { Files.isRegularFile(it) }.toList().associate {
            lesson.output.relativize(it).toString() to it.readText()
        }
    }

    companion object {
        fun notice(language: String) = if (language == "de") "Musterbeleg – nicht für die reale Buchführung"
            else "Навчальний документ — не для реального обліку"

        fun source(language: String = "uk"): JsonObject = Json.parseToJsonElement("""
            {
              "document":{"id":"sample-document","template":"bank_statement","notice":${JsonPrimitive(notice(language))},
                "fields":[
                  {"id":"date","label":"FIELD-date-$language","value":"VALUE-date-$language"},
                  {"id":"description","label":"FIELD-description-$language","value":"VALUE-description-$language"}
                ]},
              "questions":[
                {"id":"method","label":"QUESTION-method-$language",
                 "options":[{"id":"bank","label":"OPTION-bank-$language"},{"id":"cash","label":"OPTION-cash-$language"}],
                 "reference":["bank"],"document_field_ids":["description"]},
                {"id":"evidence","label":"QUESTION-evidence-$language",
                 "options":[{"id":"bank","label":"OPTION-evidence-bank-$language"},{"id":"cash","label":"OPTION-evidence-cash-$language"}],
                 "reference":["bank","cash"],"document_field_ids":["date","description"]}
              ],
              "posting":{"еталон":{
                "дебет":[{"рахунок":"1010","сума":"200.00"}],
                "кредит":[{"рахунок":"2020","сума":"200.00"}]}},
              "scoring":{"policy":"sum_children","question_points":1}
            }
        """.trimIndent()).jsonObject

        fun strings(vararg values: String) = JsonArray(values.map(::JsonPrimitive))
        fun document(source: JsonObject, change: (JsonObject) -> JsonObject) =
            JsonObject(source + ("document" to change(source.getValue("document").jsonObject)))
        fun question(source: JsonObject, index: Int = 0, change: (JsonObject) -> JsonObject) = item(source, "questions", index, change)
        fun field(source: JsonObject, index: Int = 0, change: (JsonObject) -> JsonObject) =
            document(source) { item(it, "fields", index, change) }
        fun option(source: JsonObject, index: Int = 0, change: (JsonObject) -> JsonObject) =
            question(source) { item(it, "options", index, change) }

        private fun item(source: JsonObject, key: String, index: Int, change: (JsonObject) -> JsonObject): JsonObject {
            val items = source.getValue(key).jsonArray.toMutableList()
            items[index] = change(items[index].jsonObject)
            return JsonObject(source + (key to JsonArray(items)))
        }
    }
}
