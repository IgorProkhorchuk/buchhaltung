package org.ichderbuchhalter.generation

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.assertj.core.api.Assertions.assertThat
import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.io.path.writeText

/** Keeps a supported posting beside Type 2 so dropping Type 2 is an observable payload failure. */
internal class BalanceChangeContentFixture(directory: Path) {
    val lesson = SplitLessonFixture(directory)

    fun author(type: String = "decrease_both", delta: String? = "-700.00") {
        listOf("uk", "de").forEach { language ->
            val path = lesson.file("practice", language)
            val posting = path.readText().substringAfterLast("тип: проведення")
            val prompt = if (language == "uk") "Визнач зміну балансу." else "Bestimmen Sie die Bilanzveränderung."
            path.writeText("""
                ---
                мова: $language
                статус: перевірено
                ---
                ```practice
                тип: зміна балансу
                назва: Balance change
                умова: $prompt
                типи_змін:
                  - asset_exchange
                  - liability_exchange
                  - increase_both
                  - decrease_both
                еталон:
                  change_type: $type
            """.trimIndent().let(::withVerifiedExerciseMetadata) + (delta?.let { "\n  delta: '$it'" } ?: "") +
                "\n```\n\n```practice\nтип: проведення" + posting)
        }
    }

    fun model(language: String = "uk"): JsonObject {
        val payload = lesson.html("practice", language)
            .getString("**.find { it.name() == 'script' && it.@id == 'practice-models' }.text()")
        val models = Json.parseToJsonElement(payload).jsonArray.map { it.jsonObject }
        assertThat(models).describedAs("Both balance change and posting must reach the trainer").hasSize(2)
        return models.single { it.getValue("exercise").jsonObject.getValue("type").jsonPrimitive.content == "2" }
    }
}
