package org.ichderbuchhalter.core.balancechange

import org.ichderbuchhalter.core.money.MoneyInput
import org.ichderbuchhalter.core.money.MoneyInputResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Editable text is normalized at the input boundary; the checker receives canonical money. */
class BalanceChangeMoneyInputTest {
    @Test
    fun zeroInEquivalentInputFormatsEarnsTheDeltaPointForAnAssetExchange() {
        listOf("0", "000", "0.00", "0,00", "+0,00", "-0,00").forEach { raw ->
            val parsed = MoneyInput.parse(raw, "EUR", allowSign = true)
            assertEquals(MoneyInputResult.Complete("0.00"), parsed, raw)
            val result = BalanceChangeChecker("asset_exchange", "0.00")
                .check("asset_exchange", (parsed as MoneyInputResult.Complete).canonical)

            assertEquals(2, result.earnedPoints, raw)
            assertTrue(result.isCorrect, raw)
        }
    }

    @Test
    fun signedAmountsUseMinorUnitsAndCurrencyWithoutChangingTheScore() {
        listOf(
            Triple("-70000", "EUR", "-700.00"),
            Triple("-700,00 €", "EUR", "-700.00"),
            Triple("-700.00 грн", "UAH", "-700.00"),
            Triple("+120000", "EUR", "1200.00"),
            Triple("+1 200,00 UAH", "UAH", "1200.00"),
        ).forEach { (raw, currency, expected) ->
            val parsed = MoneyInput.parse(raw, currency, allowSign = true)
            assertEquals(MoneyInputResult.Complete(expected), parsed, raw)
            val type = if (expected.startsWith('-')) "decrease_both" else "increase_both"
            val result = BalanceChangeChecker(type, expected)
                .check(type, (parsed as MoneyInputResult.Complete).canonical)

            assertEquals(2, result.earnedPoints, raw)
            assertTrue(result.isCorrect, raw)
        }
    }
}
