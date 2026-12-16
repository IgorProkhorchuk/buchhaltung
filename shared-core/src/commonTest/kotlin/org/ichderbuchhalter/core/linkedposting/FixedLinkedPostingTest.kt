package org.ichderbuchhalter.core.linkedposting

import org.ichderbuchhalter.core.posting.PostingChecker
import org.ichderbuchhalter.core.posting.credit
import org.ichderbuchhalter.core.posting.debit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FixedLinkedPostingTest {
    @Test
    fun correctDocumentStepsEarnEightPointsWithoutATransitOrBalanceBonus() {
        val result = LinkedPostingChecker.check(linkedSpecification(), linkedAnswer())

        assertLinkedScore(result, 8, 8, true)
        assertEquals(listOf("cash-out", "bank-in"), result.stepResults.map { it.id })
        assertEquals(listOf("cash-out", "bank-in"), result.stepResults.map { it.answerStepId })
        assertTrue(result.feedbackCodes.isEmpty())
    }

    @Test
    fun wrongFirstStepDoesNotReduceTheCorrectSecondStepScore() {
        val result = LinkedPostingChecker.check(linkedSpecification(), linkedAnswer(
            first = listOf(debit("cash", "1900.00"), credit("transit", "1900.00")),
        ))

        assertLinkedScore(result, 4, 8, false)
        assertEquals(listOf(0, 4), result.stepResults.map { it.posting.earnedPoints })
        assertTrue(result.stepResults[1].posting.isCorrect)
    }

    @Test
    fun mirroredSecondStepRetainsAmountPointsAndReportsItsOwnDiagnostic() {
        val result = LinkedPostingChecker.check(linkedSpecification(), linkedAnswer(
            second = listOf(debit("transit", "2000.00"), credit("bank", "2000.00")),
        ))

        assertLinkedScore(result, 6, 8, false)
        assertEquals(listOf(4, 2), result.stepResults.map { it.posting.earnedPoints })
        assertTrue("mirrored_sides" in result.stepResults[1].posting.feedbackCodes)
        assertTrue(result.stepResults[0].posting.feedbackCodes.isEmpty())
    }

    @Test
    fun directBankToCashPostingCannotBorrowRowsFromTheMissingSecondDocument() {
        val result = LinkedPostingChecker.check(linkedSpecification(), listOf(
            LinkedPostingAnswerStep("cash-out", listOf(debit("bank", "2000.00"), credit("cash", "2000.00"))),
        ))

        assertLinkedScore(result, 3, 8, false)
        assertEquals(listOf(3, 0), result.stepResults.map { it.posting.earnedPoints })
        assertEquals(null, result.stepResults[1].answerStepId)
        assertTrue("missing_step" in result.feedbackCodes)
    }

    @Test
    fun swappingContentsBetweenFixedDocumentsDoesNotMatchThemAsUnorderedSteps() {
        val result = LinkedPostingChecker.check(linkedSpecification(), linkedAnswer(first = bankIn, second = cashOut))

        assertLinkedScore(result, 4, 8, false)
        assertEquals(listOf(2, 2), result.stepResults.map { it.posting.earnedPoints })
    }

    @Test
    fun answerListOrderDoesNotChangeDocumentIdentity() {
        val result = LinkedPostingChecker.check(linkedSpecification(), linkedAnswer().reversed())

        assertLinkedScore(result, 8, 8, true)
        assertEquals(listOf("cash-out", "bank-in"), result.stepResults.map { it.answerStepId })
    }

    @Test
    fun missingFirstDocumentStillAllowsTheSecondDocumentToEarnAllItsPoints() {
        val result = LinkedPostingChecker.check(linkedSpecification(), linkedAnswer().drop(1))

        assertLinkedScore(result, 4, 8, false)
        assertEquals(listOf(0, 4), result.stepResults.map { it.posting.earnedPoints })
        assertTrue("missing_step" in result.feedbackCodes)
    }

    @Test
    fun anEmptyAnswerPreservesTheFullMaximumAndIdentifiesEveryMissingStep() {
        val result = LinkedPostingChecker.check(linkedSpecification(), emptyList())

        assertLinkedScore(result, 0, 8, false)
        assertEquals(listOf(null, null), result.stepResults.map { it.answerStepId })
        assertTrue("missing_step" in result.feedbackCodes)
    }

    @Test
    fun unfinishedRowsPreserveCorrectComponentsAndTheOtherDocumentResult() {
        val specification = linkedSpecification()
        val answer = linkedAnswer(first = listOf(debit("transit"), credit("cash", "2000.00")))

        val result = LinkedPostingChecker.check(specification, answer)

        assertLinkedScore(result, 7, 8, false)
        assertEquals(PostingChecker.check(specification.steps[0].posting, answer[0].rows), result.stepResults[0].posting)
        assertTrue("incomplete" in result.stepResults[0].posting.feedbackCodes)
        assertTrue(result.stepResults[1].posting.isCorrect)
    }
}
