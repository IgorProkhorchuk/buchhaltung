package org.ichderbuchhalter.core.calculation

enum class CalculationArithmetic { ADD, SUBTRACT, MULTIPLY }

/** Decimal literals stay strings; Divide and Round explicitly use HALF_UP at the given scale. */
sealed interface CalculationExpression {
    data class Constant(val value: String) : CalculationExpression
    data class Parameter(val id: String) : CalculationExpression
    data class Answer(val id: String) : CalculationExpression
    data class Binary(
        val operation: CalculationArithmetic,
        val left: CalculationExpression,
        val right: CalculationExpression,
    ) : CalculationExpression
    data class Divide(
        val dividend: CalculationExpression,
        val divisor: CalculationExpression,
        val scale: Int,
    ) : CalculationExpression
    data class Round(val value: CalculationExpression, val scale: Int) : CalculationExpression
}
