package org.ichderbuchhalter.generation

import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.nio.file.Path

class BalanceChangePracticeContractTest {
    @TempDir
    lateinit var directory: Path

    @ParameterizedTest
    @CsvSource("asset_exchange,0.00", "liability_exchange,0.00", "increase_both,1200.00", "decrease_both,-700.00")
    fun authoredBalanceChangeReachesTheTrainerWithAnExactSignedReference(type: String, delta: String) {
        val fixture = BalanceChangeContentFixture(directory)
        fixture.author(type, delta)
        fixture.lesson.generate()

        val exercise = fixture.model().getValue("exercise").jsonObject
        val specification = exercise.getValue("specification").jsonObject
        assertThat(exercise.getValue("type").jsonPrimitive.content).isEqualTo("2")
        assertThat(specification.getValue("change_type_ids").jsonArray.map { it.jsonPrimitive.content })
            .containsExactly("asset_exchange", "liability_exchange", "increase_both", "decrease_both")
        assertThat(specification.getValue("check_delta").jsonPrimitive.content).isEqualTo("true")
        val reference = specification.getValue("reference").jsonObject
        assertThat(reference.getValue("change_type").jsonPrimitive.content).isEqualTo(type)
        assertThat(reference.getValue("delta").jsonPrimitive.content).isEqualTo(delta)
        assertThat(reference.getValue("delta").jsonPrimitive.isString).isTrue()
        val scoring = specification.getValue("scoring").jsonObject
        assertThat(scoring.getValue("policy").jsonPrimitive.content).isEqualTo("per_field")
        assertThat(scoring.getValue("points").jsonPrimitive.content).isEqualTo("1")
    }

    @Test
    fun omittingTheReferenceDeltaProducesATypeOnlySpecificationRatherThanAZeroDelta() {
        val fixture = BalanceChangeContentFixture(directory)
        fixture.author(delta = null)
        fixture.lesson.generate()

        val specification = fixture.model().getValue("exercise").jsonObject.getValue("specification").jsonObject
        assertThat(specification.getValue("check_delta").jsonPrimitive.content).isEqualTo("false")
        assertThat(specification.getValue("reference").jsonObject).doesNotContainKey("delta")
        assertThat(specification.getValue("reference").jsonObject.getValue("change_type").jsonPrimitive.content)
            .isEqualTo("decrease_both")
    }

    @Test
    fun translationsPreserveExerciseIdentityAndScoringWhileChangingThePrompt() {
        val fixture = BalanceChangeContentFixture(directory)
        fixture.author()
        fixture.lesson.generate()

        val uk = fixture.model("uk").getValue("exercise").jsonObject
        val de = fixture.model("de").getValue("exercise").jsonObject
        assertThat(de.getValue("id")).isEqualTo(uk.getValue("id"))
        assertThat(de.getValue("revision")).isEqualTo(uk.getValue("revision"))
        assertThat(de.getValue("specification")).isEqualTo(uk.getValue("specification"))
        assertThat(uk.getValue("prompt").jsonObject.getValue("uk").jsonPrimitive.content)
            .isEqualTo("Визнач зміну балансу.")
        assertThat(de.getValue("prompt").jsonObject.getValue("de").jsonPrimitive.content)
            .isEqualTo("Bestimmen Sie die Bilanzveränderung.")
    }
}
