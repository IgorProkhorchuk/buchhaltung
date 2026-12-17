package org.ichderbuchhalter.core.calculation

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import org.ichderbuchhalter.core.arithmetic.DecimalArithmetic

internal sealed interface CalculationValue {
    data class Amount(val value: BigDecimal, val sources: Set<String> = emptySet()) : CalculationValue
    data class Failure(val code: String) : CalculationValue
}

/** Evaluates only explicit expressions; unavailable answers and arithmetic failures remain distinct. */
internal class CalculationExpressionEvaluator(
    private val parameters: Map<String, String>,
    private val previous: Map<String, CalculationValue.Amount?>,
) {
    fun evaluate(expression: CalculationExpression): CalculationValue = when (expression) {
        is CalculationExpression.Constant -> CalculationValue.Amount(BigDecimal.parseString(expression.value))
        is CalculationExpression.Parameter -> CalculationValue.Amount(BigDecimal.parseString(parameters.getValue(expression.id)))
        is CalculationExpression.Answer -> previous[expression.id] ?: CalculationValue.Failure("dependency_unavailable")
        is CalculationExpression.Binary -> binary(expression.left, expression.right) { left, right ->
            CalculationValue.Amount(when (expression.operation) {
                CalculationArithmetic.ADD -> left.value + right.value
                CalculationArithmetic.SUBTRACT -> left.value - right.value
                CalculationArithmetic.MULTIPLY -> left.value * right.value
            }, left.sources + right.sources)
        }
        is CalculationExpression.Divide -> binary(expression.dividend, expression.divisor) { left, right ->
            if (right.value.isZero()) CalculationValue.Failure("dependency_division_by_zero")
            else CalculationValue.Amount(DecimalArithmetic.divide(left.value, right.value, expression.scale), left.sources + right.sources)
        }
        is CalculationExpression.Round -> when (val input = evaluate(expression.value)) {
            is CalculationValue.Failure -> input
            is CalculationValue.Amount -> input.copy(value = DecimalArithmetic.round(input.value, expression.scale))
        }
    }

    private fun binary(
        left: CalculationExpression,
        right: CalculationExpression,
        operation: (CalculationValue.Amount, CalculationValue.Amount) -> CalculationValue,
    ): CalculationValue {
        val first = evaluate(left)
        if (first is CalculationValue.Failure) return first
        val second = evaluate(right)
        if (second is CalculationValue.Failure) return second
        return operation(first as CalculationValue.Amount, second as CalculationValue.Amount)
    }
}
