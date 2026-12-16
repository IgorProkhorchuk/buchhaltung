package org.ichderbuchhalter.core.linkedposting

import kotlin.test.Test
import kotlin.test.assertTrue

class SubmittedDependencyArithmeticTest {
    @Test
    fun additionPreservesCentsBeyondDoublePrecision() {
        val result = checkArithmetic(sum(previousAmount, constant("0.01")),
            "9007199254740993.01", "9007199254740993.02", "9007199254740993.02", "9007199254740993.03")

        assertLinkedScore(result, 6, 8, false)
        assertTransferred(result)
    }

    @Test
    fun subtractionUsesTheSubmittedAmountWithoutChangingTheCanonicalReference() {
        val result = checkArithmetic(difference(previousAmount, constant("0.01")),
            "2000.00", "1999.99", "1900.00", "1899.99")

        assertLinkedScore(result, 6, 8, false)
        assertTransferred(result)
    }

    @Test
    fun multiplicationComputesTheDependentRateExactly() {
        val result = checkArithmetic(product(previousAmount, constant("0.19")),
            "2000.00", "380.00", "1900.00", "361.00")

        assertLinkedScore(result, 6, 8, false)
        assertTransferred(result)
    }

    @Test
    fun aConstantExpressionDoesNotAcquireTheEarlierWrongAmount() {
        val result = checkArithmetic(constant("2000.00"), "2000.00", "2000.00", "1900.00", "1900.00")

        assertLinkedScore(result, 4, 8, false)
        assertTrue(result.stepResults[1].followThroughRows.isEmpty())
    }

    @Test
    fun divisionUsesItsExplicitScaleAndHalfUpRatherThanTruncation() {
        val result = checkArithmetic(LinkedPostingExpression.Divide(previousAmount, constant("8"), 2),
            "1.00", "0.13", "3.00", "0.38")

        assertLinkedScore(result, 6, 8, false)
        assertTransferred(result)
    }

    @Test
    fun divisionCanRetainIntermediateDigitsUntilAnExplicitFinalRound() {
        val expression = LinkedPostingExpression.Round(
            LinkedPostingExpression.Divide(previousAmount, constant("3"), 8), 2,
        )
        val result = checkArithmetic(expression, "2000.00", "666.67", "1900.00", "633.33")

        assertLinkedScore(result, 6, 8, false)
        assertTransferred(result)
    }

    @Test
    fun positiveHalfCentTiesRoundAwayFromZero() {
        val expression = LinkedPostingExpression.Round(product(previousAmount, constant("0.005")), 2)
        val result = checkArithmetic(expression, "1.00", "0.01", "3.00", "0.02")

        assertLinkedScore(result, 6, 8, false)
        assertTransferred(result)
    }

    @Test
    fun negativeIntermediateTiesRoundAwayFromZeroBeforeFurtherArithmetic() {
        val rounded = LinkedPostingExpression.Round(product(previousAmount, constant("-0.005")), 2)
        val result = checkArithmetic(difference(constant("1"), rounded), "1.00", "1.01", "3.00", "1.02")

        assertLinkedScore(result, 6, 8, false)
        assertTransferred(result)
    }

    @Test
    fun intermediateProductsAreNotRoundedBeforeTheExplicitRoundNode() {
        val component = product(previousAmount, constant("0.005"))
        val expression = LinkedPostingExpression.Round(sum(component, component), 2)
        val result = checkArithmetic(expression, "1.00", "0.01", "3.00", "0.03")

        assertLinkedScore(result, 6, 8, false)
        assertTransferred(result)
    }
}
