package org.ichderbuchhalter.core.fullcycle

import org.ichderbuchhalter.core.posting.credit
import org.ichderbuchhalter.core.posting.debit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FullCycleScoringTest {
    @Test
    fun aCanonicalCycleEarnsThirtySixPointsWithNoPropagationWarnings() {
        val result = FullCycleChecker.check(cycleSpecification(), cycleAnswer())

        assertCycleScore(result, 36, correct = true)
        assertTrue(result.feedbackCodes.isEmpty())
        assertEquals(listOf(4, 4, 4, 4), result.operationResults.map { it.posting.earnedPoints })
        result.openingResults.forEach { assertUnaided(it.score) }
        result.balanceResults.forEach { assertUnaided(it.score) }
        result.closingResults.forEach {
            assertUnaided(it.debitTurnover)
            assertUnaided(it.creditTurnover)
            assertUnaided(it.balance)
        }
    }

    @Test
    fun anOpeningBalanceNeedsBothTheCorrectSideAndAmountForItsSinglePoint() {
        val answer = cycleAnswer().withOpening(credit("bank", "1000.00"))
            .withOpening(debit("cash", "99.00"))
        val result = FullCycleChecker.check(cycleSpecification(), answer)

        assertCycleScore(result, 34)
        assertEquals(0, result.opening("bank").earnedPoints)
        assertEquals(0, result.opening("cash").earnedPoints)
        assertEquals(1, result.opening("payable").earnedPoints)
        assertEquals(1, result.opening("equity").earnedPoints)
    }

    @Test
    fun includingTheOpeningAmountInTurnoverLosesOnlyThatTurnoverPoint() {
        val answer = cycleAnswer().withClosing(cycleClosing("bank", "1050.00", "300.00", debit("bank", "750.00")))
        val result = FullCycleChecker.check(cycleSpecification(), answer)

        assertCycleScore(result, 35)
        assertEquals(0, result.closing("bank").debitTurnover.earnedPoints)
        assertEquals(1, result.closing("bank").creditTurnover.earnedPoints)
        assertEquals(1, result.closing("bank").balance.earnedPoints)
    }

    @Test
    fun aWrongClosingSideLosesOnePointEvenWhenTheAbsoluteAmountMatches() {
        val answer = cycleAnswer().withClosing(cycleClosing("bank", "50.00", "300.00", credit("bank", "750.00")))
        val result = FullCycleChecker.check(cycleSpecification(), answer)

        assertCycleScore(result, 35)
        assertEquals(0, result.closing("bank").balance.earnedPoints)
        assertEquals(1, result.final("bank").earnedPoints)
        assertUnaided(result.final("bank"))
    }

    @Test
    fun aWrongFinalBalanceLosesOnlyItsOwnPointWithoutChangingEarlierScores() {
        val result = FullCycleChecker.check(cycleSpecification(), cycleAnswer().withBalance(debit("bank", "740.00")))

        assertCycleScore(result, 35)
        assertEquals(0, result.final("bank").earnedPoints)
        assertEquals(1, result.closing("bank").balance.earnedPoints)
        assertTrue(result.operationResults.all { it.posting.isCorrect })
    }

    @Test
    fun accountRowsAndOperationBlocksAreBoundByIdentityRatherThanAnswerOrder() {
        val base = cycleAnswer()
        val answer = base.copy(opening = base.opening.reversed(), closing = base.closing.reversed(),
            balance = base.balance.reversed(), operations = base.operations.reversed().map { it.copy(rows = it.rows.reversed()) })
        val result = FullCycleChecker.check(cycleSpecification(), answer)

        assertCycleScore(result, 36, correct = true)
        assertEquals(listOf("withdraw", "pay-bank", "deposit", "pay-cash"), result.operationResults.map { it.id })
        assertEquals(listOf("bank", "cash", "payable", "equity"), result.closingResults.map { it.accountId })
    }

    @Test
    fun repeatedChecksDoNotMutateTheAnswerOrRetainThePreviousLearnersPropagation() {
        val specification = cycleSpecification()
        val answer = cycleAnswer()
        val snapshot = answer.copy(opening = answer.opening.toList(), operations = answer.operations.map { it.copy(rows = it.rows.toList()) },
            closing = answer.closing.toList(), balance = answer.balance.toList())
        val first = FullCycleChecker.check(specification, answer)
        FullCycleChecker.check(specification, wrongWithdrawalWithConsistentContinuation())
        val repeated = FullCycleChecker.check(specification, answer)

        assertEquals(snapshot, answer)
        assertEquals(first, repeated)
        assertCycleScore(repeated, 36, correct = true)
    }
}
