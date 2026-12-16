package org.ichderbuchhalter.generation

import kotlinx.serialization.json.*
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.io.path.writeText

/** Synthetic ledger: transfer 200 A→B, then 100 B→A; no national accounting rule is asserted. */
internal class FullCycleContentFixture(directory: Path) {
    val revisions = ExerciseRevisionFixture(directory)
    val lesson = revisions.lesson

    fun author(specification: JsonObject = sourceSpecification, language: String? = null) {
        (language?.let(::listOf) ?: listOf("de", "uk")).forEach { locale ->
            val fields = specification.toMutableMap()
            fields["operations"] = JsonArray(specification.getValue("operations").jsonArray.map { operation ->
                JsonObject(operation.jsonObject + ("prompt" to JsonPrimitive("OP-${operation.jsonObject.getValue("id").jsonPrimitive.content}-$locale")))
            })
            val body = "тип: повний цикл\nназва: CYCLE-$locale\nумова: CYCLE-PROMPT-$locale\n" +
                fields.entries.joinToString("\n") { (key, value) -> "$key: $value" } +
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
        fun line(account: String, side: String, amount: String): JsonObject = buildJsonObject {
            put("account_id", account)
            put("side", side)
            put("amount", amount)
        }

        fun closing(account: String, debit: String, credit: String, side: String, amount: String): JsonObject =
            buildJsonObject {
                put("account_id", account)
                put("debit_turnover", debit)
                put("credit_turnover", credit)
                put("balance", line(account, side, amount))
            }

        fun operation(id: String, debit: String, credit: String, amount: String): JsonObject = buildJsonObject {
            put("id", id)
            putJsonObject("posting") {
                putJsonObject("еталон") {
                    listOf("дебет" to debit, "кредит" to credit).forEach { (side, account) ->
                        putJsonArray(side) {
                            addJsonObject {
                                put("рахунок", account)
                                put("сума", amount)
                            }
                        }
                    }
                }
            }
        }

        val sourceSpecification: JsonObject = buildJsonObject {
            put("opening", JsonArray(listOf(line("synthetic-a", "debit", "1000.00"),
                line("synthetic-b", "debit", "0.00"), line("synthetic-c", "credit", "1000.00"))))
            put("operations", JsonArray(listOf(operation("out", "2020", "1010", "200.00"),
                operation("back", "1010", "2020", "100.00"))))
            put("closing_reference", JsonArray(listOf(
                closing("synthetic-a", "100.00", "200.00", "debit", "900.00"),
                closing("synthetic-b", "200.00", "100.00", "debit", "100.00"),
                closing("synthetic-c", "0.00", "0.00", "credit", "1000.00"))))
            put("balance_reference", JsonArray(listOf(line("synthetic-a", "debit", "900.00"),
                line("synthetic-b", "debit", "100.00"), line("synthetic-c", "credit", "1000.00"))))
            put("follow_through", "ledger_from_submitted_postings")
            putJsonObject("scoring") {
                put("policy", "cycle_components")
                listOf("opening_balance_points", "turnover_points", "closing_balance_points", "final_balance_points")
                    .forEach { put(it, 1) }
            }
        }

        fun withField(key: String, value: JsonElement): JsonObject = JsonObject(sourceSpecification + (key to value))

        fun closedCycle(): JsonObject = JsonObject(sourceSpecification + mapOf(
            "operations" to JsonArray(listOf(operation("out", "2020", "1010", "200.00"),
                operation("back", "1010", "2020", "200.00"))),
            "closing_reference" to JsonArray(listOf(
                closing("synthetic-a", "200.00", "200.00", "debit", "1000.00"),
                closing("synthetic-b", "200.00", "200.00", "debit", "0.00"),
                closing("synthetic-c", "0.00", "0.00", "credit", "1000.00"))),
            "balance_reference" to sourceSpecification.getValue("opening"),
            "must_close_account_ids" to JsonArray(listOf(JsonPrimitive("synthetic-b"))),
        ))
    }
}
