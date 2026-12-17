package org.ichderbuchhalter.core.linkedposting

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import org.ichderbuchhalter.core.arithmetic.DecimalArithmetic

internal sealed interface LinkedExpressionValue {
    data class Amount(val value: BigDecimal) : LinkedExpressionValue
    data class Failure(val code: String) : LinkedExpressionValue
}

/** Arithmetic on submitted, matched amounts; missing inputs and arithmetic failures are explicit. */
internal class LinkedPostingExpressionEvaluator(private val amounts: Map<String, List<BigDecimal?>>) {
    fun evaluate(expression: LinkedPostingExpression): LinkedExpressionValue = when (expression) {
        is LinkedPostingExpression.Constant -> LinkedExpressionValue.Amount(BigDecimal.parseString(expression.value))
        is LinkedPostingExpression.StepAmount -> amounts[expression.stepId]?.get(expression.referenceRow)
            ?.let { LinkedExpressionValue.Amount(it) } ?: LinkedExpressionValue.Failure("dependency_unavailable")
        is LinkedPostingExpression.Binary -> binary(expression.left, expression.right) { left, right ->
            LinkedExpressionValue.Amount(when (expression.operation) {
                LinkedPostingArithmetic.ADD -> left + right
                LinkedPostingArithmetic.SUBTRACT -> left - right
                LinkedPostingArithmetic.MULTIPLY -> left * right
            })
        }
        is LinkedPostingExpression.Divide -> binary(expression.dividend, expression.divisor) { left, right ->
            if (right.isZero()) LinkedExpressionValue.Failure("dependency_division_by_zero")
            else LinkedExpressionValue.Amount(DecimalArithmetic.divide(left, right, expression.scale))
        }
        is LinkedPostingExpression.Round -> when (val input = evaluate(expression.value)) {
            is LinkedExpressionValue.Failure -> input
            is LinkedExpressionValue.Amount -> LinkedExpressionValue.Amount(DecimalArithmetic.round(input.value, expression.scale))
        }
    }

    private fun binary(
        left: LinkedPostingExpression,
        right: LinkedPostingExpression,
        operation: (BigDecimal, BigDecimal) -> LinkedExpressionValue,
    ): LinkedExpressionValue {
        val first = evaluate(left)
        if (first is LinkedExpressionValue.Failure) return first
        val second = evaluate(right)
        if (second is LinkedExpressionValue.Failure) return second
        return operation((first as LinkedExpressionValue.Amount).value, (second as LinkedExpressionValue.Amount).value)
    }
}
