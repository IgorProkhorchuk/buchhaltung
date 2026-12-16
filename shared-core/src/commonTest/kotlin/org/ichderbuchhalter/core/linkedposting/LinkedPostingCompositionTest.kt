package org.ichderbuchhalter.core.linkedposting

import org.ichderbuchhalter.core.posting.DuplicatePolicy
import org.ichderbuchhalter.core.posting.PostingChecker
import org.ichderbuchhalter.core.posting.credit
import org.ichderbuchhalter.core.posting.debit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LinkedPostingCompositionTest {
    @Test
    fun alternativeReferencesAreSelectedIndependentlyWithinTheirOwnSteps() {
        val base = linkedSpecification()
        val alternate = listOf(debit("goods", "2000.00"), credit("cash", "2000.00"))
        val first = base.steps[0].copy(posting = base.steps[0].posting.copy(references = listOf(cashOut, alternate)))
        val specification = base.copy(steps = listOf(first, base.steps[1]))
        val answer = linkedAnswer(first = alternate)

        val result = LinkedPostingChecker.check(specification, answer)

        assertLinkedScore(result, 8, 8, true)
        assertEquals(listOf(1, 0), result.stepResults.map { it.posting.selectedReferenceIndex })
        assertEquals(PostingChecker.check(first.posting, answer[0].rows), result.stepResults[0].posting)
    }

    @Test
    fun aggregatePolicyAppliesOnlyToTheStepThatExplicitlyRequestsIt() {
        val base = linkedSpecification()
        val first = base.steps[0].copy(posting = base.steps[0].posting.copy(duplicatePolicy = DuplicatePolicy.AGGREGATE))
        val split = listOf(debit("transit", "1000.00"), debit("transit", "1000.00"), credit("cash", "2000.00"))

        val result = LinkedPostingChecker.check(base.copy(steps = listOf(first, base.steps[1])), linkedAnswer(first = split))

        assertLinkedScore(result, 8, 8, true)
        assertEquals(PostingChecker.check(first.posting, split), result.stepResults[0].posting)
        assertTrue(result.stepResults.all { it.posting.feedbackCodes.isEmpty() })
    }

    @Test
    fun fullComponentPointsWithAnExtraRowStillMakeTheWholeExerciseIncorrect() {
        val result = LinkedPostingChecker.check(linkedSpecification(), linkedAnswer(
            first = cashOut + debit("goods", "1.00"),
        ))

        assertLinkedScore(result, 8, 8, false)
        assertTrue("extra_row" in result.stepResults[0].posting.feedbackCodes)
        assertTrue(result.stepResults[1].posting.isCorrect)
    }

    @Test
    fun explicitToleranceDoesNotLeakIntoTheOtherSteps() {
        val base = linkedSpecification()
        val first = base.steps[0].copy(posting = base.steps[0].posting.copy(tolerance = "0.01"))
        val answer = linkedAnswer(
            first = cashOut.map { it.copy(amount = "1999.99") },
            second = bankIn.map { it.copy(amount = "1999.99") },
        )

        val result = LinkedPostingChecker.check(base.copy(steps = listOf(first, base.steps[1])), answer)

        assertLinkedScore(result, 6, 8, false)
        assertEquals(listOf(4, 2), result.stepResults.map { it.posting.earnedPoints })
    }

    @Test
    fun repeatedDocumentIdCannotAddPointsOrBeAcceptedAsAnotherDocument() {
        val result = LinkedPostingChecker.check(linkedSpecification(), linkedAnswer() +
            LinkedPostingAnswerStep("cash-out", cashOut))

        assertLinkedScore(result, 8, 8, false)
        assertTrue("duplicate_step" in result.feedbackCodes)
        assertEquals(2, result.stepResults.size)
    }

    @Test
    fun unknownFixedDocumentCannotReplaceTheMissingRequiredDocumentEvenWithPerfectRows() {
        val result = LinkedPostingChecker.check(linkedSpecification(), listOf(
            LinkedPostingAnswerStep("unknown-document", cashOut), LinkedPostingAnswerStep("bank-in", bankIn),
        ))

        assertLinkedScore(result, 4, 8, false)
        assertTrue("missing_step" in result.feedbackCodes)
        assertTrue("extra_step" in result.feedbackCodes)
        assertEquals(listOf(null, "bank-in"), result.stepResults.map { it.answerStepId })
    }
}
