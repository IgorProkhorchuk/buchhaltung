package org.ichderbuchhalter.core.choice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ChoiceCheckerTest {
    @Test
    fun completeSelectionEarnsOnePointRegardlessOfOrder() {
        val result = ChoiceChecker(setOf("a", "c")).check(linkedSetOf("c", "a"))
        assertTrue(result.isCorrect)
        assertEquals(1, result.earnedPoints)
        assertEquals(1, result.maxPoints)
    }

    @Test
    fun emptyPartialAndExtraSelectionsEarnNoPoints() {
        val checker = ChoiceChecker(setOf("a", "c"))
        listOf(emptySet(), setOf("a"), setOf("a", "b", "c"), setOf("b")).forEach { selected ->
            val result = checker.check(selected)
            assertFalse(result.isCorrect)
            assertEquals(0, result.earnedPoints)
            assertEquals(1, result.maxPoints)
        }
    }

    @Test
    fun singleSelectionRequiresTheReferencedOption() {
        val checker = ChoiceChecker(setOf("a"))
        assertTrue(checker.check(setOf("a")).isCorrect)
        assertFalse(checker.check(setOf("b")).isCorrect)
        assertFalse(checker.check(setOf("a", "b")).isCorrect)
    }
}
