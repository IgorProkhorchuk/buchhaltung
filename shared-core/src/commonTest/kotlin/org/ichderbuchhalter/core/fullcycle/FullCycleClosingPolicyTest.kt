package org.ichderbuchhalter.core.fullcycle

import org.ichderbuchhalter.core.posting.credit
import org.ichderbuchhalter.core.posting.debit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FullCycleClosingPolicyTest {
    @Test
    fun aClosedTransitAccountUsesTheExplicitCatalogueSideForItsZeroBalance() {
        val specification = transitCycle()
        val result = FullCycleChecker.check(specification, cycleAnswer(specification))

        assertCycleScore(result, 28, 28, true)
        assertEquals(1, result.closing("transit").balance.earnedPoints)
        assertEquals(1, result.final("transit").earnedPoints)
        assertTrue(result.feedbackCodes.isEmpty())
    }

    @Test
    fun zeroAmountsOnTheWrongNormalSideDoNotEarnBalancePoints() {
        val specification = transitCycle()
        val answer = cycleAnswer(specification)
            .withClosing(cycleClosing("transit", "200.00", "200.00", debit("transit", "0.00")))
            .withBalance(debit("transit", "0.00"))
        val result = FullCycleChecker.check(specification, answer)

        assertCycleScore(result, 26, 28)
        assertEquals(0, result.closing("transit").balance.earnedPoints)
        assertEquals(0, result.final("transit").earnedPoints, "Copying an invalid zero side must not bypass normal_side")
    }

    @Test
    fun arithmeticFollowThroughDoesNotSilenceTheRequirementToCloseATemporaryAccount() {
        val specification = transitCycle()
        val answer = cycleAnswer(specification)
            .withOperation("out", debit("transit", "150.00"), credit("bank", "150.00"))
            .withClosing(cycleClosing("bank", "0.00", "150.00", debit("bank", "850.00")))
            .withClosing(cycleClosing("transit", "150.00", "200.00", credit("transit", "50.00")))
            .withBalance(debit("bank", "850.00")).withBalance(credit("transit", "50.00"))
        val result = FullCycleChecker.check(specification, answer)

        assertCycleScore(result, 26, 28)
        assertTransferred(result.closing("transit").balance, FullCycleSource(FullCycleStage.OPERATION, "out"))
        assertTrue("account_not_closed" in result.closing("transit").balance.feedbackCodes)
        assertTrue("account_not_closed" in result.feedbackCodes)
    }

    @Test
    fun anAssetWithNegativeNetBalanceUsesAPositiveAmountOnTheCreditSide() {
        val specification = cycleSpecification().copy(
            opening = listOf(debit("bank", "100.00"), debit("cash", "0.00"), credit("equity", "100.00")),
            operations = listOf(cycleOperation("withdraw", debit("cash", "200.00"), credit("bank", "200.00"))),
            closingReference = listOf(
                cycleClosing("bank", "0.00", "200.00", credit("bank", "100.00")),
                cycleClosing("cash", "200.00", "0.00", debit("cash", "200.00")),
                cycleClosing("equity", "0.00", "0.00", credit("equity", "100.00")),
            ),
            balanceReference = listOf(credit("bank", "100.00"), debit("cash", "200.00"), credit("equity", "100.00")),
        )
        val result = FullCycleChecker.check(specification, cycleAnswer(specification))

        assertCycleScore(result, 19, 19, true)
        assertEquals(1, result.closing("bank").balance.earnedPoints)
        assertTrue("unbalanced_balance" !in result.feedbackCodes)
    }

    @Test
    fun aConsistentFinalTransferDoesNotEraseAnUnbalancedOpeningStage() {
        val answer = cycleAnswer().withOpening(debit("bank", "900.00"))
            .withClosing(cycleClosing("bank", "50.00", "300.00", debit("bank", "650.00")))
            .withBalance(debit("bank", "650.00"))
        val result = FullCycleChecker.check(cycleSpecification(), answer)

        assertCycleScore(result, 35)
        assertTrue("unbalanced_opening" in result.feedbackCodes)
        assertTrue("unbalanced_balance" in result.feedbackCodes)
        assertTransferred(result.closing("bank").balance, FullCycleSource(FullCycleStage.OPENING, "bank"))
    }

    @Test
    fun writingTheCanonicalZeroDoesNotSilenceAnUnclosedSubmittedTransitLedger() {
        val specification = transitCycle()
        val answer = cycleAnswer(specification)
            .withOperation("out", debit("transit", "150.00"), credit("bank", "150.00"))
        val result = FullCycleChecker.check(specification, answer)

        assertCycleScore(result, 26, 28)
        assertEquals(1, result.closing("transit").balance.earnedPoints, "Canonical closure is still a valid scoring alternative")
        assertUnaided(result.closing("transit").balance)
        assertTrue("account_not_closed" in result.closing("transit").balance.feedbackCodes)
        assertTrue("account_not_closed" in result.feedbackCodes)
    }
}
