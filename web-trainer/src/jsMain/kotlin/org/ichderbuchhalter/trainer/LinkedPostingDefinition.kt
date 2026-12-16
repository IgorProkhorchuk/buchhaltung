package org.ichderbuchhalter.trainer

import org.ichderbuchhalter.core.linkedposting.*

/** Decodes the validated generated contract; posting rules keep their existing decoder. */
internal object LinkedPostingDefinition {
    fun from(data: dynamic): LinkedPostingSpecification = LinkedPostingSpecification(
        chronology = when (data.chronology as String) {
            "fixed" -> StepChronology.FIXED
            "unordered" -> StepChronology.UNORDERED
            else -> error("Unknown step chronology")
        },
        steps = (0 until (data.steps.length as Int)).map { index ->
            val step = data.steps[index]
            val dependencies = step.dependencies
            LinkedPostingStep(step.id as String, PostingDefinition.from(step.posting),
                if (dependencies == null) emptyList() else (0 until (dependencies.length as Int)).map {
                    LinkedPostingDependency(dependencies[it].target_row as Int, expression(dependencies[it].expression))
                })
        },
        followThrough = when (data.follow_through as String) {
            "none" -> LinkedPostingFollowThrough.NONE
            "submitted_dependencies" -> LinkedPostingFollowThrough.SUBMITTED_DEPENDENCIES
            else -> error("Unknown follow-through mode")
        },
    )

    private fun expression(data: dynamic): LinkedPostingExpression = when {
        data.constant != null -> LinkedPostingExpression.Constant(data.constant as String)
        data.step_amount != null -> LinkedPostingExpression.StepAmount(
            data.step_amount.step_id as String, data.step_amount.reference_row as Int,
        )
        else -> when (val operation = data.op as String) {
            "round" -> LinkedPostingExpression.Round(expression(data.args[0]), data.scale as Int)
            "divide" -> LinkedPostingExpression.Divide(expression(data.args[0]), expression(data.args[1]), data.scale as Int)
            else -> LinkedPostingExpression.Binary(when (operation) {
                "add" -> LinkedPostingArithmetic.ADD
                "subtract" -> LinkedPostingArithmetic.SUBTRACT
                "multiply" -> LinkedPostingArithmetic.MULTIPLY
                else -> error("Unknown arithmetic operation")
            }, expression(data.args[0]), expression(data.args[1]))
        }
    }
}
