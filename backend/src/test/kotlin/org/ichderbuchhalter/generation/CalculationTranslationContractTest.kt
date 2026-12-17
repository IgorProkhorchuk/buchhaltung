package org.ichderbuchhalter.generation

import kotlinx.serialization.json.*
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.nio.file.Path

class CalculationTranslationContractTest {
    @TempDir
    lateinit var directory: Path

    @ParameterizedTest
    @ValueSource(strings = ["parameters", "field-id", "field-order", "formula", "input-kind", "reference",
        "follow-through", "tolerance", "posting", "posting-policy"])
    fun individuallyValidTranslationsCannotPublishDifferentCalculationContracts(case: String) {
        val fixture = CalculationContentFixture(directory)
        fixture.lesson.generate()
        val publication = fixture.publication()
        val archive = fixture.revisions.archiveFiles(fixture.lesson.source)
        // Independent fields make reversed order a valid local contract, rather than a forward-reference error.
        val source = independentFields().let {
            if (case == "posting-policy") JsonObject(it + ("posting" to CalculationContentFixture.posting)) else it
        }
        fixture.author(source)
        fixture.author(different(source, case), language = "uk")

        assertThatThrownBy { fixture.lesson.generate() }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("first").hasMessageContaining("переклад")

        assertThat(fixture.publication()).isEqualTo(publication)
        assertThat(fixture.revisions.archiveFiles(fixture.lesson.source)).isEqualTo(archive)
        assertThat(fixture.revisions.archiveFiles(fixture.lesson.output)).isEqualTo(archive)
    }

    private fun independentFields(): JsonObject {
        val fields = CalculationContentFixture.specification.getValue("fields").jsonArray.map { value ->
            val field = value.jsonObject
            JsonObject(field + ("formula" to buildJsonObject { put("constant", field.getValue("reference")) }))
        }
        return CalculationContentFixture.with("fields", JsonArray(fields))
    }

    private fun different(source: JsonObject, case: String): JsonObject {
        val fields = source.getValue("fields").jsonArray.toMutableList()
        var first = fields[0].jsonObject
        when (case) {
            "parameters" -> return JsonObject(source + ("parameters" to CalculationContentFixture.json("""{"base":"2000.00","rate":"0.10"}""")))
            "field-order" -> return JsonObject(source + ("fields" to JsonArray(fields.reversed())))
            "follow-through" -> return JsonObject(source + ("follow_through" to JsonPrimitive("none")))
            "tolerance" -> return JsonObject(source + ("numeric_policy" to CalculationContentFixture.numericPolicy))
            "posting", "posting-policy" -> {
                val posting = if (case == "posting") CalculationContentFixture.posting else
                    JsonObject(CalculationContentFixture.posting + ("дублікати" to JsonPrimitive("aggregate")))
                return JsonObject(source + ("posting" to posting))
            }
            "field-id" -> first = JsonObject(first + ("id" to JsonPrimitive("rebate")))
            "formula" -> first = JsonObject(first + ("formula" to CalculationContentFixture.json(
                """{"op":"divide","args":[{"parameter":"base"},{"constant":"10"}],"scale":2,"rounding":"half_up"}""")))
            "input-kind" -> first = JsonObject(first + mapOf("input_kind" to JsonPrimitive("decimal"), "scale" to JsonPrimitive(2)))
            "reference" -> first = JsonObject(first + mapOf("reference" to JsonPrimitive("200.00"),
                "formula" to CalculationContentFixture.json("""{"constant":"200.00"}""")))
            else -> error("Unknown translation case: $case")
        }
        fields[0] = first
        return JsonObject(source + ("fields" to JsonArray(fields)))
    }
}
