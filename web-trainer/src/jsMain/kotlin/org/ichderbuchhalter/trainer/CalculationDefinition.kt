package org.ichderbuchhalter.trainer

import org.ichderbuchhalter.core.calculation.*

/** Decodes the content-validated contract; all evaluation belongs to shared-core. */
internal object CalculationDefinition {
    fun from(data: dynamic): CalculationSpecification {
        val parameters = js("Object").keys(data.parameters) as Array<String>
        return CalculationSpecification(
            parameters.associateWith { data.parameters[it] as String },
            (0 until (data.fields.length as Int)).map {
                val field = data.fields[it]
                val kind = when (field.input_kind as String) {
                    "money" -> CalculationInputKind.MONEY
                    "decimal" -> CalculationInputKind.DECIMAL
                    else -> error("Unknown calculation input kind")
                }
                CalculationField(field.id as String, field.reference as String, expression(field.formula), kind,
                    if (kind == CalculationInputKind.MONEY) 2 else field.scale as Int)
            },
            when (data.follow_through as String) {
                "none" -> CalculationFollowThrough.NONE
                "submitted_dependencies" -> CalculationFollowThrough.SUBMITTED_DEPENDENCIES
                else -> error("Unknown calculation follow-through policy")
            },
            (data.numeric_policy?.tolerance as String?) ?: "0.00",
            if (data.posting == null) null else PostingDefinition.from(data.posting),
        )
    }

    private fun expression(data: dynamic): CalculationExpression = when {
        data.constant != null -> CalculationExpression.Constant(data.constant as String)
        data.parameter != null -> CalculationExpression.Parameter(data.parameter as String)
        data.answer != null -> CalculationExpression.Answer(data.answer as String)
        else -> when (val operation = data.op as String) {
            "round" -> CalculationExpression.Round(expression(data.args[0]), data.scale as Int)
            "divide" -> CalculationExpression.Divide(expression(data.args[0]), expression(data.args[1]), data.scale as Int)
            else -> CalculationExpression.Binary(when (operation) {
                "add" -> CalculationArithmetic.ADD
                "subtract" -> CalculationArithmetic.SUBTRACT
                "multiply" -> CalculationArithmetic.MULTIPLY
                else -> error("Unknown calculation arithmetic operation")
            }, expression(data.args[0]), expression(data.args[1]))
        }
    }
}
