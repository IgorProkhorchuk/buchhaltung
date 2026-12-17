package org.ichderbuchhalter.core.fullcycle

import org.ichderbuchhalter.core.posting.credit
import org.ichderbuchhalter.core.posting.debit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FullCycleIncompleteAnswerTest {
    @Test
    fun anEmptyAnswerKeepsTheReferenceMaximumAndEarnsNoPoints() {
        val answer = FullCycleAnswer(emptyList(), emptyList(), emptyList(), emptyList())
        val result = FullCycleChecker.check(cycleSpecification(), answer)

        assertCycleScore(result, 0)
        assertEquals(4, result.openingResults.size)
        assertEquals(4, result.operationResults.size)
        assertEquals(4, result.closingResults.size)
        assertEquals(4, result.balanceResults.size)
        assertTrue("missing_operation" in result.feedbackCodes)
    }

    @Test
    fun aMissingOpeningAmountCannotBeTreatedAsZeroWhenDerivingTheClosingBalance() {
        val answer = cycleAnswer().withOpening(debit("bank", null))
            .withClosing(cycleClosing("bank", "50.00", "300.00", credit("bank", "250.00")))
        val result = FullCycleChecker.check(cycleSpecification(), answer)

        assertCycleScore(result, 34)
        assertEquals(0, result.opening("bank").earnedPoints)
        assertEquals(1, result.closing("bank").debitTurnover.earnedPoints)
        assertEquals(1, result.closing("bank").creditTurnover.earnedPoints)
        assertUnavailable(result.closing("bank").balance)
    }

    @Test
    fun aMissingOperationDoesNotBecomeAZeroPostingForDependentTurnoversOrBalances() {
        val base = cycleAnswer()
        val answer = base.copy(operations = base.operations.filterNot { it.id == "withdraw" })
            .withClosing(cycleClosing("bank", "50.00", "100.00", debit("bank", "950.00")))
            .withClosing(cycleClosing("cash", "0.00", "100.00", debit("cash", "0.00")))
        val result = FullCycleChecker.check(cycleSpecification(), answer)

        assertCycleScore(result, 28)
        assertEquals(0, result.operation("withdraw").earnedPoints)
        assertTrue("missing_operation" in result.feedbackCodes)
        assertUnavailable(result.closing("bank").creditTurnover)
        assertUnavailable(result.closing("bank").balance)
        assertUnavailable(result.closing("cash").debitTurnover)
        assertEquals(1, result.closing("payable").balance.earnedPoints)
    }

    @Test
    fun aNullPostingAmountMakesItsDependentClosureUnavailableWithoutDiscardingUnrelatedAccounts() {
        val answer = cycleAnswer().withOperation("withdraw", debit("cash", null), credit("bank", "200.00"))
            .withClosing(cycleClosing("cash", "0.00", "100.00", debit("cash", "0.00")))
        val result = FullCycleChecker.check(cycleSpecification(), answer)

        assertEquals(0, result.closing("cash").debitTurnover.earnedPoints)
        assertUnavailable(result.closing("cash").balance)
        assertEquals(1, result.closing("payable").balance.earnedPoints)
        assertEquals(1, result.final("cash").earnedPoints, "Canonical final balance remains a valid alternative")
        assertEquals(36, result.maxPoints)
    }

    @Test
    fun aNonnumericPostingAmountReportsAnErrorRatherThanThrowingOrInventingAZeroDependency() {
        val answer = cycleAnswer().withOperation("withdraw", debit("cash", "not-a-number"), credit("bank", "200.00"))
            .withClosing(cycleClosing("cash", "0.00", "100.00", debit("cash", "0.00")))
        val result = FullCycleChecker.check(cycleSpecification(), answer)

        assertTrue("invalid_amount" in result.operation("withdraw").feedbackCodes)
        assertUnavailable(result.closing("cash").debitTurnover)
        assertUnavailable(result.closing("cash").balance)
        assertEquals(1, result.closing("equity").balance.earnedPoints)
    }

    @Test
    fun aMissingSubmittedClosingBalanceCannotSupplyAZeroToTheFinalBalance() {
        val answer = cycleAnswer().withClosing(cycleClosing("bank", "50.00", "300.00", debit("bank", null)))
            .withBalance(debit("bank", "0.00"))
        val result = FullCycleChecker.check(cycleSpecification(), answer)

        assertCycleScore(result, 34)
        assertUnavailable(result.final("bank"))
    }

    @Test
    fun canonicalClosingAndFinalValuesRemainAvailableWhenEarlierDataIsMissing() {
        val answer = cycleAnswer().withOpening(debit("bank", null))
        val result = FullCycleChecker.check(cycleSpecification(), answer)

        assertCycleScore(result, 35)
        assertEquals(1, result.closing("bank").balance.earnedPoints)
        assertEquals(1, result.final("bank").earnedPoints)
        assertUnaided(result.closing("bank").balance)
        assertUnaided(result.final("bank"))
    }

    private fun assertUnavailable(score: FullCycleComponentResult) {
        assertEquals(0, score.earnedPoints)
        assertTrue("dependency_unavailable" in score.feedbackCodes)
        assertUnaided(score)
    }
}
