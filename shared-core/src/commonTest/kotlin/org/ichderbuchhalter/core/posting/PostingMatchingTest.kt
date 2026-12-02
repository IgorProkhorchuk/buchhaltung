package org.ichderbuchhalter.core.posting

import kotlin.test.Test
import kotlin.test.assertEquals

class PostingMatchingTest {
    @Test
    fun reorderingRowsOnBothSidesPreservesAFullScore() {
        val specification = postingSpecification(listOf(
            debit("goods", "100.00"), debit("vat", "200.00"),
            credit("bank", "250.00"), credit("payable", "50.00"),
        ))

        val result = PostingChecker.check(specification, listOf(
            credit("payable", "50.00"), debit("vat", "200.00"),
            credit("bank", "250.00"), debit("goods", "100.00"),
        ))

        assertScore(result, earned = 8, maximum = 8, correct = true)
    }

    @Test
    fun permutationsOfAnswerRowsPreserveScoresAndFeedback() {
        val specification = postingSpecification(listOf(
            debit("goods", "1000.00"), debit("vat", "190.00"), credit("payable", "1190.00"),
        ))
        val rows = listOf(debit("goods", "900.00"), debit("vat", "190.00"), credit("payable", "1190.00"))
        val permutations = listOf(rows, rows.reversed(), listOf(rows[1], rows[2], rows[0]))
        val results = permutations.map { PostingChecker.check(specification, it) }

        results.forEach {
            assertScore(it, earned = 5, maximum = 6, correct = false)
            assertEquals(results.first().feedbackCodes, it.feedbackCodes)
        }
    }

    @Test
    fun globalMatchingCanPreferTwoAmountMatchesOverOneAccountMatch() {
        val specification = postingSpecification(listOf(
            debit("goods", "100.00"), debit("vat", "200.00"), credit("payable", "300.00"),
        ))
        val answer = listOf(debit("goods", "200.00"), debit("expense", "100.00"), credit("payable", "300.00"))

        listOf(answer, answer.reversed()).forEach {
            val result = PostingChecker.check(specification, it)

            assertScore(result, earned = 4, maximum = 6, correct = false)
            assertEquals(listOf(0, 0, 1), result.rowScores.map { score -> score.accountPoints })
            assertEquals(listOf(1, 1, 1), result.rowScores.map { score -> score.amountPoints })
        }
    }

    @Test
    fun oneAnswerRowCannotSupplyAnAmountPointToTwoReferenceRows() {
        val specification = postingSpecification(listOf(
            debit("goods", "100.00"), debit("vat", "100.00"), credit("payable", "200.00"),
        ))

        val result = PostingChecker.check(specification, listOf(
            debit("expense", "100.00"), credit("payable", "200.00"),
        ))

        assertScore(result, earned = 3, maximum = 6, correct = false)
    }

    @Test
    fun swappingAmountsDoesNotScoreAccountAndAmountFromDifferentAnswerRowsTwice() {
        val specification = postingSpecification(listOf(
            debit("goods", "100.00"), debit("vat", "200.00"), credit("payable", "300.00"),
        ))

        val result = PostingChecker.check(specification, listOf(
            debit("goods", "200.00"), debit("vat", "100.00"), credit("payable", "300.00"),
        ))

        assertScore(result, earned = 4, maximum = 6, correct = false)
    }

    @Test
    fun aCorrectAmountOnTheOppositeSideDoesNotEarnAnAmountPoint() {
        val specification = postingSpecification(listOf(
            debit("goods", "100.00"), debit("vat", "200.00"), credit("payable", "300.00"),
        ))

        val result = PostingChecker.check(specification, listOf(
            debit("goods", "300.00"), debit("vat", "200.00"), credit("payable", "100.00"),
        ))

        assertScore(result, earned = 4, maximum = 6, correct = false)
    }
}
