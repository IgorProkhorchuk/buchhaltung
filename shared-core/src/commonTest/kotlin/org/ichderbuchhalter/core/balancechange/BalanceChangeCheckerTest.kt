package org.ichderbuchhalter.core.balancechange

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Proposed API: canonical nullable delta, with a null reference delta meaning type-only scoring. */
class BalanceChangeCheckerTest {
    @Test
    fun eachOfTheFourChangeTypesCanEarnFullPointsWithItsReferencedDelta() {
        listOf("asset_exchange" to "0.00", "liability_exchange" to "0.00",
            "increase_both" to "1200.00", "decrease_both" to "-700.00").forEach { (type, delta) ->
            val result = BalanceChangeChecker(type, delta).check(type, delta)

            assertEquals(2, result.earnedPoints, type)
            assertEquals(2, result.maxPoints, type)
            assertTrue(result.isCorrect, type)
            assertEquals(emptySet<String>(), result.feedbackCodes, type)
        }
    }

    @Test
    fun correctTypeWithWrongSignedDeltaEarnsOnePointAndExplainsOnlyTheDelta() {
        val result = BalanceChangeChecker("decrease_both", "-700.00").check("decrease_both", "700.00")

        assertEquals(1, result.earnedPoints)
        assertEquals(2, result.maxPoints)
        assertFalse(result.isCorrect)
        assertEquals(setOf("wrong_delta"), result.feedbackCodes)
    }

    @Test
    fun wrongTypeWithCorrectDeltaPreservesTheDeltaPoint() {
        val result = BalanceChangeChecker("decrease_both", "-700.00").check("asset_exchange", "-700.00")

        assertEquals(1, result.earnedPoints)
        assertEquals(2, result.maxPoints)
        assertFalse(result.isCorrect)
        assertEquals(setOf("wrong_change_type"), result.feedbackCodes)
    }

    @Test
    fun wrongTypeAndDeltaEarnZeroPointsWithBothErrorCodes() {
        val result = BalanceChangeChecker("decrease_both", "-700.00").check("asset_exchange", "0.00")

        assertEquals(0, result.earnedPoints)
        assertEquals(2, result.maxPoints)
        assertFalse(result.isCorrect)
        assertEquals(setOf("wrong_change_type", "wrong_delta"), result.feedbackCodes)
    }

    @Test
    fun missingTypePreservesTheCorrectDeltaPointAndReportsIncompleteInput() {
        val result = BalanceChangeChecker("decrease_both", "-700.00").check(null, "-700.00")

        assertEquals(1, result.earnedPoints)
        assertEquals(2, result.maxPoints)
        assertFalse(result.isCorrect)
        assertEquals(setOf("incomplete"), result.feedbackCodes)
    }

    @Test
    fun missingDeltaPreservesTheCorrectTypePointWithoutTreatingTheMissingValueAsZero() {
        val result = BalanceChangeChecker("asset_exchange", "0.00").check("asset_exchange", null)

        assertEquals(1, result.earnedPoints)
        assertEquals(2, result.maxPoints)
        assertFalse(result.isCorrect)
        assertEquals(setOf("incomplete"), result.feedbackCodes)
    }

    @Test
    fun emptyAnswerEarnsZeroPointsAndKeepsTheTwoPointMaximum() {
        val result = BalanceChangeChecker("asset_exchange", "0.00").check(null, null)

        assertEquals(0, result.earnedPoints)
        assertEquals(2, result.maxPoints)
        assertFalse(result.isCorrect)
        assertEquals(setOf("incomplete"), result.feedbackCodes)
    }

    @Test
    fun typeOnlyExerciseHasOnePointAndDoesNotAssessASubmittedDelta() {
        val checker = BalanceChangeChecker("decrease_both", null)
        listOf(null, "0.00", "-700.00").forEach { delta ->
            val result = checker.check("decrease_both", delta)
            assertEquals(1, result.earnedPoints)
            assertEquals(1, result.maxPoints)
            assertTrue(result.isCorrect)
            assertEquals(emptySet<String>(), result.feedbackCodes)
        }
        val wrong = checker.check("asset_exchange", null)
        assertEquals(0, wrong.earnedPoints)
        assertEquals(1, wrong.maxPoints)
        assertFalse(wrong.isCorrect)
        assertEquals(setOf("wrong_change_type"), wrong.feedbackCodes)
        val missing = checker.check(null, null)
        assertEquals(0, missing.earnedPoints)
        assertEquals(1, missing.maxPoints)
        assertFalse(missing.isCorrect)
        assertEquals(setOf("incomplete"), missing.feedbackCodes)
    }

    @Test
    fun unknownTypeCannotEarnTheTypePointButDoesNotCancelTheCorrectDelta() {
        val result = BalanceChangeChecker("decrease_both", "-700.00").check("unknown", "-700.00")

        assertEquals(1, result.earnedPoints)
        assertEquals(2, result.maxPoints)
        assertFalse(result.isCorrect)
        assertEquals(setOf("wrong_change_type"), result.feedbackCodes)
    }

    @Test
    fun oneCentDifferenceBeyondDoublePrecisionDoesNotEarnTheDeltaPoint() {
        val checker = BalanceChangeChecker("increase_both", "9007199254740993.01")
        val exact = checker.check("increase_both", "9007199254740993.01")
        assertEquals(2, exact.earnedPoints)
        assertTrue(exact.isCorrect)

        val different = checker.check("increase_both", "9007199254740993.02")
        assertEquals(1, different.earnedPoints)
        assertEquals(2, different.maxPoints)
        assertFalse(different.isCorrect)
        assertEquals(setOf("wrong_delta"), different.feedbackCodes)
    }

    @Test
    fun checkingACorrectedAnswerReplacesThePreviousScoreAndDiagnostics() {
        val checker = BalanceChangeChecker("decrease_both", "-700.00")
        val first = checker.check("asset_exchange", "0.00")
        val corrected = checker.check("decrease_both", "-700.00")

        assertEquals(0, first.earnedPoints)
        assertEquals(setOf("wrong_change_type", "wrong_delta"), first.feedbackCodes)
        assertEquals(2, corrected.earnedPoints)
        assertEquals(2, corrected.maxPoints)
        assertTrue(corrected.isCorrect)
        assertEquals(emptySet<String>(), corrected.feedbackCodes)
    }
}
