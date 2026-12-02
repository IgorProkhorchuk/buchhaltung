package org.ichderbuchhalter.core.posting

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PostingScoringTest {
    @Test
    fun correctSimplePostingEarnsFourComponentPointsWithoutABalanceBonus() {
        val result = PostingChecker.check(simpleSpecification(), listOf(
            debit("cash", "600.00"), credit("bank", "600.00"),
        ))

        assertScore(result, earned = 4, maximum = 4, correct = true)
        assertTrue(result.feedbackCodes.isEmpty())
        assertEquals(listOf(1, 1), result.rowScores.map { it.accountPoints })
        assertEquals(listOf(1, 1), result.rowScores.map { it.amountPoints })
    }

    @Test
    fun correctAccountsEarnPointsEvenWhenBothAmountsAreWrong() {
        val result = PostingChecker.check(simpleSpecification(), listOf(
            debit("cash", "500.00"), credit("bank", "500.00"),
        ))

        assertScore(result, earned = 2, maximum = 4, correct = false)
        assertEquals(listOf(1, 1), result.rowScores.map { it.accountPoints })
        assertEquals(listOf(0, 0), result.rowScores.map { it.amountPoints })
    }

    @Test
    fun correctAmountsEarnPointsEvenWhenBothAccountsAreWrong() {
        val result = PostingChecker.check(simpleSpecification(), listOf(
            debit("goods", "600.00"), credit("payable", "600.00"),
        ))

        assertScore(result, earned = 2, maximum = 4, correct = false)
        assertEquals(listOf(0, 0), result.rowScores.map { it.accountPoints })
        assertEquals(listOf(1, 1), result.rowScores.map { it.amountPoints })
    }

    @Test
    fun balancedButUnrelatedPostingEarnsNoPoints() {
        val result = PostingChecker.check(simpleSpecification(), listOf(
            debit("goods", "700.00"), credit("payable", "700.00"),
        ))

        assertScore(result, earned = 0, maximum = 4, correct = false)
        assertTrue("unbalanced" !in result.feedbackCodes)
    }

    @Test
    fun correctCompoundPostingHasTwoPointsPerReferenceRow() {
        val reference = listOf(debit("goods", "1000.00"), debit("vat", "190.00"), credit("payable", "1190.00"))

        val result = PostingChecker.check(postingSpecification(reference), reference)

        assertScore(result, earned = 6, maximum = 6, correct = true)
    }

    @Test
    fun centDifferencesAreRejectedByDefaultEvenWhenThePostingBalances() {
        val result = PostingChecker.check(simpleSpecification(), listOf(
            debit("cash", "599.99"), credit("bank", "599.99"),
        ))

        assertScore(result, earned = 2, maximum = 4, correct = false)
    }

    @Test
    fun explicitOneCentToleranceIncludesItsBoundary() {
        val result = PostingChecker.check(simpleSpecification(tolerance = "0.01"), listOf(
            debit("cash", "599.99"), credit("bank", "600.01"),
        ))

        // Both components are within tolerance, but tolerance must not conceal an imbalance.
        assertScore(result, earned = 4, maximum = 4, correct = false)
        assertTrue("unbalanced" in result.feedbackCodes)
    }

    @Test
    fun balancedPostingWithinExplicitToleranceCanBeFullyCorrect() {
        val result = PostingChecker.check(simpleSpecification(tolerance = "0.01"), listOf(
            debit("cash", "599.99"), credit("bank", "599.99"),
        ))

        assertScore(result, earned = 4, maximum = 4, correct = true)
    }

    @Test
    fun amountsOutsideExplicitToleranceDoNotEarnAmountPoints() {
        val result = PostingChecker.check(simpleSpecification(tolerance = "0.01"), listOf(
            debit("cash", "599.98"), credit("bank", "599.98"),
        ))

        assertScore(result, earned = 2, maximum = 4, correct = false)
    }

    @Test
    fun aCentBeyondDoublePrecisionStillChangesTheScore() {
        val specification = postingSpecification(listOf(
            debit("cash", "9007199254740993.01"), credit("bank", "9007199254740993.01"),
        ))

        val correct = PostingChecker.check(specification, specification.references.single())
        val wrong = PostingChecker.check(specification, listOf(
            debit("cash", "9007199254740993.02"), credit("bank", "9007199254740993.02"),
        ))

        assertScore(correct, earned = 4, maximum = 4, correct = true)
        assertScore(wrong, earned = 2, maximum = 4, correct = false)
    }
}
