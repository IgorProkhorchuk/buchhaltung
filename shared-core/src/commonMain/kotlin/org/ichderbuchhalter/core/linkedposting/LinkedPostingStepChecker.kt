package org.ichderbuchhalter.core.linkedposting

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import org.ichderbuchhalter.core.posting.PostingChecker
import org.ichderbuchhalter.core.posting.PostingEvaluation

internal data class CheckedLinkedStep(val result: LinkedPostingStepResult, val matchedAmounts: List<BigDecimal?>)

/** Compares complete authored and derived alternatives; component scores never mix the two. */
internal object LinkedPostingStepChecker {
    fun check(
        step: LinkedPostingStep,
        block: LinkedPostingAnswerStep?,
        previous: Map<String, List<BigDecimal?>>,
        followThrough: Boolean,
    ): CheckedLinkedStep {
        val rows = block?.rows.orEmpty()
        val original = PostingChecker.evaluate(step.posting, rows)
        if (!followThrough || step.dependencies.isEmpty()) return checked(step, block, original)

        val evaluator = LinkedPostingExpressionEvaluator(previous)
        val values = step.dependencies.associate { it.targetRow to evaluator.evaluate(it.expression) }
        val feedback = values.values.filterIsInstance<LinkedExpressionValue.Failure>().map { it.code }.toSet()
        val derived = step.posting.copy(references = step.posting.references.map { reference ->
            reference.mapIndexed { index, row ->
                when (val value = values[index]) {
                    is LinkedExpressionValue.Amount -> row.copy(amount = value.value.toPlainString())
                    else -> row
                }
            }
        })
        val continuation = PostingChecker.evaluate(derived, rows)
        if (continuation.result.earnedPoints <= original.result.earnedPoints) {
            return checked(step, block, original, feedback = feedback)
        }
        val transferred = transferredRows(step, continuation)
        return checked(step, block, continuation, transferred,
            feedback + if (transferred.isEmpty()) emptySet() else setOf("follow_through"))
    }

    private fun transferredRows(step: LinkedPostingStep, evaluated: PostingEvaluation): Set<Int> {
        val reference = step.posting.references[evaluated.result.selectedReferenceIndex]
        val tolerance = BigDecimal.parseString(step.posting.tolerance)
        return step.dependencies.map { it.targetRow }.filter { row ->
            evaluated.result.rowScores[row].amountPoints > 0 &&
                (checkNotNull(evaluated.matchedAmounts[row]) -
                    BigDecimal.parseString(checkNotNull(reference[row].amount))).abs() > tolerance
        }.toSet()
    }

    private fun checked(
        step: LinkedPostingStep,
        block: LinkedPostingAnswerStep?,
        evaluated: PostingEvaluation,
        transferred: Set<Int> = emptySet(),
        feedback: Set<String> = emptySet(),
    ) = CheckedLinkedStep(
        LinkedPostingStepResult(step.id, block?.id, evaluated.result, transferred, feedback), evaluated.matchedAmounts,
    )
}
