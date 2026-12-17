package org.ichderbuchhalter.generation

import kotlinx.serialization.json.JsonObject

/** Literal author inputs and independently specified expected results are kept separate. */
internal object CalculationExpressions {
    fun valid(case: String): JsonObject = CalculationContentFixture.json(when (case) {
        "constant" -> """{"constant":"100.00"}"""
        "add" -> """{"op":"add","args":[{"constant":"99.90"},{"constant":"0.10"}]}"""
        "subtract" -> """{"op":"subtract","args":[{"parameter":"base"},{"constant":"900.00"}]}"""
        "multiply" -> """{"op":"multiply","args":[{"parameter":"base"},{"parameter":"rate"}]}"""
        "divide" -> """{"op":"divide","args":[{"parameter":"base"},{"constant":"3"}],"scale":2,"rounding":"half_up"}"""
        "round" -> """{"op":"round","args":[{"constant":"1.005"}],"scale":2,"rounding":"half_up"}"""
        "negative-round" -> """{"op":"round","args":[{"constant":"-1.005"}],"scale":2,"rounding":"half_up"}"""
        "large-exact" -> """{"op":"add","args":[{"constant":"9007199254740993.00"},{"constant":"0.01"}]}"""
        else -> error("Unknown arithmetic case: $case")
    })
}
