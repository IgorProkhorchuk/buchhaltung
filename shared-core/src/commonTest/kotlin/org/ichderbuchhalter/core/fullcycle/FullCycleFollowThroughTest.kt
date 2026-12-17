package org.ichderbuchhalter.core.fullcycle

import org.ichderbuchhalter.core.posting.credit
import org.ichderbuchhalter.core.posting.debit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FullCycleFollowThroughTest {
    private val withdrawal = FullCycleSource(FullCycleStage.OPERATION, "withdraw")

    @Test
    fun consistentClosureOfAWrongPostingEarnsPointsWhileThePostingKeepsItsError() {
        val result = FullCycleChecker.check(cycleSpecification(), wrongWithdrawalWithConsistentContinuation())

        assertCycleScore(result, 34)
        assertEquals(2, result.operation("withdraw").earnedPoints)
        assertTrue("wrong_amount" in result.operation("withdraw").feedbackCodes)
        assertFalse(result.operation("withdraw").isCorrect)
        assertTransferred(result.closing("bank").creditTurnover, withdrawal)
        assertTransferred(result.closing("bank").balance, withdrawal)
        assertTransferred(result.closing("cash").debitTurnover, withdrawal)
        assertTransferred(result.closing("cash").balance, withdrawal)
        assertTransferred(result.final("bank"), withdrawal)
        assertTransferred(result.final("cash"), withdrawal)
        assertUnaided(result.closing("bank").debitTurnover)
        assertUnaided(result.closing("cash").creditTurnover)
        assertUnaided(result.final("payable"))
    }

    @Test
    fun canonicalClosureRemainsCreditableAfterAnEarlierWrongPostingWithoutClaimingPropagation() {
        val answer = cycleAnswer().withOperation("withdraw", debit("cash", "190.00"), credit("bank", "190.00"))
        val result = FullCycleChecker.check(cycleSpecification(), answer)

        assertCycleScore(result, 34)
        assertEquals(2, result.operation("withdraw").earnedPoints)
        result.closingResults.forEach {
            assertUnaided(it.debitTurnover)
            assertUnaided(it.creditTurnover)
            assertUnaided(it.balance)
        }
        result.balanceResults.forEach { assertUnaided(it.score) }
    }

    @Test
    fun scalarClosingComponentsCanIndependentlyMatchCanonicalOrSubmittedValuesWithoutDoublePoints() {
        val answer = wrongWithdrawalWithConsistentContinuation()
            .withClosing(cycleClosing("bank", "50.00", "300.00", debit("bank", "760.00")))
        val result = FullCycleChecker.check(cycleSpecification(), answer)

        assertCycleScore(result, 34)
        assertEquals(1, result.closing("bank").creditTurnover.earnedPoints)
        assertUnaided(result.closing("bank").creditTurnover)
        assertTransferred(result.closing("bank").balance, withdrawal)
    }

    @Test
    fun wrongOpeningBalancesPropagateToClosureWithoutReducingCorrectPostingScores() {
        val answer = cycleAnswer().withOpening(debit("bank", "900.00"))
            .withOpening(credit("equity", "500.00"))
            .withClosing(cycleClosing("bank", "50.00", "300.00", debit("bank", "650.00")))
            .withClosing(cycleClosing("equity", "0.00", "0.00", credit("equity", "500.00")))
            .withBalance(debit("bank", "650.00")).withBalance(credit("equity", "500.00"))
        val result = FullCycleChecker.check(cycleSpecification(), answer)

        assertCycleScore(result, 34)
        assertTrue(result.operationResults.all { it.posting.isCorrect })
        assertTransferred(result.closing("bank").balance, FullCycleSource(FullCycleStage.OPENING, "bank"))
        assertTransferred(result.final("bank"), FullCycleSource(FullCycleStage.OPENING, "bank"))
        assertTransferred(result.final("equity"), FullCycleSource(FullCycleStage.OPENING, "equity"))
        assertUnaided(result.closing("bank").debitTurnover)
        assertUnaided(result.closing("bank").creditTurnover)
    }

    @Test
    fun anArbitraryWrongClosureDoesNotEarnPointsJustBecauseAnEarlierPostingWasWrong() {
        val answer = wrongWithdrawalWithConsistentContinuation()
            .withClosing(cycleClosing("bank", "50.00", "290.00", debit("bank", "770.00")))
            .withClosing(cycleClosing("cash", "190.00", "100.00", debit("cash", "180.00")))
            .withBalance(debit("bank", "770.00")).withBalance(debit("cash", "180.00"))
        val result = FullCycleChecker.check(cycleSpecification(), answer)

        assertCycleScore(result, 32)
        assertEquals(0, result.closing("bank").balance.earnedPoints)
        assertEquals(0, result.closing("cash").balance.earnedPoints)
        assertUnaided(result.closing("bank").balance)
        assertUnaided(result.closing("cash").balance)
    }

    @Test
    fun finalBalanceCanCarryTheLearnersWrongClosingBalancesWithTheirOwnSourceExplanations() {
        val answer = cycleAnswer()
            .withClosing(cycleClosing("bank", "50.00", "300.00", debit("bank", "740.00")))
            .withClosing(cycleClosing("cash", "200.00", "100.00", debit("cash", "210.00")))
            .withBalance(debit("bank", "740.00")).withBalance(debit("cash", "210.00"))
        val result = FullCycleChecker.check(cycleSpecification(), answer)

        assertCycleScore(result, 34)
        assertEquals(0, result.closing("bank").balance.earnedPoints)
        assertEquals(0, result.closing("cash").balance.earnedPoints)
        assertTransferred(result.final("bank"), FullCycleSource(FullCycleStage.CLOSING, "bank"))
        assertTransferred(result.final("cash"), FullCycleSource(FullCycleStage.CLOSING, "cash"))
        assertTrue("unbalanced_balance" !in result.feedbackCodes)
    }

    @Test
    fun correctTransfersToTheFinalBalanceDoNotHideAnUnbalancedResult() {
        val answer = cycleAnswer()
            .withClosing(cycleClosing("bank", "50.00", "300.00", debit("bank", "740.00")))
            .withBalance(debit("bank", "740.00"))
        val result = FullCycleChecker.check(cycleSpecification(), answer)

        assertCycleScore(result, 35)
        assertTransferred(result.final("bank"), FullCycleSource(FullCycleStage.CLOSING, "bank"))
        assertTrue("unbalanced_balance" in result.feedbackCodes)
    }

    @Test
    fun anUnbalancedPostingCanHaveConsistentArithmeticContinuationButNeverBecomeFullyCorrect() {
        val answer = cycleAnswer().withOperation("withdraw", debit("cash", "190.00"), credit("bank", "200.00"))
            .withClosing(cycleClosing("cash", "190.00", "100.00", debit("cash", "190.00")))
            .withBalance(debit("cash", "190.00"))
        val result = FullCycleChecker.check(cycleSpecification(), answer)

        assertCycleScore(result, 35)
        assertTrue("unbalanced" in result.operation("withdraw").feedbackCodes)
        assertTransferred(result.closing("cash").balance, withdrawal)
        assertTransferred(result.final("cash"), withdrawal)
        assertTrue("unbalanced_balance" in result.feedbackCodes)
    }

    @Test
    fun closureReportsBothOpeningAndPostingErrorsWhenBothAffectTheSameAccount() {
        val answer = wrongWithdrawalWithConsistentContinuation().withOpening(debit("bank", "900.00"))
            .withClosing(cycleClosing("bank", "50.00", "290.00", debit("bank", "660.00")))
            .withBalance(debit("bank", "660.00"))
        val result = FullCycleChecker.check(cycleSpecification(), answer)

        assertCycleScore(result, 33)
        val opening = FullCycleSource(FullCycleStage.OPENING, "bank")
        assertTransferred(result.closing("bank").balance, opening, withdrawal)
        assertTransferred(result.final("bank"), opening, withdrawal)
        assertTransferred(result.closing("bank").creditTurnover, withdrawal)
    }
}
