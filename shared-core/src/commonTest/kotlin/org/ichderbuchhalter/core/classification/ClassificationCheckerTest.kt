package org.ichderbuchhalter.core.classification

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Type 1 classification scoring and diagnostics are shared by JVM and JS. */
class ClassificationCheckerTest {
    private val reference = linkedMapOf(
        "car" to "assets",
        "cash" to "assets",
        "bank-loan" to "liabilities-equity",
        "equity" to "liabilities-equity",
    )

    @Test
    fun allFourCorrectAssignmentsEarnFourPointsAndAreFullyCorrect() {
        val result = ClassificationChecker(reference).check(reference.toMap())

        assertEquals(4, result.earnedPoints)
        assertEquals(4, result.maxPoints)
        assertTrue(result.isCorrect)
        assertEquals(emptySet(), result.incorrectItemIds)
        assertEquals(emptySet(), result.missingItemIds)
        assertEquals(emptySet(), result.extraItemIds)
    }

    @Test
    fun oneMisclassifiedItemPreservesThreePointsAndIdentifiesThatItem() {
        val result = ClassificationChecker(reference).check(reference + ("cash" to "liabilities-equity"))

        assertEquals(3, result.earnedPoints)
        assertEquals(4, result.maxPoints)
        assertFalse(result.isCorrect)
        assertEquals(setOf("cash"), result.incorrectItemIds)
        assertEquals(emptySet(), result.missingItemIds)
        assertEquals(emptySet(), result.extraItemIds)
    }

    @Test
    fun allMisclassifiedItemsEarnZeroPointsAndIdentifyAllFourItems() {
        val answer = reference.mapValues { (_, category) ->
            if (category == "assets") "liabilities-equity" else "assets"
        }
        val result = ClassificationChecker(reference).check(answer)

        assertEquals(0, result.earnedPoints)
        assertEquals(4, result.maxPoints)
        assertFalse(result.isCorrect)
        assertEquals(reference.keys, result.incorrectItemIds)
    }

    @Test
    fun missingAssignmentPreservesOtherPointsAndIdentifiesTheUnansweredItem() {
        val result = ClassificationChecker(reference).check(reference - "cash")

        assertEquals(3, result.earnedPoints)
        assertEquals(4, result.maxPoints)
        assertFalse(result.isCorrect)
        assertEquals(setOf("cash"), result.missingItemIds)
        assertEquals(emptySet(), result.incorrectItemIds)
    }

    @Test
    fun emptyAnswerEarnsZeroPointsAndIdentifiesEveryItemAsUnanswered() {
        val result = ClassificationChecker(reference).check(emptyMap())

        assertEquals(0, result.earnedPoints)
        assertEquals(4, result.maxPoints)
        assertFalse(result.isCorrect)
        assertEquals(reference.keys, result.missingItemIds)
        assertEquals(emptySet(), result.incorrectItemIds)
        assertEquals(emptySet(), result.extraItemIds)
    }

    @Test
    fun extraAssignmentDoesNotIncreasePointsAndPreventsFullCorrectness() {
        val result = ClassificationChecker(reference).check(reference + ("inventory" to "assets"))

        assertEquals(4, result.earnedPoints)
        assertEquals(4, result.maxPoints)
        assertFalse(result.isCorrect)
        assertEquals(setOf("inventory"), result.extraItemIds)
        assertEquals(emptySet(), result.incorrectItemIds)
        assertEquals(emptySet(), result.missingItemIds)
    }

    @Test
    fun unknownCategoryEarnsNoPointForThatItemAndPreservesOtherPoints() {
        val result = ClassificationChecker(reference).check(reference + ("cash" to "unknown-category"))

        assertEquals(3, result.earnedPoints)
        assertEquals(4, result.maxPoints)
        assertFalse(result.isCorrect)
        assertEquals(setOf("cash"), result.incorrectItemIds)
    }

    @Test
    fun assignmentAndReferenceOrderDoNotChangeScoresOrItemDiagnostics() {
        val answer = reference + ("cash" to "liabilities-equity")
        val original = ClassificationChecker(reference).check(answer)
        val reordered = ClassificationChecker(reference.entries.reversed().associate { it.toPair() })
            .check(answer.entries.reversed().associate { it.toPair() })

        assertEquals(original.earnedPoints, reordered.earnedPoints)
        assertEquals(original.maxPoints, reordered.maxPoints)
        assertEquals(original.isCorrect, reordered.isCorrect)
        assertEquals(original.incorrectItemIds, reordered.incorrectItemIds)
        assertEquals(original.missingItemIds, reordered.missingItemIds)
        assertEquals(original.extraItemIds, reordered.extraItemIds)
    }

    @Test
    fun repeatedChecksReplacePreviousDiagnosticsWithoutChangingTheReference() {
        val checker = ClassificationChecker(reference)
        val incorrect = checker.check(reference + ("cash" to "liabilities-equity"))
        val corrected = checker.check(reference.toMap())

        assertEquals(3, incorrect.earnedPoints)
        assertEquals(setOf("cash"), incorrect.incorrectItemIds)
        assertEquals(4, corrected.earnedPoints)
        assertTrue(corrected.isCorrect)
        assertEquals(emptySet(), corrected.incorrectItemIds)
        assertEquals(emptySet(), corrected.missingItemIds)
        assertEquals(emptySet(), corrected.extraItemIds)
    }
}
