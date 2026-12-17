package org.ichderbuchhalter.core.fullcycle

/** Scores all four stages without repairing earlier errors or inventing missing dependencies. */
object FullCycleChecker {
    fun check(specification: FullCycleSpecification, answer: FullCycleAnswer): FullCycleResult {
        val input = FullCycleInput(specification, answer)
        val postings = specification.operations.map { FullCyclePosting(it, input.operations[it.id]) }
        val ledger = FullCycleLedger(specification, input, postings)
        val scores = FullCycleScoring(specification, input, ledger)
        val operations = postings.map { it.result }
        val earned = scores.opening.sumOf { it.score.earnedPoints } + operations.sumOf { it.posting.earnedPoints } +
            scores.closing.sumOf { it.debitTurnover.earnedPoints + it.creditTurnover.earnedPoints + it.balance.earnedPoints } +
            scores.balance.sumOf { it.score.earnedPoints }
        val maximum = scores.opening.size + operations.sumOf { it.posting.maxPoints } + scores.closing.size * 3 + scores.balance.size
        val feedback = input.feedbackCodes + scores.feedbackCodes
        return FullCycleResult(scores.opening, operations, scores.closing, scores.balance, earned, maximum,
            earned == maximum && feedback.isEmpty() && operations.all { it.posting.isCorrect }, feedback)
    }
}
