package org.ichderbuchhalter.core.money

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** BigNum 0.3.10 guarantees required by T-007, exercised identically on JVM and JS. */
class DecimalArithmeticContractTest {
    @Test
    fun decimalAdditionAndSubtractionPreserveCentsBeyondDoublePrecision() {
        val balance = decimal("9007199254740993.01")
        val cent = decimal("0.01")

        assertDecimal("9007199254740993.02", balance + cent)
        assertDecimal("9007199254740993.00", balance - cent)
        assertDecimal("0.30", decimal("0.10") + decimal("0.20"))
    }

    @Test
    fun multiplicationPreservesFractionalCentsUntilExplicitRounding() {
        val tax = decimal("19.99") * decimal("0.19")

        assertDecimal("3.7981", tax)
        assertDecimal("3.80", tax.roundToDigitPositionAfterDecimalPoint(2, halfUp))
    }

    @Test
    fun halfUpRoundsTiesAwayFromZeroAndOtherValuesToTheNearestCent() {
        val cases = listOf(
            "1.0049" to "1.00", "1.005" to "1.01", "1.0051" to "1.01",
            "-1.0049" to "-1.00", "-1.005" to "-1.01", "-1.0051" to "-1.01",
            "0.005" to "0.01", "-0.005" to "-0.01", "9.995" to "10.00",
        )

        cases.forEach { (raw, expected) ->
            assertDecimal(expected, decimal(raw).roundToDigitPositionAfterDecimalPoint(2, halfUp), raw)
        }
    }

    @Test
    fun divisionUsesExplicitScaleAndHalfUpForPositiveAndNegativeAmounts() {
        val mode = DecimalMode(decimalPrecision = 34, roundingMode = halfUp, scale = 2)

        assertDecimal("0.33", decimal("1").divide(decimal("3"), mode))
        assertDecimal("0.67", decimal("2").divide(decimal("3"), mode))
        assertDecimal("0.13", decimal("1").divide(decimal("8"), mode))
        assertDecimal("-0.13", decimal("-1").divide(decimal("8"), mode))
        assertFailsWith<ArithmeticException> { decimal("1").divide(decimal("0"), mode) }
    }

    @Test
    fun finalRoundingDoesNotSilentlyRoundEveryIntermediateValue() {
        val component = decimal("0.005")
        val finalOnly = (component + component).roundToDigitPositionAfterDecimalPoint(2, halfUp)
        val eachStep = component.roundToDigitPositionAfterDecimalPoint(2, halfUp) +
            component.roundToDigitPositionAfterDecimalPoint(2, halfUp)

        assertDecimal("0.01", finalOnly)
        assertDecimal("0.02", eachStep)
    }

    private fun decimal(value: String) = BigDecimal.parseString(value)

    private fun assertDecimal(expected: String, actual: BigDecimal, message: String = expected) {
        assertEquals(0, decimal(expected).compareTo(actual), "$message; actual: ${actual.toPlainString()}")
    }

    private val halfUp = RoundingMode.ROUND_HALF_AWAY_FROM_ZERO
}
