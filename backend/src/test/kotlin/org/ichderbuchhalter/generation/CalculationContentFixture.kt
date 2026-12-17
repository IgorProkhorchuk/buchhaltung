package org.ichderbuchhalter.generation

import kotlinx.serialization.json.*
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.io.path.writeText

/** Authors synthetic arithmetic through Markdown; contains no formula evaluator or generator substitute. */
internal class CalculationContentFixture(directory: Path) {
    val revisions = ExerciseRevisionFixture(directory)
    val lesson = revisions.lesson

    fun author(source: JsonObject = specification, language: String? = null) {
        (language?.let(::listOf) ?: listOf("de", "uk")).forEach { locale ->
            val fields = source["fields"]?.let { values ->
                JsonArray(values.jsonArray.map { value ->
                    val field = value.jsonObject
                    if ("label" in field) field else
                        JsonObject(field + ("label" to JsonPrimitive("FIELD-${field.getValue("id").jsonPrimitive.content}-$locale")))
                })
            }
            val localized = if (fields == null) source else JsonObject(source + ("fields" to fields))
            val body = "тип: розрахунок\nназва: CALC-$locale\nумова: CALC-PROMPT-$locale\n" +
                localized.entries.joinToString("\n") { (key, value) -> "$key: $value" } +
                "\nпідказка: HINT-$locale\nпояснення: SOLUTION-$locale\n"
            lesson.file("practice", locale).writeText(
                "---\nмова: $locale\nстатус: перевірено\n---\n\n```practice\n" +
                    withVerifiedExerciseMetadata(body) + "```\n",
            )
        }
    }

    fun exercise(language: String = "uk") = lesson.model(language).getValue("exercise").jsonObject
    fun generated(language: String = "uk") = exercise(language).getValue("specification").jsonObject

    fun publication(): Map<String, String> = Files.walk(lesson.output).use { paths ->
        paths.filter { Files.isRegularFile(it) }.toList().associate {
            lesson.output.relativize(it).toString() to it.readText()
        }
    }

    companion object {
        fun json(value: String) = Json.parseToJsonElement(value).jsonObject
        val discount = json("""{"op":"round","args":[{"op":"multiply","args":[{"parameter":"base"},{"parameter":"rate"}]}],"scale":2,"rounding":"half_up"}""")
        val payable = json("""{"op":"subtract","args":[{"parameter":"base"},{"answer":"discount"}]}""")
        fun field(id: String, reference: String, formula: JsonObject, kind: String = "money", scale: Int? = null) =
            buildJsonObject {
                put("id", id)
                put("input_kind", kind)
                put("reference", reference)
                put("formula", formula)
                if (scale != null) put("scale", scale)
            }

        val specification = buildJsonObject {
            put("parameters", json("""{"base":"1000.00","rate":"0.10"}"""))
            put("fields", JsonArray(listOf(field("discount", "100.00", discount), field("payable", "900.00", payable))))
            put("follow_through", "submitted_dependencies")
            put("scoring", json("""{"policy":"per_field","points":1}"""))
        }
        val posting = json("""{"еталон":{"дебет":[{"рахунок":"1010","сума":"900.00"}],"кредит":[{"рахунок":"2020","сума":"900.00"}]}}""")
        val numericPolicy = json("""{"rounding":"half_up","scale":2,"round_at":"final","tolerance":"0.01"}""")

        fun with(key: String, value: JsonElement) = JsonObject(specification + (key to value))
        fun first(key: String, value: JsonElement): JsonObject {
            val fields = specification.getValue("fields").jsonArray.toMutableList()
            fields[0] = JsonObject(fields[0].jsonObject + (key to value))
            return with("fields", JsonArray(fields))
        }
        fun single(reference: String, formula: JsonObject, kind: String = "money", scale: Int? = null) =
            with("fields", JsonArray(listOf(field("result", reference, formula, kind, scale))))
    }
}
