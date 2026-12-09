package org.ichderbuchhalter.generation

import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.nio.file.Path

class MatchingPracticeContractTest {
    @TempDir
    lateinit var directory: Path

    @ParameterizedTest
    @ValueSource(booleans = [false, true])
    fun authoredMatchingReachesTheTrainerWithExplicitReuseAndPerLeftItemScoring(reuseRight: Boolean) {
        val fixture = MatchingContentFixture(directory)
        fixture.author(reuseRight)
        fixture.lesson.generate()

        val exercise = fixture.lesson.model().getValue("exercise").jsonObject
        val data = exercise.getValue("specification").jsonObject
        assertThat(exercise.getValue("type").jsonPrimitive.content).isEqualTo("1")
        assertThat(data.getValue("mode").jsonPrimitive.content).isEqualTo("matching")
        assertThat(data.getValue("reuse_right").jsonPrimitive.content).isEqualTo(reuseRight.toString())
        assertThat(data.getValue("left").jsonArray.map { it.jsonObject.getValue("id").jsonPrimitive.content })
            .containsExactly("a", "b")
        assertThat(data.getValue("right").jsonArray.map { it.jsonObject.getValue("id").jsonPrimitive.content })
            .containsExactly("x", "y")
        assertThat(data.getValue("reference").jsonObject.mapValues { it.value.jsonPrimitive.content })
            .containsExactlyInAnyOrderEntriesOf(mapOf("a" to "x", "b" to if (reuseRight) "x" else "y"))
        assertThat(data.getValue("scoring").jsonObject.getValue("policy").jsonPrimitive.content).isEqualTo("per_item")
        assertThat(data.getValue("scoring").jsonObject.getValue("points").jsonPrimitive.content).isEqualTo("1")
    }

    @Test
    fun translatedLabelsKeepTheSameIdsReferenceAndExerciseRevision() {
        val fixture = MatchingContentFixture(directory)
        fixture.author()
        fixture.lesson.generate()

        val uk = fixture.lesson.model("uk").getValue("exercise").jsonObject
        val de = fixture.lesson.model("de").getValue("exercise").jsonObject
        assertThat(de.getValue("id")).isEqualTo(uk.getValue("id"))
        assertThat(de.getValue("revision")).isEqualTo(uk.getValue("revision"))
        val ukData = uk.getValue("specification").jsonObject
        val deData = de.getValue("specification").jsonObject
        assertThat(deData.getValue("reference")).isEqualTo(ukData.getValue("reference"))
        assertThat(deData.getValue("reuse_right")).isEqualTo(ukData.getValue("reuse_right"))
        listOf("left", "right").forEach { side ->
            val ukItems = ukData.getValue(side).jsonArray.map { it.jsonObject }
            val deItems = deData.getValue(side).jsonArray.map { it.jsonObject }
            assertThat(deItems.map { it.getValue("id") }).containsExactlyElementsOf(ukItems.map { it.getValue("id") })
            val ukLabel = ukItems.first().getValue("label").jsonObject.getValue("uk").jsonPrimitive.content
            val deLabel = deItems.first().getValue("label").jsonObject.getValue("de").jsonPrimitive.content
            assertThat(ukLabel).isEqualTo(if (side == "left") "Термін A" else "Визначення X")
            assertThat(deLabel).isEqualTo(if (side == "left") "Begriff A" else "Definition X")
        }
    }
}
