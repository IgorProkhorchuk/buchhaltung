package org.ichderbuchhalter.trainer

import org.ichderbuchhalter.core.linkedposting.LinkedPostingAnswerStep
import org.ichderbuchhalter.core.linkedposting.LinkedPostingChecker
import org.ichderbuchhalter.core.linkedposting.LinkedPostingResult

internal data class CheckedLinkedPosting(val result: LinkedPostingResult, val inputs: Map<String, PostingInput>)

/** Normalizes each draft once, preserving input diagnostics alongside the shared core result. */
internal class LinkedPostingSubmission(private val model: LinkedPostingModel) {
    fun check(draft: LinkedPostingDraft): CheckedLinkedPosting {
        val inputs = model.steps.associate { step ->
            step.id to PostingSubmission(step.model).prepare(draft.steps.getValue(step.id))
        }
        val answer = model.steps.filter { step ->
            val input = draft.steps.getValue(step.id)
            (input.debit + input.credit).any { it.account.isNotBlank() || it.amount.isNotBlank() }
        }.map { LinkedPostingAnswerStep(it.id, inputs.getValue(it.id).rows) }
        val result = LinkedPostingChecker.check(model.specification, answer)
        val steps = result.stepResults.map { step ->
            val codes = inputs[step.answerStepId]?.feedbackCodes.orEmpty()
            step.copy(posting = step.posting.copy(feedbackCodes = step.posting.feedbackCodes + codes))
        }
        return CheckedLinkedPosting(result.copy(stepResults = steps,
            isCorrect = result.isCorrect && inputs.values.all { it.feedbackCodes.isEmpty() }), inputs)
    }
}
