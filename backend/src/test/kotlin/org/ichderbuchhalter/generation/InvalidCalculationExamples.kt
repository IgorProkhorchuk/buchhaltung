package org.ichderbuchhalter.generation

import kotlinx.serialization.json.*

/** Each authoring defect changes one boundary rule; reference arithmetic is never calculated in tests. */
internal object InvalidCalculationExamples {
    fun source(case: String): JsonObject {
        val source = CalculationContentFixture.specification
        return when (case) {
            "missing-fields" -> JsonObject(source - "fields")
            "empty-fields" -> field("fields", JsonArray(emptyList()))
            "duplicate-field" -> field("fields", JsonArray(source.getValue("fields").jsonArray + source.getValue("fields").jsonArray[0]))
            "blank-id" -> first("id", JsonPrimitive(""))
            "blank-label" -> first("label", JsonPrimitive(""))
            "unknown-kind" -> first("input_kind", JsonPrimitive("text"))
            "missing-formula" -> firstWithout("formula")
            "missing-reference" -> firstWithout("reference")
            "numeric-reference" -> first("reference", JsonPrimitive(100))
            "money-precision" -> first("reference", JsonPrimitive("100.001"))
            "reference-mismatch" -> first("reference", JsonPrimitive("99.00"))
            "tolerance-hides-reference-error" -> JsonObject(first("reference", JsonPrimitive("100.01")) +
                ("numeric_policy" to CalculationContentFixture.numericPolicy))
            "decimal-without-scale" -> first("input_kind", JsonPrimitive("decimal"))
            "negative-scale" -> decimalScale(JsonPrimitive(-1))
            "fractional-scale" -> decimalScale(JsonPrimitive(1.5))
            "decimal-precision" -> CalculationContentFixture.single("0.125", json("""{"constant":"0.125"}"""), "decimal", 2)
            "numeric-parameter" -> field("parameters", json("""{"base":1000,"rate":"0.10"}"""))
            "invalid-parameter" -> field("parameters", json("""{"base":"NaN","rate":"0.10"}"""))
            "unknown-parameter" -> formula("""{"parameter":"absent"}""")
            "unknown-answer" -> formula("""{"answer":"absent"}""")
            "self-reference" -> formula("""{"answer":"discount"}""")
            "forward-reference" -> {
                val fields = formula("""{"answer":"payable"}""").getValue("fields").jsonArray.toMutableList()
                fields[1] = JsonObject(fields[1].jsonObject + ("formula" to json("""{"constant":"900.00"}""")))
                field("fields", JsonArray(fields))
            }
            "cycle" -> formula("""{"op":"subtract","args":[{"parameter":"base"},{"answer":"payable"}]}""")
            "ambiguous-node" -> formula("""{"constant":"100.00","parameter":"base"}""")
            "numeric-constant" -> formula("""{"constant":100}""")
            "invalid-constant" -> formula("""{"constant":"Infinity"}""")
            "foreign-step" -> formula("""{"step_amount":{"step_id":"other","reference_row":0}}""")
            "script" -> formula("""{"op":"eval","args":[{"constant":"100"}]}""")
            "extra-expression-property" -> formula("""{"constant":"100.00","script":"alert(1)"}""")
            "wrong-arity" -> formula("""{"op":"add","args":[{"constant":"100"}]}""")
            "missing-rounding" -> formula("""{"op":"round","args":[{"constant":"100"}],"scale":2}""")
            "wrong-rounding" -> formula("""{"op":"round","args":[{"constant":"100"}],"scale":2,"rounding":"half_even"}""")
            "missing-division-scale" -> formula("""{"op":"divide","args":[{"constant":"100"},{"constant":"1"}],"rounding":"half_up"}""")
            "zero-division-scale" -> formula("""{"op":"divide","args":[{"constant":"100"},{"constant":"1"}],"scale":0,"rounding":"half_up"}""")
            "divide-by-zero" -> formula("""{"op":"divide","args":[{"constant":"100"},{"op":"subtract","args":[{"parameter":"base"},{"parameter":"base"}]}],"scale":2,"rounding":"half_up"}""")
            "missing-follow-through" -> JsonObject(source - "follow_through")
            "unknown-follow-through" -> field("follow_through", JsonPrimitive("guess"))
            "unknown-scoring" -> field("scoring", json("""{"policy":"sum_children","points":1}"""))
            "weighted-scoring" -> field("scoring", json("""{"policy":"per_field","points":2}"""))
            "invalid-tolerance" -> policy("tolerance", JsonPrimitive("-0.01"))
            "numeric-tolerance" -> policy("tolerance", JsonPrimitive(0.01))
            "unknown-policy-rounding" -> policy("rounding", JsonPrimitive("half_even"))
            "unknown-round-at" -> policy("round_at", JsonPrimitive("implicit"))
            "unbalanced-posting" -> field("posting", json(CalculationContentFixture.posting.toString().replaceFirst("900.00", "899.00")))
            "unknown-posting-account" -> field("posting", json(CalculationContentFixture.posting.toString().replace("1010", "9090")))
            else -> error("Unknown authoring defect: $case")
        }
    }

    private fun decimalScale(scale: JsonPrimitive): JsonObject = JsonObject(first("input_kind", JsonPrimitive("decimal")).let { source ->
        val fields = source.getValue("fields").jsonArray.toMutableList()
        fields[0] = JsonObject(fields[0].jsonObject + ("scale" to scale))
        source + ("fields" to JsonArray(fields))
    })

    private fun firstWithout(key: String): JsonObject {
        val fields = CalculationContentFixture.specification.getValue("fields").jsonArray.toMutableList()
        fields[0] = JsonObject(fields[0].jsonObject - key)
        return field("fields", JsonArray(fields))
    }

    private fun formula(value: String) = first("formula", json(value))
    private fun field(key: String, value: JsonElement) = CalculationContentFixture.with(key, value)
    private fun first(key: String, value: JsonElement) = CalculationContentFixture.first(key, value)
    private fun json(value: String) = CalculationContentFixture.json(value)
    private fun policy(key: String, value: JsonElement) = field("numeric_policy",
        JsonObject(CalculationContentFixture.numericPolicy + (key to value)))
}
