package org.ichderbuchhalter.generation

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.io.path.writeText

class ClassificationPracticeContractTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun authoredClassificationReachesTheTrainerWithStableIdsAndPerItemScoring() {
        val fixture = SplitLessonFixture(directory)
        listOf("uk", "de").forEach { language ->
            val existing = fixture.file("practice", language).readText().substringAfter("```practice")
            val assets = if (language == "uk") "Актив" else "Aktiva"
            val liabilities = if (language == "uk") "Пасив" else "Passiva"
            fixture.file("practice", language).writeText("""
                ---
                мова: $language
                статус: перевірено
                ---
                ```practice
                тип: класифікація
                назва: Classification
                умова: Classify each account.
                елементи:
                  - synthetic-a
                  - synthetic-b
                категорії:
                  assets: $assets
                  liabilities-equity: $liabilities
                еталон:
                  synthetic-a: assets
                  synthetic-b: assets
                ```
            """.trimIndent().let(::withVerifiedExerciseMetadata) + "\n\n```practice" + existing)
        }
        fixture.generate()

        listOf("uk", "de").forEach { language ->
            val payload = fixture.html("practice", language)
                .getString("**.find { it.name() == 'script' && it.@id == 'practice-models' }.text()")
            val models = Json.parseToJsonElement(payload).jsonArray
            assertThat(models).describedAs("Both classification and posting must reach the trainer").hasSize(2)
            val exercise = models.first().jsonObject.getValue("exercise").jsonObject
            val specification = exercise.getValue("specification").jsonObject
            assertThat(exercise.getValue("type").jsonPrimitive.content).isEqualTo("1")
            assertThat(specification.getValue("mode").jsonPrimitive.content).isEqualTo("classification")
            assertThat(specification.getValue("item_ids").jsonArray.map { it.jsonPrimitive.content })
                .containsExactly("synthetic-a", "synthetic-b")
            assertThat(specification.getValue("reference").jsonObject.mapValues { it.value.jsonPrimitive.content })
                .containsExactlyInAnyOrderEntriesOf(mapOf("synthetic-a" to "assets", "synthetic-b" to "assets"))
            val categories = specification.getValue("categories").jsonArray.map { it.jsonObject }
            assertThat(categories.map { it.getValue("id").jsonPrimitive.content })
                .containsExactlyInAnyOrder("assets", "liabilities-equity")
            val assetCategory = categories.single { it.getValue("id").jsonPrimitive.content == "assets" }
            assertThat(assetCategory.getValue("label").jsonObject.getValue(language).jsonPrimitive.content)
                .isEqualTo(if (language == "uk") "Актив" else "Aktiva")
            val scoring = specification.getValue("scoring").jsonObject
            assertThat(scoring.getValue("policy").jsonPrimitive.content).isEqualTo("per_item")
            assertThat(scoring.getValue("points").jsonPrimitive.content).isEqualTo("1")
        }
    }
}
