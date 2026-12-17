package org.ichderbuchhalter.content

import kotlinx.serialization.json.*
import java.math.BigDecimal

/** Ordered reference values make self, forward and cyclic answer dependencies invalid by construction. */
internal class CalculationFieldsData(private val parameters: Map<String, BigDecimal>) {
    fun from(data: Map<String, Any?>, language: String): JsonArray {
        val fields = data.items("fields")
        require(fields.isNotEmpty()) { "fields: потрібне щонайменше одне числове поле" }
        val previous = linkedMapOf<String, BigDecimal>()
        val expressions = ArithmeticExpressionData { reference(it, previous) }
        return JsonArray(fields.mapIndexed { index, value ->
            try {
                val field = mapping(value)
                val id = field.text("id")
                require(id !in previous) { "Повторний id «$id»" }
                val reference = decimalText(field, "reference")
                val amount = BigDecimal(reference)
                val scale = scale(field)
                require(amount.scale() <= scale &&
                    (field.text("input_kind") != "money" || reference.matches(Regex("-?[0-9]+\\.[0-9]{2}")))) {
                    "$id: reference має відповідати точності поля ($scale)"
                }
                val expression = try {
                    expressions.from(field["formula"])
                } catch (error: Exception) {
                    throw IllegalArgumentException("$id: formula: ${error.message}", error)
                }
                require(expression.value.compareTo(amount) == 0) { "$id: reference не збігається з formula" }
                previous[id] = amount
                buildJsonObject {
                    put("id", id)
                    putJsonObject("label") { put(language, field.text("label")) }
                    put("input_kind", field.text("input_kind"))
                    if (field.text("input_kind") == "decimal") put("scale", scale)
                    put("reference", reference)
                    put("formula", expression.data)
                }
            } catch (error: Exception) {
                throw IllegalArgumentException("fields[${index + 1}]: ${error.message}", error)
            }
        })
    }

    private fun scale(field: Map<String, Any?>): Int = when (field.text("input_kind")) {
        "money" -> 2
        "decimal" -> field["scale"].let {
            require(it is Int && it >= 0) { "scale: потрібне невід’ємне ціле число" }
            it
        }
        else -> throw IllegalArgumentException("input_kind: потрібне money або decimal")
    }

    private fun reference(data: Map<String, Any?>, previous: Map<String, BigDecimal>): ArithmeticExpressionData.Expression {
        require(data.keys == setOf("parameter") || data.keys == setOf("answer")) {
            "formula: потрібен один варіант constant, parameter, answer або op"
        }
        val kind = data.keys.single()
        val id = data.text(kind)
        val value = if (kind == "parameter") parameters[id] else previous[id]
        require(value != null) { "$kind: «$id» має посилатися на параметр або попереднє поле" }
        return ArithmeticExpressionData.Expression(buildJsonObject { put(kind, id) }, value)
    }
}
