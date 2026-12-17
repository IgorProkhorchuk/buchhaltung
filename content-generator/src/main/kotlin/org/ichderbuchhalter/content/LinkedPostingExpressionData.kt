package org.ichderbuchhalter.content

import kotlinx.serialization.json.*
import java.math.BigDecimal

/** Resolves Type 4 leaves without allowing parameters or numeric-field answers. */
internal class LinkedPostingExpressionData(private val sourceAmount: (String, Int) -> BigDecimal) {
    fun from(value: Any?): ArithmeticExpressionData.Expression = ArithmeticExpressionData { data ->
        require(data.keys == setOf("step_amount")) { "expression: потрібен один варіант constant, step_amount або op" }
        stepAmount(mapping(data["step_amount"]))
    }.from(value)

    private fun stepAmount(data: Map<String, Any?>): ArithmeticExpressionData.Expression {
        require(data.keys == setOf("step_id", "reference_row")) { "step_amount: потрібні step_id та reference_row" }
        val id = data.text("step_id")
        val row = data["reference_row"]
        require(row is Int && row >= 0) { "reference_row: потрібна невід’ємна ціла позиція" }
        val amount = sourceAmount(id, row)
        return ArithmeticExpressionData.Expression(buildJsonObject {
            putJsonObject("step_amount") {
                put("step_id", id)
                put("reference_row", row)
            }
        }, amount)
    }

}
