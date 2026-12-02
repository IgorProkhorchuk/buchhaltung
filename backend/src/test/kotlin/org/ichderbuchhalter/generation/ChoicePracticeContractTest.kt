package org.ichderbuchhalter.generation

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.nio.file.Path

class ChoicePracticeContractTest {
    @TempDir
    lateinit var directory: Path

    @ParameterizedTest
    @ValueSource(booleans = [false, true])
    fun authoredCorrectOptionsBecomeAChoiceSpecificationWithExactSetScoring(multiple: Boolean) {
        val fixture = ChoiceContentFixture(directory)
        val model = fixture.model(fixture.generate(multiple), "uk")
        val exercise = model.getValue("exercise").jsonObject
        val data = exercise.getValue("specification").jsonObject
        val options = data.getValue("options").jsonArray.map { it.jsonObject }
        assertThat(options).hasSize(3)
        val ids = options.map { it.getValue("id").jsonPrimitive.content }
        val expected = if (multiple) listOf(ids[0], ids[2]) else listOf(ids[0])

        assertThat(exercise.getValue("type").jsonPrimitive.content).isEqualTo("1")
        assertThat(data.getValue("mode").jsonPrimitive.content).isEqualTo("choice")
        assertThat(data.getValue("selection").jsonPrimitive.content).isEqualTo(if (multiple) "multiple" else "single")
        assertThat(ids).hasSize(3).doesNotHaveDuplicates().allMatch { it.isNotBlank() }
        assertThat(options.map { it.getValue("label").jsonObject.getValue("uk").jsonPrimitive.content })
            .containsExactly("Варіант А", "Варіант Б", "Варіант В")
        assertThat(data.getValue("reference").jsonArray.map { it.jsonPrimitive.content })
            .containsExactlyInAnyOrderElementsOf(expected)
        assertThat(data.getValue("scoring").jsonObject.getValue("policy").jsonPrimitive.content).isEqualTo("exact_set")
        assertThat(data.getValue("scoring").jsonObject.getValue("points").jsonPrimitive.content).isEqualTo("1")
    }

    @Test
    fun translationsKeepTheSameOptionIdsAndReferenceWithDifferentLabels() {
        val fixture = ChoiceContentFixture(directory)
        val output = fixture.generate(multiple = true)
        val ukrainian = fixture.model(output, "uk").getValue("exercise").jsonObject
        val german = fixture.model(output, "de").getValue("exercise").jsonObject
        val ukData = ukrainian.getValue("specification").jsonObject
        val deData = german.getValue("specification").jsonObject

        assertThat(german.getValue("id")).isEqualTo(ukrainian.getValue("id"))
        assertThat(german.getValue("revision")).isEqualTo(ukrainian.getValue("revision"))
        assertThat(optionIds(deData)).containsExactlyElementsOf(optionIds(ukData))
        assertThat(deData.getValue("reference")).isEqualTo(ukData.getValue("reference"))
        val germanLabel = deData.getValue("options").jsonArray.first().jsonObject.getValue("label").jsonObject
        assertThat(germanLabel.getValue("de").jsonPrimitive.content).isEqualTo("Antwort A")
    }

    private fun optionIds(data: JsonObject): List<String> =
        data.getValue("options").jsonArray.map { it.jsonObject.getValue("id").jsonPrimitive.content }
}
