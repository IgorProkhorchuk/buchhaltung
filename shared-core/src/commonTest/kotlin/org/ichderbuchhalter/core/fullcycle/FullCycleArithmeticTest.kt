package org.ichderbuchhalter.core.fullcycle

import org.ichderbuchhalter.core.posting.credit
import org.ichderbuchhalter.core.posting.debit
import kotlin.test.Test

class FullCycleArithmeticTest {
    @Test
    fun centSubtractionBeyondJavascriptIntegerPrecisionKeepsTheExactClosingBalance() {
        val specification = cycleSpecification().copy(
            opening = listOf(debit("bank", "9007199254740993.00"), credit("equity", "9007199254740993.00")),
            operations = listOf(cycleOperation("reduce", debit("equity", "0.01"), credit("bank", "0.01"))),
            closingReference = listOf(
                cycleClosing("bank", "0.00", "0.01", debit("bank", "9007199254740992.99")),
                cycleClosing("equity", "0.01", "0.00", credit("equity", "9007199254740992.99")),
            ),
            balanceReference = listOf(debit("bank", "9007199254740992.99"), credit("equity", "9007199254740992.99")),
        )
        val result = FullCycleChecker.check(specification, cycleAnswer(specification))

        assertCycleScore(result, 14, 14, true)
    }

    @Test
    fun addingDecimalTurnoversDoesNotCreateBinaryFloatingPointDifferences() {
        val specification = cycleSpecification().copy(
            opening = listOf(debit("bank", "1.00"), credit("equity", "1.00")),
            operations = listOf(
                cycleOperation("first", debit("equity", "0.10"), credit("bank", "0.10")),
                cycleOperation("second", debit("equity", "0.20"), credit("bank", "0.20")),
            ),
            closingReference = listOf(
                cycleClosing("bank", "0.00", "0.30", debit("bank", "0.70")),
                cycleClosing("equity", "0.30", "0.00", credit("equity", "0.70")),
            ),
            balanceReference = listOf(debit("bank", "0.70"), credit("equity", "0.70")),
        )
        val result = FullCycleChecker.check(specification, cycleAnswer(specification))

        assertCycleScore(result, 18, 18, true)
    }
}
