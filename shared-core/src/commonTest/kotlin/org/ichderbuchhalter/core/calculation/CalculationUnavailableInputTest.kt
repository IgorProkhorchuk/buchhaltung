package org.ichderbuchhalter.core.calculation

import kotlin.test.*

class CalculationUnavailableInputTest {
    @Test
    fun emptyAnswerKeepsTheAuthoredMaximumWithoutAwardingPoints() {
        val result = CalculationChecker.check(discountSpecification(), CalculationAnswer(emptyList()))

        assertScore(result, 0, 2, false)
        assertTrue("missing_field" in result.feedbackCodes)
        assertEquals(listOf("discount", "payable"), result.fieldResults.map { it.id })
    }

    @Test
    fun missingSourceDoesNotDisableCanonicalContinuationScoring() {
        val result = CalculationChecker.check(discountSpecification(), CalculationAnswer(discountAnswer().fields.drop(1)))

        assertScore(result, 1, 2, false)
        assertTrue("missing_field" in result.feedbackCodes)
        assertUnavailable(result)
    }

    @Test
    fun unfinishedSourceIsNotSubstitutedWithZero() {
        val result = CalculationChecker.check(discountSpecification(), discountAnswer(null, "1000.00"))

        assertScore(result, 0, 2, false)
        assertTrue("incomplete" in result.fieldResults[0].feedbackCodes)
        assertUnavailable(result)
    }

    @Test
    fun nonnumericSourceIsUnavailableWithoutThrowingOrInventingZero() {
        val result = CalculationChecker.check(discountSpecification(), discountAnswer("NaN", "1000.00"))

        assertScore(result, 0, 2, false)
        assertTrue("invalid_amount" in result.fieldResults[0].feedbackCodes)
        assertUnavailable(result)
    }

    @Test
    fun malformedSourceStillAllowsAnIndependentlyCanonicalAnswer() {
        val result = CalculationChecker.check(discountSpecification(), discountAnswer("not-a-number"))

        assertScore(result, 1, 2, false)
        assertUnavailable(result)
    }

    @Test
    fun excessMoneyPrecisionIsNotSilentlyRoundedIntoACorrectAnswer() {
        val result = CalculationChecker.check(discountSpecification(), discountAnswer("100.001"))

        assertScore(result, 1, 2, false)
        assertTrue("invalid_amount" in result.fieldResults[0].feedbackCodes)
        assertUnavailable(result)
    }

    @Test
    fun divisionBySubmittedZeroKeepsCanonicalPointsAndExplainsTheUnavailableFormula() {
        val result = dividedAnswer("0.50")

        assertScore(result, 1, 2, false)
        assertTrue("dependency_division_by_zero" in result.fieldResults[1].feedbackCodes)
        assertTrue(result.fieldResults[1].followThroughSources.isEmpty())
    }

    @Test
    fun divisionBySubmittedZeroNeverAwardsAnInventedZeroResult() {
        val result = dividedAnswer("0.00")

        assertScore(result, 0, 2, false)
        assertTrue("dependency_division_by_zero" in result.fieldResults[1].feedbackCodes)
        assertTrue(result.fieldResults[1].followThroughSources.isEmpty())
    }

    private fun dividedAnswer(value: String) = transferArithmetic(
        CalculationExpression.Divide(constant("1.00"), answerField("source"), 2),
        "2.00", "0.50", "0.00", value,
    )

    private fun assertUnavailable(result: CalculationResult) {
        assertTrue("dependency_unavailable" in result.fieldResults[1].feedbackCodes)
        assertTrue(result.fieldResults[1].followThroughSources.isEmpty())
    }
}
