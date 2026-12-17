package org.ichderbuchhalter.core.calculation

import kotlin.test.Test

class CalculationArithmeticTest {
    @Test
    fun additionPreservesCentsBeyondDoublePrecision() {
        val result = transferArithmetic(add(answerField("source"), constant("0.01")),
            "9007199254740993.01", "9007199254740993.02", "9007199254740993.02", "9007199254740993.03")

        assertScore(result, 1, 2, false)
        assertTransferred(result, "result", "source")
    }

    @Test
    fun subtractionUsesTheSubmittedSignedValue() {
        val result = transferArithmetic(subtract(constant("1.00"), answerField("source")),
            "2.00", "-1.00", "3.00", "-2.00")

        assertScore(result, 1, 2, false)
        assertTransferred(result, "result", "source")
    }

    @Test
    fun multiplicationComputesRatesExactly() {
        val result = transferArithmetic(multiply(answerField("source"), constant("0.19")),
            "1000.00", "190.00", "900.00", "171.00")

        assertScore(result, 1, 2, false)
        assertTransferred(result, "result", "source")
    }

    @Test
    fun divisionHonorsItsExplicitScaleAndHalfUp() {
        val result = transferArithmetic(CalculationExpression.Divide(answerField("source"), constant("8"), 2),
            "1.00", "0.13", "3.00", "0.38")

        assertScore(result, 1, 2, false)
        assertTransferred(result, "result", "source")
    }

    @Test
    fun explicitFinalRoundFollowsHigherPrecisionDivision() {
        val formula = CalculationExpression.Round(CalculationExpression.Divide(answerField("source"), constant("3"), 8), 2)
        val result = transferArithmetic(formula, "1000.00", "333.33", "1100.00", "366.67")

        assertScore(result, 1, 2, false)
        assertTransferred(result, "result", "source")
    }

    @Test
    fun positiveHalfCentRoundsAwayFromZero() {
        val formula = CalculationExpression.Round(multiply(answerField("source"), constant("0.005")), 2)
        val result = transferArithmetic(formula, "1.00", "0.01", "3.00", "0.02")

        assertScore(result, 1, 2, false)
        assertTransferred(result, "result", "source")
    }

    @Test
    fun negativeHalfCentRoundsAwayFromZero() {
        val formula = CalculationExpression.Round(multiply(answerField("source"), constant("-0.005")), 2)
        val result = transferArithmetic(formula, "1.00", "-0.01", "3.00", "-0.02")

        assertScore(result, 1, 2, false)
        assertTransferred(result, "result", "source")
    }

    @Test
    fun intermediateProductsAreNotRoundedBeforeTheAuthoredRoundNode() {
        val component = multiply(answerField("source"), constant("0.005"))
        val result = transferArithmetic(CalculationExpression.Round(add(component, component), 2),
            "1.00", "0.01", "3.00", "0.03")

        assertScore(result, 1, 2, false)
        assertTransferred(result, "result", "source")
    }

    @Test
    fun decimalDependenciesRetainThreePlacesWithoutMoneyRounding() {
        val result = transferArithmetic(multiply(answerField("source"), constant("0.5")),
            "0.250", "0.125", "0.350", "0.175", CalculationInputKind.DECIMAL, 3)

        assertScore(result, 1, 2, false)
        assertTransferred(result, "result", "source")
    }

    @Test
    fun explicitRoundToWholeUnitsDoesNotDependOnDecimalPrecisionDefaults() {
        val result = transferArithmetic(CalculationExpression.Round(answerField("source"), 0),
            "1.40", "1.00", "2.50", "3.00")

        assertScore(result, 1, 2, false)
        assertTransferred(result, "result", "source")
    }
}
