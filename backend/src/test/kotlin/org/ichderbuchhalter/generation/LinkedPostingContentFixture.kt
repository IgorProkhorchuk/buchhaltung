package org.ichderbuchhalter.generation

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import java.nio.file.Path
import kotlin.io.path.writeText

/** Type 4 composes the existing posting authoring syntax under the contract's steps/posting fields. */
internal class LinkedPostingContentFixture(directory: Path) {
    val revisions = ExerciseRevisionFixture(directory)
    val lesson = revisions.lesson

    fun author(chronology: String = "fixed", steps: String = independentSteps) {
        listOf("de", "uk").forEach { language ->
            val title = if (language == "uk") "Два навчальні проведення" else "Zwei fiktive Buchungen"
            val prompt = if (language == "uk") "Відобрази два етапи окремо." else "Buche die zwei Schritte getrennt."
            val body = """
                тип: пов’язані проведення
                назва: $title
                умова: $prompt
                chronology: $chronology
                follow_through: none
                steps:
            """.trimIndent() + "\n" + steps.prependIndent("  ") + "\n" + """
                підказка: HINT-$language
                пояснення: SOLUTION-$language
                помилки:
                  missing_step: MISSING-STEP-$language
            """.trimIndent()
            lesson.file("practice", language).writeText(
                "---\nмова: $language\nстатус: перевірено\n---\n\n```practice\n" +
                    withVerifiedExerciseMetadata(body) + "\n```\n",
            )
        }
    }

    fun change(transform: (String) -> String) {
        listOf("de", "uk").forEach { lesson.change("practice", it, transform) }
    }

    fun exercise(language: String = "uk"): JsonObject = lesson.model(language).getValue("exercise").jsonObject

    fun specification(language: String = "uk"): JsonObject = exercise(language).getValue("specification").jsonObject

    companion object {
        // Synthetic accounts deliberately avoid asserting a national accounting rule.
        val firstStep = step("cash-out", "1010", "2020")
        val secondStep = step("bank-in", "2020", "1010")
        val independentSteps = "$firstStep\n$secondStep"

        private fun step(id: String, debit: String, credit: String): String = """
            - id: $id
              posting:
                еталон:
                  дебет:
                    - рахунок: "$debit"
                      сума: "2000.00"
                  кредит:
                    - рахунок: "$credit"
                      сума: "2000.00"
        """.trimIndent()
    }
}
