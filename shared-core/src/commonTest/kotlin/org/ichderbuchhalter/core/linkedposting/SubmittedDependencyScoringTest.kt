package org.ichderbuchhalter.core.linkedposting

import org.ichderbuchhalter.core.posting.credit
import org.ichderbuchhalter.core.posting.debit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SubmittedDependencyScoringTest {
    @Test
    fun aCorrectContinuationOfAWrongAmountEarnsPointsWithoutCorrectingTheEarlierError() {
        val result = LinkedPostingChecker.check(dependentSpecification(),
            linkedAnswer(firstAmounts("1900.00"), secondAmounts("1900.00")))

        assertLinkedScore(result, 6, 8, false)
        assertEquals(listOf(2, 4), result.stepResults.map { it.posting.earnedPoints })
        assertTrue("wrong_amount" in result.stepResults[0].posting.feedbackCodes)
        assertTransferred(result)
    }

    @Test
    fun aCanonicalContinuationRemainsCorrectWhenTheEarlierAmountIsWrong() {
        val result = LinkedPostingChecker.check(dependentSpecification(), linkedAnswer(first = firstAmounts("1900.00")))

        assertLinkedScore(result, 6, 8, false)
        assertTrue(result.stepResults[1].posting.isCorrect)
        assertTrue(result.stepResults[1].followThroughRows.isEmpty())
        assertTrue(result.stepResults[1].feedbackCodes.isEmpty())
    }

    @Test
    fun coincidentCanonicalAndSubmittedAmountsNeverDoubleTheScoreOrClaimAssistance() {
        val result = LinkedPostingChecker.check(dependentSpecification(), linkedAnswer())

        assertLinkedScore(result, 8, 8, true)
        assertTrue(result.stepResults.all { it.followThroughRows.isEmpty() && it.feedbackCodes.isEmpty() })
    }

    @Test
    fun noneModeKeepsIndependentScoringEvenWhenDependencyDescriptionsArePresent() {
        val specification = dependentSpecification().copy(followThrough = LinkedPostingFollowThrough.NONE)
        val result = LinkedPostingChecker.check(specification,
            linkedAnswer(firstAmounts("1900.00"), secondAmounts("1900.00")))

        assertLinkedScore(result, 4, 8, false)
        assertTrue(result.stepResults.all { it.followThroughRows.isEmpty() && it.feedbackCodes.isEmpty() })
    }

    @Test
    fun aWrongContinuationCannotReceiveAmountPointsJustBecauseThePrerequisiteWasWrong() {
        val result = LinkedPostingChecker.check(dependentSpecification(),
            linkedAnswer(firstAmounts("1900.00"), secondAmounts("1800.00")))

        assertLinkedScore(result, 4, 8, false)
        assertTrue(result.stepResults[1].followThroughRows.isEmpty())
        assertTrue("wrong_amount" in result.stepResults[1].posting.feedbackCodes)
    }

    @Test
    fun mirroredAccountsKeepOnlyTransferredAmountPointsAndRemainIncorrect() {
        val result = LinkedPostingChecker.check(dependentSpecification(), linkedAnswer(
            firstAmounts("1900.00"), listOf(debit("transit", "1900.00"), credit("bank", "1900.00")),
        ))

        assertLinkedScore(result, 4, 8, false)
        assertEquals(setOf(0, 1), result.stepResults[1].followThroughRows)
        assertTrue("mirrored_sides" in result.stepResults[1].posting.feedbackCodes)
        assertFalse(result.stepResults[1].posting.isCorrect)
    }

    @Test
    fun onlyExplicitlyDependentRowsCanReceiveTransferredAmountPoints() {
        val base = dependentSpecification()
        val second = base.steps[1].copy(dependencies = base.steps[1].dependencies.take(1))
        val result = LinkedPostingChecker.check(base.copy(steps = listOf(base.steps[0], second)), linkedAnswer(
            firstAmounts("1900.00"), listOf(debit("bank", "1900.00"), credit("transit", "2000.00")),
        ))

        assertLinkedScore(result, 6, 8, false)
        assertEquals(setOf(0), result.stepResults[1].followThroughRows)
        assertTrue("unbalanced" in result.stepResults[1].posting.feedbackCodes)
    }

    @Test
    fun canonicalAndDerivedReferencesCannotBeMixedRowByRowToInflateTheScore() {
        val result = LinkedPostingChecker.check(dependentSpecification(), linkedAnswer(
            firstAmounts("1900.00"), listOf(debit("bank", "2000.00"), credit("transit", "1900.00")),
        ))

        assertLinkedScore(result, 5, 8, false)
        assertEquals(3, result.stepResults[1].posting.earnedPoints)
        assertTrue("unbalanced" in result.stepResults[1].posting.feedbackCodes)
    }

    @Test
    fun anExtraRowDoesNotBecomeCorrectWhenAllRequiredComponentsEarnTransferredPoints() {
        val result = LinkedPostingChecker.check(dependentSpecification(), linkedAnswer(
            firstAmounts("1900.00"), secondAmounts("1900.00") + debit("goods", "1.00"),
        ))

        assertLinkedScore(result, 6, 8, false)
        assertEquals(setOf(0, 1), result.stepResults[1].followThroughRows)
        assertTrue("extra_row" in result.stepResults[1].posting.feedbackCodes)
        assertFalse(result.stepResults[1].posting.isCorrect)
    }

    @Test
    fun aThirdStepUsesTheSecondSubmittedAmountWithoutRepairingEitherEarlierMistake() {
        val base = dependentSpecification()
        val third = linkedStep("third", cashOut).copy(dependencies = listOf(
            LinkedPostingDependency(0, LinkedPostingExpression.StepAmount("bank-in", 0)),
            LinkedPostingDependency(1, LinkedPostingExpression.StepAmount("bank-in", 0)),
        ))
        val result = LinkedPostingChecker.check(base.copy(steps = base.steps + third), linkedAnswer(
            firstAmounts("1900.00"), secondAmounts("1800.00"),
        ) + LinkedPostingAnswerStep("third", firstAmounts("1800.00")))

        assertLinkedScore(result, 8, 12, false)
        assertEquals(listOf(2, 2, 4), result.stepResults.map { it.posting.earnedPoints })
        assertEquals(setOf(0, 1), result.stepResults[2].followThroughRows)
        assertTrue("follow_through" in result.stepResults[2].feedbackCodes)
    }
}
