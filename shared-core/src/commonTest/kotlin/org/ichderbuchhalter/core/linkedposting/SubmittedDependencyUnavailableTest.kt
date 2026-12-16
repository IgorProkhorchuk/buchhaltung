package org.ichderbuchhalter.core.linkedposting

import org.ichderbuchhalter.core.money.MoneyInput
import org.ichderbuchhalter.core.money.MoneyInputResult
import org.ichderbuchhalter.core.posting.credit
import org.ichderbuchhalter.core.posting.debit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SubmittedDependencyUnavailableTest {
    @Test
    fun aMissingPrerequisiteKeepsCanonicalContinuationPointsAndExplainsTheUnavailableDependency() {
        val result = LinkedPostingChecker.check(dependentSpecification(), linkedAnswer().drop(1))

        assertLinkedScore(result, 4, 8, false)
        assertTrue("missing_step" in result.feedbackCodes)
        assertUnavailable(result)
        assertTrue(result.stepResults[1].posting.isCorrect)
    }

    @Test
    fun anUnfinishedSourceAmountDoesNotBorrowTheOtherSideAmount() {
        val result = LinkedPostingChecker.check(dependentSpecification(), linkedAnswer(
            listOf(debit("transit"), credit("cash", "1900.00")), secondAmounts("1900.00"),
        ))

        assertLinkedScore(result, 4, 8, false)
        assertTrue("incomplete" in result.stepResults[0].posting.feedbackCodes)
        assertUnavailable(result)
    }

    @Test
    fun invalidMoneyIsNormalizedAtTheInputBoundaryAndCannotDisableCanonicalScoring() {
        val parsed = MoneyInput.parse("not-a-number", "EUR")
        assertEquals(MoneyInputResult.Invalid, parsed)
        // The supported checker boundary accepts canonical strings or null, never raw invalid text.
        val amount = (parsed as? MoneyInputResult.Complete)?.canonical
        val result = LinkedPostingChecker.check(dependentSpecification(), linkedAnswer(
            listOf(debit("transit", amount), credit("cash", "1900.00")), bankIn,
        ))

        assertLinkedScore(result, 6, 8, false)
        assertUnavailable(result)
        assertTrue(result.stepResults[1].posting.isCorrect)
    }

    @Test
    fun anUnmatchedSourceRowDoesNotInventAZeroAmount() {
        val result = LinkedPostingChecker.check(dependentSpecification(), linkedAnswer(
            listOf(credit("cash", "1900.00")), secondAmounts("0.00"),
        ))

        assertLinkedScore(result, 3, 8, false)
        assertEquals(2, result.stepResults[1].posting.earnedPoints)
        assertUnavailable(result)
    }

    @Test
    fun divisionByZeroInSubmittedDataKeepsCanonicalPointsAndReportsTheArithmeticFailure() {
        val result = divisionWithZeroSubmittedDenominator("2.00")

        assertLinkedScore(result, 8, 10, false)
        assertTrue(result.stepResults[1].posting.isCorrect)
        assertTrue(result.stepResults[1].followThroughRows.isEmpty())
        assertTrue("dependency_division_by_zero" in result.stepResults[1].feedbackCodes)
    }

    @Test
    fun divisionByZeroInSubmittedDataNeverCreditsAnInventedZeroResult() {
        val result = divisionWithZeroSubmittedDenominator("0.00")

        assertLinkedScore(result, 6, 10, false)
        assertEquals(2, result.stepResults[1].posting.earnedPoints)
        assertTrue(result.stepResults[1].followThroughRows.isEmpty())
        assertTrue("dependency_division_by_zero" in result.stepResults[1].feedbackCodes)
    }

    private fun divisionWithZeroSubmittedDenominator(amount: String): LinkedPostingResult {
        val denominator = difference(previousAmount, LinkedPostingExpression.StepAmount("cash-out", 1))
        return LinkedPostingChecker.check(dependentSpecification(
            LinkedPostingExpression.Divide(constant("2000.00"), denominator, 2),
            splitFirst("1500.00", "500.00", "2000.00"), secondAmounts("2.00"),
        ), linkedAnswer(splitFirst("1000.00", "1000.00", "2000.00"), secondAmounts(amount)))
    }

    private fun assertUnavailable(result: LinkedPostingResult) {
        assertTrue(result.stepResults[1].followThroughRows.isEmpty())
        assertTrue("dependency_unavailable" in result.stepResults[1].feedbackCodes)
    }
}
