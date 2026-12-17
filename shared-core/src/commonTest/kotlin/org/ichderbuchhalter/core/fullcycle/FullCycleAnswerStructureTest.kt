package org.ichderbuchhalter.core.fullcycle

import org.ichderbuchhalter.core.posting.credit
import org.ichderbuchhalter.core.posting.debit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FullCycleAnswerStructureTest {
    @Test
    fun duplicateOpeningRowsAreNotAggregatedOrUsedToChooseTheBetterAnswer() {
        val base = cycleAnswer()
        val answer = base.copy(opening = listOf(debit("bank", "900.00")) + base.opening)
        val result = FullCycleChecker.check(cycleSpecification(), answer)

        assertCycleScore(result, 35)
        assertEquals(0, result.opening("bank").earnedPoints)
        assertTrue("duplicate_opening" in result.feedbackCodes)
    }

    @Test
    fun extraOpeningRowsCannotIncreaseTheReferenceMaximumOrEarnAdditionalPoints() {
        val base = cycleAnswer()
        val result = FullCycleChecker.check(cycleSpecification(), base.copy(opening = base.opening + debit("transit", "1.00")))

        assertCycleScore(result, 36)
        assertTrue("extra_opening" in result.feedbackCodes)
    }

    @Test
    fun duplicateOperationsKeepTheFirstAnswerAndNeverBecomeASecondScoringOpportunity() {
        val firstWrong = cycleAnswer().withOperation("withdraw", debit("cash", "190.00"), credit("bank", "190.00"))
        val answer = firstWrong.copy(operations = firstWrong.operations + cycleAnswer().operations[0])
        val result = FullCycleChecker.check(cycleSpecification(), answer)

        assertCycleScore(result, 34)
        assertEquals(2, result.operation("withdraw").earnedPoints)
        assertTrue("duplicate_operation" in result.feedbackCodes)
    }

    @Test
    fun anUnknownOperationNeitherEarnsPointsNorChangesTheExpectedOperationBindings() {
        val base = cycleAnswer()
        val extra = FullCycleOperationAnswer("unknown-document", listOf(debit("cash", "999.00"), credit("bank", "999.00")))
        val result = FullCycleChecker.check(cycleSpecification(), base.copy(operations = base.operations + extra))

        assertCycleScore(result, 36)
        assertTrue("extra_operation" in result.feedbackCodes)
        assertEquals(4, result.operationResults.size)
        assertUnaided(result.closing("bank").balance)
    }

    @Test
    fun duplicateClosingRowsCannotReplaceAnEarlierWrongComponentWithACorrectOne() {
        val base = cycleAnswer()
        val wrongBank = cycleClosing("bank", "50.00", "299.00", debit("bank", "750.00"))
        val result = FullCycleChecker.check(cycleSpecification(), base.copy(closing = listOf(wrongBank) + base.closing))

        assertCycleScore(result, 35)
        assertEquals(0, result.closing("bank").creditTurnover.earnedPoints)
        assertTrue("duplicate_closing" in result.feedbackCodes)
    }

    @Test
    fun extraClosingRowsCannotMakeAnOtherwiseCompleteAnswerFullyCorrect() {
        val base = cycleAnswer()
        val extra = cycleClosing("transit", "0.00", "0.00", credit("transit", "0.00"))
        val result = FullCycleChecker.check(cycleSpecification(), base.copy(closing = base.closing + extra))

        assertCycleScore(result, 36)
        assertTrue("extra_closing" in result.feedbackCodes)
    }

    @Test
    fun duplicateFinalBalanceRowsKeepTheFirstAnswerInsteadOfInflatingItsPoints() {
        val base = cycleAnswer()
        val result = FullCycleChecker.check(cycleSpecification(), base.copy(balance = listOf(debit("bank", "700.00")) + base.balance))

        assertCycleScore(result, 35)
        assertEquals(0, result.final("bank").earnedPoints)
        assertTrue("duplicate_balance" in result.feedbackCodes)
    }

    @Test
    fun extraFinalBalanceRowsPreventFullCorrectnessEvenWhenAllRequiredRowsEarnPoints() {
        val base = cycleAnswer()
        val result = FullCycleChecker.check(cycleSpecification(), base.copy(balance = base.balance + credit("transit", "1.00")))

        assertCycleScore(result, 36)
        assertTrue("extra_balance" in result.feedbackCodes)
    }

    @Test
    fun missingClosingRowsEarnNoClosingPointsWhileCanonicalFinalValuesRemainCreditable() {
        val base = cycleAnswer()
        val result = FullCycleChecker.check(cycleSpecification(), base.copy(closing = base.closing.filterNot { it.accountId == "bank" }))

        assertCycleScore(result, 33)
        assertEquals(0, result.closing("bank").debitTurnover.earnedPoints)
        assertEquals(0, result.closing("bank").creditTurnover.earnedPoints)
        assertEquals(0, result.closing("bank").balance.earnedPoints)
        assertEquals(1, result.final("bank").earnedPoints)
        assertTrue("missing_closing" in result.feedbackCodes)
    }

    @Test
    fun missingFinalBalanceRowsCannotBeFilledWithReferenceValuesAutomatically() {
        val base = cycleAnswer()
        val result = FullCycleChecker.check(cycleSpecification(), base.copy(balance = base.balance.filterNot { it.accountId == "bank" }))

        assertCycleScore(result, 35)
        assertEquals(0, result.final("bank").earnedPoints)
        assertTrue("missing_balance" in result.feedbackCodes)
    }
}
