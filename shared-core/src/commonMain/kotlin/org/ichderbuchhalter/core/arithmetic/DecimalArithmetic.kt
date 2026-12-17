package org.ichderbuchhalter.core.arithmetic

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.ionspin.kotlin.bignum.integer.BigInteger

/** Fractional scale and HALF_UP, independent of BigNum's significant-digit precision. */
internal object DecimalArithmetic {
    fun round(value: BigDecimal, scale: Int): BigDecimal = value.roundToDigitPositionAfterDecimalPoint(
        scale.toLong(), RoundingMode.ROUND_HALF_AWAY_FROM_ZERO,
    )

    fun divide(left: BigDecimal, right: BigDecimal, scale: Int): BigDecimal {
        // Divide integer significands at the requested decimal scale, with one exact HALF_UP rounding.
        // DecimalMode's significant-digit precision is not a count of fractional digits.
        val power = left.exponent - left.precision - right.exponent + right.precision + scale
        val numerator = left.significand.abs() * BigInteger.TEN.pow(maxOf(power, 0))
        val denominator = right.significand.abs() * BigInteger.TEN.pow(maxOf(-power, 0))
        val (quotient, remainder) = numerator.divideAndRemainder(denominator)
        val magnitude = if (remainder * BigInteger.TWO >= denominator) quotient + BigInteger.ONE else quotient
        val signed = if ((left < BigDecimal.ZERO) != (right < BigDecimal.ZERO)) -magnitude else magnitude
        return BigDecimal.fromBigInteger(signed).moveDecimalPoint(-scale)
    }
}
