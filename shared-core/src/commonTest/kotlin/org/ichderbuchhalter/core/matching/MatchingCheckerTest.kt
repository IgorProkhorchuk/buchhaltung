package org.ichderbuchhalter.core.matching

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Matching per-item guarantees and the explicit right-reuse policy are shared by JVM and JS. */
class MatchingCheckerTest {
    private val reference = linkedMapOf("a" to "x", "b" to "y", "c" to "z")

    @Test
    fun allCorrectPairsEarnOnePointPerLeftItemRegardlessOfOrder() {
        val result = MatchingChecker(reference, reuseRight = false)
            .check(linkedMapOf("c" to "z", "a" to "x", "b" to "y"))

        assertEquals(3, result.earnedPoints)
        assertEquals(3, result.maxPoints)
        assertTrue(result.isCorrect)
        assertEquals(emptySet<String>(), result.incorrectItemIds)
        assertEquals(emptySet<String>(), result.missingItemIds)
        assertEquals(emptySet<String>(), result.extraItemIds)
        assertEquals(emptySet<String>(), result.reusedRightIds)
    }

    @Test
    fun swappingTwoPairsPreservesTheOtherPointAndIdentifiesBothWrongLeftItems() {
        val result = MatchingChecker(reference, reuseRight = false)
            .check(mapOf("a" to "y", "b" to "x", "c" to "z"))

        assertEquals(1, result.earnedPoints)
        assertEquals(3, result.maxPoints)
        assertFalse(result.isCorrect)
        assertEquals(setOf("a", "b"), result.incorrectItemIds)
        assertEquals(emptySet<String>(), result.reusedRightIds)
    }

    @Test
    fun allWrongPairsEarnZeroAndIdentifyEveryLeftItem() {
        val result = MatchingChecker(reference, reuseRight = false)
            .check(mapOf("a" to "y", "b" to "z", "c" to "x"))

        assertEquals(0, result.earnedPoints)
        assertEquals(3, result.maxPoints)
        assertFalse(result.isCorrect)
        assertEquals(reference.keys, result.incorrectItemIds)
    }

    @Test
    fun missingPairsAndAnEmptyAnswerKeepTheReferenceMaximum() {
        val checker = MatchingChecker(reference, reuseRight = false)
        val partial = checker.check(reference - "b")
        assertEquals(2, partial.earnedPoints)
        assertEquals(3, partial.maxPoints)
        assertFalse(partial.isCorrect)
        assertEquals(setOf("b"), partial.missingItemIds)
        assertEquals(emptySet<String>(), partial.incorrectItemIds)

        val empty = checker.check(emptyMap())
        assertEquals(0, empty.earnedPoints)
        assertEquals(3, empty.maxPoints)
        assertFalse(empty.isCorrect)
        assertEquals(reference.keys, empty.missingItemIds)
    }

    @Test
    fun extraLeftItemCannotIncreaseTheScoreAndPreventsFullCorrectness() {
        val result = MatchingChecker(reference, reuseRight = false).check(reference + ("extra" to "other"))

        assertEquals(3, result.earnedPoints)
        assertEquals(3, result.maxPoints)
        assertFalse(result.isCorrect)
        assertEquals(setOf("extra"), result.extraItemIds)
    }

    @Test
    fun unknownRightItemEarnsNoPointWithoutCancellingOtherPairs() {
        val result = MatchingChecker(reference, reuseRight = false).check(reference + ("b" to "unknown"))

        assertEquals(2, result.earnedPoints)
        assertEquals(3, result.maxPoints)
        assertFalse(result.isCorrect)
        assertEquals(setOf("b"), result.incorrectItemIds)
    }

    @Test
    fun forbiddenRightReuseIsReportedWithoutCancellingTheCorrectPair() {
        val result = MatchingChecker(reference, reuseRight = false).check(reference + ("b" to "x"))

        assertEquals(2, result.earnedPoints)
        assertEquals(3, result.maxPoints)
        assertFalse(result.isCorrect)
        assertEquals(setOf("b"), result.incorrectItemIds)
        assertEquals(setOf("x"), result.reusedRightIds)
    }

    @Test
    fun allowedRightReuseCanEarnFullPointsForSeveralLeftItems() {
        val repeatedReference = mapOf("a" to "x", "b" to "x", "c" to "z")
        val result = MatchingChecker(repeatedReference, reuseRight = true).check(repeatedReference)

        assertEquals(3, result.earnedPoints)
        assertEquals(3, result.maxPoints)
        assertTrue(result.isCorrect)
        assertEquals(emptySet<String>(), result.reusedRightIds)
        assertEquals(emptySet<String>(), result.incorrectItemIds)
    }

    @Test
    fun allowedRightReuseStillRequiresEachPairToMatchItsOwnReference() {
        val repeatedReference = mapOf("a" to "x", "b" to "x", "c" to "z")
        val result = MatchingChecker(repeatedReference, reuseRight = true)
            .check(mapOf("a" to "x", "b" to "x", "c" to "x"))

        assertEquals(2, result.earnedPoints)
        assertEquals(3, result.maxPoints)
        assertFalse(result.isCorrect)
        assertEquals(setOf("c"), result.incorrectItemIds)
        assertEquals(emptySet<String>(), result.reusedRightIds)
    }

    @Test
    fun referenceAndAnswerOrderDoNotChangeTheScoreOrReuseDiagnostics() {
        val answer = reference + ("b" to "x")
        val original = MatchingChecker(reference, reuseRight = false).check(answer)
        val reordered = MatchingChecker(reference.entries.reversed().associate { it.toPair() }, reuseRight = false)
            .check(answer.entries.reversed().associate { it.toPair() })

        assertEquals(original.earnedPoints, reordered.earnedPoints)
        assertEquals(original.maxPoints, reordered.maxPoints)
        assertEquals(original.isCorrect, reordered.isCorrect)
        assertEquals(original.incorrectItemIds, reordered.incorrectItemIds)
        assertEquals(original.reusedRightIds, reordered.reusedRightIds)
    }

    @Test
    fun correctingARepeatedRightItemClearsPreviousDiagnostics() {
        val checker = MatchingChecker(reference, reuseRight = false)
        val first = checker.check(reference + ("b" to "x"))
        val corrected = checker.check(reference)

        assertEquals(2, first.earnedPoints)
        assertEquals(setOf("x"), first.reusedRightIds)
        assertEquals(3, corrected.earnedPoints)
        assertTrue(corrected.isCorrect)
        assertEquals(emptySet<String>(), corrected.incorrectItemIds)
        assertEquals(emptySet<String>(), corrected.reusedRightIds)
    }
}
