package org.ichderbuchhalter.content

import kotlinx.serialization.json.*
import java.math.BigDecimal

/** Validates Type 6 authoring before publication and keeps its grading contract independent of locale. */
internal class CalculationSpecificationData(private val accounts: AccountCatalogue, private val postings: PostingSpecificationData) {
    fun from(data: Map<String, Any?>, language: String): JsonObject {
        val parameters = mapping(data["parameters"])
        val values = parameters.keys.associateWith { decimalText(parameters, it) }
        val fields = CalculationFieldsData(values.mapValues { BigDecimal(it.value) }).from(data, language)
        val followThrough = data.text("follow_through")
        require(followThrough in setOf("none", "submitted_dependencies")) { "follow_through: потрібне none або submitted_dependencies" }
        val scoring = mapping(data["scoring"])
        require(scoring.text("policy") == "per_field") { "scoring: потрібне per_field" }
        require(scoring["points"] == 1) { "scoring: points має дорівнювати 1" }
        return buildJsonObject {
            putJsonObject("parameters") { values.forEach { (id, value) -> put(id, value) } }
            put("fields", fields)
            put("follow_through", followThrough)
            putJsonObject("scoring") {
                put("policy", "per_field")
                put("points", 1)
            }
            if ("numeric_policy" in data) put("numeric_policy", numericPolicy(mapping(data["numeric_policy"])))
            if ("posting" in data) {
                require(accounts.data != null) { "accounts.json: проведення потребує довідника рахунків" }
                val posting = try {
                    postings.from(mapping(data["posting"]))
                } catch (error: Exception) {
                    throw IllegalArgumentException("posting: ${error.message}", error)
                }
                put("posting", posting)
            }
        }
    }

    private fun numericPolicy(data: Map<String, Any?>): JsonObject {
        require(data.text("rounding") == "half_up") { "numeric_policy: rounding має бути half_up" }
        val scale = data["scale"]
        require(scale is Int && scale >= 0) { "numeric_policy: scale має бути невід’ємним цілим" }
        val roundAt = data.text("round_at")
        require(roundAt in setOf("final", "each_step")) { "numeric_policy: невідоме round_at" }
        val tolerance = data.text("tolerance")
        require(tolerance in setOf("0.00", "0.01")) { "numeric_policy: tolerance має бути 0.00 або 0.01" }
        return buildJsonObject {
            put("rounding", "half_up")
            put("scale", scale)
            put("round_at", roundAt)
            put("tolerance", tolerance)
        }
    }

    companion object {
        fun reference(data: Map<String, Any?>): List<Any?> = listOf(
            data["parameters"], data["follow_through"], data["scoring"], data["numeric_policy"], data["posting"],
            (data["fields"] as? List<*>)?.map { mapping(it) - "label" },
        )
    }
}
