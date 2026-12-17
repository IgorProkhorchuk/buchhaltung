package org.ichderbuchhalter.core.calculation

import kotlin.test.*

class CalculationScoringTest {
    @Test
    fun canonicalAnswersEarnOnePointPerFieldWithoutClaimingFollowThrough() {
        val result = CalculationChecker.check(discountSpecification(), discountAnswer())

        assertScore(result, 2, 2, true)
        assertEquals(listOf("discount", "payable"), result.fieldResults.map { it.id })
        assertEquals(listOf(1, 1), result.fieldResults.map { it.earnedPoints })
        assertTrue(result.fieldResults.all { it.feedbackCodes.isEmpty() && it.followThroughSources.isEmpty() })
        assertTrue(result.feedbackCodes.isEmpty())
        assertNull(result.posting)
    }

    @Test
    fun independentWrongAnswerLosesOnlyItsOwnPoint() {
        val result = CalculationChecker.check(discountSpecification(), discountAnswer(payable = "899.00"))

        assertScore(result, 1, 2, false)
        assertEquals(listOf(1, 0), result.fieldResults.map { it.earnedPoints })
        assertTrue("wrong_amount" in result.fieldResults[1].feedbackCodes)
    }

    @Test
    fun arbitraryNumbersEarnNoPoints() {
        val result = CalculationChecker.check(discountSpecification(), discountAnswer("17.00", "24.00"))

        assertScore(result, 0, 2, false)
        assertTrue(result.fieldResults.all { "wrong_amount" in it.feedbackCodes })
    }

    @Test
    fun decimalFieldUsesItsDeclaredScaleWithoutTreatingDigitsAsImplicitCents() {
        val specification = CalculationSpecification(emptyMap(), listOf(
            CalculationField("rate", "-0.125", constant("-0.125"), CalculationInputKind.DECIMAL, 3),
        ))
        val result = CalculationChecker.check(specification, CalculationAnswer(listOf(CalculationFieldAnswer("rate", "-0.125"))))

        assertScore(result, 1, 1, true)
    }

    @Test
    fun defaultZeroToleranceRejectsOneCentDifference() {
        val result = CalculationChecker.check(discountSpecification(), discountAnswer(payable = "900.01"))

        assertScore(result, 1, 2, false)
    }

    @Test
    fun explicitOneCentToleranceIncludesBothBoundaryDirections() {
        val specification = discountSpecification().copy(tolerance = "0.01")
        for (value in listOf("899.99", "900.01")) {
            val result = CalculationChecker.check(specification, discountAnswer(payable = value))
            assertScore(result, 2, 2, true)
            assertTrue(result.fieldResults[1].followThroughSources.isEmpty())
        }
    }

    @Test
    fun differenceBeyondExplicitToleranceIsRejected() {
        val result = CalculationChecker.check(discountSpecification().copy(tolerance = "0.01"), discountAnswer(payable = "900.02"))

        assertScore(result, 1, 2, false)
    }

    @Test
    fun oppositeSignsDoNotBecomeEquivalentThroughAbsoluteValueComparison() {
        val specification = CalculationSpecification(emptyMap(), listOf(CalculationField("result", "-10.00", constant("-10.00"))))
        val result = CalculationChecker.check(specification, CalculationAnswer(listOf(CalculationFieldAnswer("result", "10.00"))))

        assertScore(result, 0, 1, false)
    }
}
