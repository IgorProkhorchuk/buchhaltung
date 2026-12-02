package org.ichderbuchhalter.core.posting

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PostingAlternativesTest {
    @Test
    fun aCorrectAlternativeCanEarnAllPointsWithoutMatchingTheFirstReference() {
        val specification = postingSpecification(
            listOf(debit("cash", "100.00"), credit("bank", "100.00")),
            listOf(debit("expense", "200.00"), credit("payable", "200.00")),
        )

        val result = PostingChecker.check(specification, listOf(
            debit("expense", "200.00"), credit("payable", "200.00"),
        ))

        assertScore(result, earned = 4, maximum = 4, correct = true)
        assertEquals(1, result.selectedReferenceIndex)
        assertTrue(result.feedbackCodes.isEmpty())
    }

    @Test
    fun componentsFromDifferentAlternativesCannotBeCombinedIntoAFullScore() {
        val specification = postingSpecification(
            listOf(debit("cash", "100.00"), credit("bank", "100.00")),
            listOf(debit("expense", "200.00"), credit("payable", "200.00")),
        )

        val result = PostingChecker.check(specification, listOf(
            debit("cash", "100.00"), credit("payable", "200.00"),
        ))

        assertScore(result, earned = 2, maximum = 4, correct = false)
        assertEquals(0, result.selectedReferenceIndex)
    }

    @Test
    fun equalScoresUseTheFirstReferenceForFeedbackWithoutMixingDiagnostics() {
        val specification = postingSpecification(
            listOf(debit("cash", "100.00"), credit("bank", "100.00")),
            listOf(debit("expense", "200.00"), credit("payable", "200.00")),
        )

        val result = PostingChecker.check(specification, listOf(
            debit("cash", "200.00"), credit("bank", "200.00"),
        ))

        assertScore(result, earned = 2, maximum = 4, correct = false)
        assertEquals(0, result.selectedReferenceIndex)
        assertTrue("wrong_amount" in result.feedbackCodes)
        assertTrue("wrong_account" !in result.feedbackCodes)
    }
}
