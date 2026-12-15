package org.ichderbuchhalter.content

import kotlinx.serialization.json.*
import java.math.BigDecimal
import java.math.RoundingMode

/** Compiles the closed Type 4 expression format and checks arithmetic on reference amounts. */
internal class LinkedPostingExpressionData(private val sourceAmount: (String, Int) -> BigDecimal) {
    data class Expression(val data: JsonObject, val value: BigDecimal)

    fun from(value: Any?): Expression {
        val data = mapping(value)
        return when {
            data.keys == setOf("constant") -> constant(data)
            data.keys == setOf("step_amount") -> stepAmount(mapping(data["step_amount"]))
            "op" in data -> operation(data)
            else -> throw IllegalArgumentException("expression: потрібен один варіант constant, step_amount або op")
        }
    }

    private fun constant(data: Map<String, Any?>): Expression {
        val value = data.text("constant")
        require(value.matches(Regex("-?[0-9]+(?:\\.[0-9]+)?"))) { "constant: потрібен десятковий рядок із крапкою" }
        return Expression(buildJsonObject { put("constant", value) }, BigDecimal(value))
    }

    private fun stepAmount(data: Map<String, Any?>): Expression {
        require(data.keys == setOf("step_id", "reference_row")) { "step_amount: потрібні step_id та reference_row" }
        val id = data.text("step_id")
        val row = data["reference_row"]
        require(row is Int && row >= 0) { "reference_row: потрібна невід’ємна ціла позиція" }
        val amount = sourceAmount(id, row)
        return Expression(buildJsonObject {
            putJsonObject("step_amount") {
                put("step_id", id)
                put("reference_row", row)
            }
        }, amount)
    }

    private fun operation(data: Map<String, Any?>): Expression {
        val op = data.text("op")
        require(op in setOf("add", "subtract", "multiply", "divide", "round")) { "op: невідома операція «$op»" }
        val rounded = op in setOf("divide", "round")
        val fields = if (rounded) setOf("op", "args", "scale", "rounding") else setOf("op", "args")
        require(data.keys == fields) { "op «$op»: потрібні лише поля $fields" }
        val args = data.items("args")
        require(args.size == if (op == "round") 1 else 2) { "args: неправильна кількість аргументів для «$op»" }
        val scale = if (rounded) scale(data, op) else 0
        val children = args.map(::from)
        val result = evaluate(op, children.map { it.value }, scale)
        return Expression(buildJsonObject {
            put("op", op)
            put("args", JsonArray(children.map { it.data }))
            if (rounded) {
                put("scale", scale)
                put("rounding", "half_up")
            }
        }, result)
    }

    private fun scale(data: Map<String, Any?>, op: String): Int {
        require(data.text("rounding") == "half_up") { "rounding: потрібне half_up" }
        val scale = data["scale"]
        val minimum = if (op == "divide") 1 else 0
        require(scale is Int && scale >= minimum) { "scale: потрібне ціле число від $minimum" }
        return scale
    }

    private fun evaluate(op: String, args: List<BigDecimal>, scale: Int): BigDecimal = when (op) {
        "add" -> args[0].add(args[1])
        "subtract" -> args[0].subtract(args[1])
        "multiply" -> args[0].multiply(args[1])
        "divide" -> {
            require(args[1].signum() != 0) { "divide: ділення на нуль" }
            args[0].divide(args[1], scale, RoundingMode.HALF_UP)
        }
        "round" -> args[0].setScale(scale, RoundingMode.HALF_UP)
        else -> error("Неперевірена операція «$op»")
    }
}
