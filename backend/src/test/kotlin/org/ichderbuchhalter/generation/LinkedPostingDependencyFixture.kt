package org.ichderbuchhalter.generation

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.readText

/** Authors dependencies through the same Markdown entry point as independent Type 4 steps. */
internal class LinkedPostingDependencyFixture(directory: Path) {
    val content = LinkedPostingContentFixture(directory)

    fun author(
        expression: String = stepAmount,
        chronology: String = "fixed",
        dependencies: String = dependencies(expression),
    ) {
        content.author(chronology, LinkedPostingContentFixture.firstStep + "\n" +
            dependentStep(dependencies))
        content.change { it.replace("follow_through: none", "follow_through: submitted_dependencies") }
    }

    fun generatedDependencies(language: String = "uk"): JsonArray = content.specification(language)
        .getValue("steps").jsonArray[1].jsonObject.getValue("dependencies").jsonArray

    fun publication(): Map<String, String> = Files.walk(content.lesson.output).use { paths ->
        paths.filter { Files.isRegularFile(it) }.toList().associate {
            content.lesson.output.relativize(it).toString() to it.readText()
        }
    }

    companion object {
        val stepAmount = """{"step_amount":{"step_id":"cash-out","reference_row":0}}"""

        fun dependencies(expression: String): String = """
            [{"target_row":0,"expression":$expression},{"target_row":1,"expression":$expression}]
        """.trimIndent()

        fun expectedDependencies(expression: String): JsonArray =
            Json.parseToJsonElement(dependencies(expression)).jsonArray

        private fun dependentStep(dependencies: String): String =
            LinkedPostingContentFixture.secondStep.replace(
                "- id: bank-in\n", "- id: bank-in\n  dependencies: $dependencies\n",
            )
    }
}
