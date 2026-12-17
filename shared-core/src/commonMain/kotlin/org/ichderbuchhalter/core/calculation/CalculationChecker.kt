package org.ichderbuchhalter.core.calculation

import org.ichderbuchhalter.core.posting.PostingChecker

/** Scores validated authored fields and an independent optional posting without mutating either input. */
object CalculationChecker {
    fun check(specification: CalculationSpecification, answer: CalculationAnswer): CalculationResult {
        val input = CalculationInput(specification, answer)
        val fields = CalculationFieldScoring(specification).score(input.fields)
        val posting = specification.posting?.let { PostingChecker.check(it, answer.posting.orEmpty()) }
        val earned = fields.sumOf { it.earnedPoints } + (posting?.earnedPoints ?: 0)
        val maximum = fields.size + (posting?.maxPoints ?: 0)
        val feedback = input.feedbackCodes
        val correct = earned == maximum && feedback.isEmpty() && posting?.isCorrect != false &&
            fields.all { (it.feedbackCodes - "follow_through").isEmpty() }
        return CalculationResult(fields, posting, earned, maximum, correct, feedback)
    }
}
