package org.ichderbuchhalter.core.linkedposting

import org.ichderbuchhalter.core.posting.PostingRow
import org.ichderbuchhalter.core.posting.PostingSpecification
import org.ichderbuchhalter.core.posting.credit
import org.ichderbuchhalter.core.posting.debit
import kotlin.test.assertEquals

internal val cashOut = listOf(debit("transit", "2000.00"), credit("cash", "2000.00"))
internal val bankIn = listOf(debit("bank", "2000.00"), credit("transit", "2000.00"))

internal fun linkedStep(id: String, rows: List<PostingRow>): LinkedPostingStep = LinkedPostingStep(
    id, PostingSpecification(setOf("cash", "bank", "transit", "goods", "payable"), listOf(rows)),
)

internal fun linkedSpecification(chronology: StepChronology = StepChronology.FIXED): LinkedPostingSpecification =
    LinkedPostingSpecification(chronology, listOf(linkedStep("cash-out", cashOut), linkedStep("bank-in", bankIn)))

internal fun linkedAnswer(first: List<PostingRow> = cashOut, second: List<PostingRow> = bankIn) = listOf(
    LinkedPostingAnswerStep("cash-out", first), LinkedPostingAnswerStep("bank-in", second),
)

internal fun assertLinkedScore(result: LinkedPostingResult, earned: Int, maximum: Int, correct: Boolean) {
    assertEquals(earned, result.earnedPoints, "Sum of independent step scores")
    assertEquals(maximum, result.maxPoints, "Maximum depends only on reference steps")
    assertEquals(correct, result.isCorrect, "Full correctness includes step and row diagnostics")
    assertEquals(earned, result.stepResults.sumOf { it.posting.earnedPoints })
    assertEquals(maximum, result.stepResults.sumOf { it.posting.maxPoints })
}
