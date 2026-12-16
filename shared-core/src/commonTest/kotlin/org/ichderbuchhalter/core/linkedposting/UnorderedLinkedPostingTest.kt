package org.ichderbuchhalter.core.linkedposting

import org.ichderbuchhalter.core.posting.credit
import org.ichderbuchhalter.core.posting.debit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class UnorderedLinkedPostingTest {
    @Test
    fun reversedWholeBlocksEarnFullPointsWhenChronologyIsNotFixed() {
        val result = LinkedPostingChecker.check(linkedSpecification(StepChronology.UNORDERED), listOf(
            LinkedPostingAnswerStep("block-a", bankIn), LinkedPostingAnswerStep("block-b", cashOut),
        ))

        assertLinkedScore(result, 8, 8, true)
        assertEquals(listOf("block-b", "block-a"), result.stepResults.map { it.answerStepId })
    }

    @Test
    fun wholeBlockAssignmentMaximizesTheTotalInsteadOfTakingTheFirstLocalMaximum() {
        val first = listOf(debit("cash", "2000.00"), credit("bank", "2000.00"))
        val second = listOf(debit("cash", "2000.00"), credit("payable", "2000.00"))
        val specification = LinkedPostingSpecification(StepChronology.UNORDERED, listOf(
            linkedStep("first", first), linkedStep("second", second),
        ))
        // Scores against the two answers are [3, 2] and [4, 1]; greedy matching would earn 4 instead of 6.
        val result = LinkedPostingChecker.check(specification, listOf(
            LinkedPostingAnswerStep("a", second),
            LinkedPostingAnswerStep("b", listOf(debit("goods", "2000.00"), credit("bank", "1000.00"))),
        ))

        assertLinkedScore(result, 6, 8, false)
        assertEquals(listOf("b", "a"), result.stepResults.map { it.answerStepId })
        assertEquals(listOf(2, 4), result.stepResults.map { it.posting.earnedPoints })
    }

    @Test
    fun debitAndCreditRowsCannotMoveBetweenBlocksToConstructCorrectSteps() {
        val result = LinkedPostingChecker.check(linkedSpecification(StepChronology.UNORDERED), listOf(
            LinkedPostingAnswerStep("debits", listOf(cashOut[0], bankIn[0])),
            LinkedPostingAnswerStep("credits", listOf(cashOut[1], bankIn[1])),
        ))

        assertLinkedScore(result, 4, 8, false)
        assertEquals(listOf(2, 2), result.stepResults.map { it.posting.earnedPoints })
        assertTrue(result.stepResults.all { "unbalanced" in it.posting.feedbackCodes })
    }

    @Test
    fun oneAnswerBlockCannotBeReusedForTwoIdenticalReferenceSteps() {
        val specification = LinkedPostingSpecification(StepChronology.UNORDERED, listOf(
            linkedStep("first", cashOut), linkedStep("second", cashOut),
        ))

        val result = LinkedPostingChecker.check(specification, listOf(LinkedPostingAnswerStep("only", cashOut)))

        assertLinkedScore(result, 4, 8, false)
        assertEquals(1, result.stepResults.count { it.answerStepId == "only" })
        assertEquals(1, result.stepResults.count { it.answerStepId == null })
        assertTrue("missing_step" in result.feedbackCodes)
    }

    @Test
    fun fewerAnswersThanReferencesKeepMissingStepsAtZeroWithoutShiftingTheCorrectMatch() {
        val specification = linkedSpecification(StepChronology.UNORDERED).let {
            it.copy(steps = it.steps + linkedStep("third", listOf(debit("goods", "700.00"), credit("payable", "700.00"))))
        }

        val result = LinkedPostingChecker.check(specification, listOf(LinkedPostingAnswerStep("only", bankIn)))

        assertLinkedScore(result, 4, 12, false)
        assertEquals(listOf(null, "only", null), result.stepResults.map { it.answerStepId })
        assertTrue("missing_step" in result.feedbackCodes)
    }

    @Test
    fun extraUnmatchedBlockDoesNotIncreaseTheMaximumOrAllowFullCorrectness() {
        val result = LinkedPostingChecker.check(linkedSpecification(StepChronology.UNORDERED), linkedAnswer() +
            LinkedPostingAnswerStep("extra", listOf(debit("goods", "700.00"), credit("payable", "700.00"))))

        assertLinkedScore(result, 8, 8, false)
        assertTrue("extra_step" in result.feedbackCodes)
    }

    @Test
    fun tiedWholeBlockMatchesUseReferenceOrderAndThenAnswerOrderDeterministically() {
        val specification = LinkedPostingSpecification(StepChronology.UNORDERED, listOf(
            linkedStep("first", cashOut), linkedStep("second", cashOut),
        ))
        val answer = listOf(LinkedPostingAnswerStep("a", cashOut), LinkedPostingAnswerStep("b", cashOut))

        val result = LinkedPostingChecker.check(specification, answer)

        assertLinkedScore(result, 8, 8, true)
        assertEquals(listOf("a", "b"), result.stepResults.map { it.answerStepId })
        assertEquals(result, LinkedPostingChecker.check(specification, answer))
    }
}
