package org.ichderbuchhalter.core.linkedposting

/** Positions address reference rows, never the order in which the learner entered rows. */
data class LinkedPostingDependency(val targetRow: Int, val expression: LinkedPostingExpression)

enum class LinkedPostingArithmetic { ADD, SUBTRACT, MULTIPLY }

/** Decimal constants stay strings; Divide and Round explicitly use HALF_UP at the given scale. */
sealed interface LinkedPostingExpression {
    data class Constant(val value: String) : LinkedPostingExpression
    data class StepAmount(val stepId: String, val referenceRow: Int) : LinkedPostingExpression
    data class Binary(
        val operation: LinkedPostingArithmetic,
        val left: LinkedPostingExpression,
        val right: LinkedPostingExpression,
    ) : LinkedPostingExpression
    data class Divide(
        val dividend: LinkedPostingExpression,
        val divisor: LinkedPostingExpression,
        val scale: Int,
    ) : LinkedPostingExpression
    data class Round(val value: LinkedPostingExpression, val scale: Int) : LinkedPostingExpression
}
