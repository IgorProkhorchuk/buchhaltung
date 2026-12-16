package org.ichderbuchhalter.content

import kotlinx.serialization.json.*
import java.math.BigDecimal

/** Resolves dependency addresses against already validated, preceding document steps. */
internal class LinkedPostingDependenciesData(private val previousPostings: Map<String, JsonObject>) {
    fun from(step: Map<String, Any?>, posting: JsonObject): JsonArray = try {
        val targets = mutableSetOf<Int>()
        val expressions = LinkedPostingExpressionData(::sourceAmount)
        JsonArray(step.items("dependencies").map { value ->
            val dependency = mapping(value)
            require(dependency.keys == setOf("target_row", "expression")) {
                "Потрібні лише target_row та expression"
            }
            val target = dependency["target_row"]
            require(target is Int && target >= 0) { "target_row: потрібна невід’ємна ціла позиція" }
            require(targets.add(target)) { "target_row: повторна позиція $target" }
            require(references(posting).all { target < it.size }) { "target_row: відсутній рядок $target" }
            val expression = expressions.from(dependency["expression"])
            buildJsonObject {
                put("target_row", target)
                put("expression", expression.data)
            }
        })
    } catch (error: Exception) {
        throw IllegalArgumentException("dependencies: ${error.message}", error)
    }

    private fun sourceAmount(id: String, row: Int): BigDecimal {
        val posting = previousPostings[id]
        require(posting != null) { "step_id: «$id» має посилатися на попередній крок" }
        val references = references(posting)
        require(references.all { row < it.size }) { "reference_row: у кроці «$id» відсутній рядок $row" }
        return BigDecimal(references.first()[row].jsonObject.getValue("amount").jsonPrimitive.content)
    }

    private fun references(posting: JsonObject): List<JsonArray> =
        posting.getValue("references").jsonArray.map { it.jsonObject.getValue("rows").jsonArray }
}
