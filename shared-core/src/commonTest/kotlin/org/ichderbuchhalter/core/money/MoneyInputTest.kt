package org.ichderbuchhalter.core.money

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * T-007 entry point: MoneyInput.parse(raw, currency, allowSign).
 * Complete carries a canonical decimal string; Incomplete and Invalid carry no amount.
 * Contract: docs/content-contract.md, section 4.2.
 */
class MoneyInputTest {
    @Test
    fun digitsWithoutASeparatorRepresentMinorUnitsIncludingShortAndZeroInputs() {
        listOf(
            "1000" to "10.00", "100000" to "1000.00", "10" to "0.10",
            "1" to "0.01", "0" to "0.00", "000" to "0.00", "0001" to "0.01",
        ).forEach { (raw, expected) -> assertComplete(raw, expected) }
    }

    @Test
    fun commaAndDotAreEquivalentDecimalSeparatorsWithoutLocaleDependentGuessing() {
        listOf("10.00", "10,00", "010,00").forEach { assertComplete(it, "10.00") }
        listOf("1000.00", "1000,00").forEach { assertComplete(it, "1000.00") }
    }

    @Test
    fun currentCurrencyAndSupportedDigitSpacesDoNotChangeTheAmount() {
        listOf("€100000", "100000 EUR", " EUR 100000 ", "1 000,00 EUR",
            "1\u00a0000,00", "1\u202f000,00").forEach { assertComplete(it, "1000.00") }
        listOf("₴100000", "100000 UAH", "1 000,00 грн").forEach {
            assertComplete(it, "1000.00", currency = "UAH")
        }
    }

    @Test
    fun signedBalanceChangesUseTheSameMinorUnitRule() {
        listOf("-1000" to "-10.00", "-10,00" to "-10.00", "+1000" to "10.00").forEach {
            (raw, expected) -> assertComplete(raw, expected, allowSign = true)
        }
    }

    @Test
    fun postingFieldsRejectSignsRatherThanRemovingThem() {
        listOf("-1000", "+1000", "-10,00", "+0.00").forEach {
            assertEquals(MoneyInputResult.Invalid, MoneyInput.parse(it, "EUR", allowSign = false), it)
        }
    }

    @Test
    fun unfinishedInputRemainsIncompleteInsteadOfBecomingZero() {
        listOf("", " ", "-", "+", "10,", "10,0", "10.", "10.0").forEach {
            assertEquals(MoneyInputResult.Incomplete, MoneyInput.parse(it, "EUR", allowSign = true), it)
        }
    }

    @Test
    fun invalidFormatsAreRejectedWithoutGuessingGroupingOrRounding() {
        listOf("1.000", "1,000", "1.000,00", "1,000.00", "10,,00", "10..00",
            "abc", "1e3", "NaN", "Infinity", "10-00", "10+00", "--1000").forEach {
            assertEquals(MoneyInputResult.Invalid, MoneyInput.parse(it, "EUR", allowSign = true), it)
        }
    }

    @Test
    fun foreignOrRepeatedCurrencyMarkersAreRejected() {
        listOf("₴1000", "1000 UAH", "1000 грн", "€1000 EUR", "€€1000").forEach {
            assertEquals(MoneyInputResult.Invalid, MoneyInput.parse(it, "EUR", allowSign = false), it)
        }
        listOf("€1000", "1000 EUR", "₴1000 грн").forEach {
            assertEquals(MoneyInputResult.Invalid, MoneyInput.parse(it, "UAH", allowSign = false), it)
        }
    }

    @Test
    fun amountsBeyondDoublePrecisionKeepEveryCent() {
        assertComplete("900719925474099301", "9007199254740993.01")
        assertComplete("9007199254740993,01", "9007199254740993.01")
    }

    @Test
    fun canonicalAmountsAreNotScaledAgainWhenParsedAsCompletedInput() {
        listOf("0.01", "0.10", "10.00", "1000.00").forEach { assertComplete(it, it) }
    }

    private fun assertComplete(
        raw: String,
        expected: String,
        currency: String = "EUR",
        allowSign: Boolean = false,
    ) {
        assertEquals(MoneyInputResult.Complete(expected), MoneyInput.parse(raw, currency, allowSign), raw)
    }
}
