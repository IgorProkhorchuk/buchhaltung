package org.ichderbuchhalter.core.posting

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PostingDuplicatesTest {
    @Test
    fun rejectPolicyDoesNotTreatTheSameAccountOnOppositeSidesAsADuplicate() {
        val reference = listOf(debit("cash", "100.00"), debit("goods", "200.00"), credit("cash", "300.00"))

        val result = PostingChecker.check(postingSpecification(reference), reference)

        assertScore(result, earned = 6, maximum = 6, correct = true)
        assertTrue("duplicate_row" !in result.feedbackCodes)
    }

    @Test
    fun rejectedDuplicateRowsAreExplainedAndCannotIncreaseTheMaximum() {
        val result = PostingChecker.check(simpleSpecification(), listOf(
            debit("cash", "600.00"), debit("cash", "600.00"), credit("bank", "600.00"),
        ))

        assertEquals(4, result.maxPoints)
        assertTrue(result.earnedPoints <= result.maxPoints)
        assertEquals(2, result.rowScores.last().accountPoints + result.rowScores.last().amountPoints)
        assertFalse(result.isCorrect)
        assertTrue("duplicate_row" in result.feedbackCodes)
    }

    @Test
    fun aggregatePolicyCombinesSplitAmountsBeforeScoringAndCheckingBalance() {
        val result = PostingChecker.check(simpleSpecification(DuplicatePolicy.AGGREGATE), listOf(
            debit("cash", "250.00"), debit("cash", "350.00"), credit("bank", "600.00"),
        ))

        assertScore(result, earned = 4, maximum = 4, correct = true)
        assertTrue(result.feedbackCodes.isEmpty())
    }

    @Test
    fun aggregationDoesNotGiveAmountPointsForAnIncorrectCombinedSum() {
        val result = PostingChecker.check(simpleSpecification(DuplicatePolicy.AGGREGATE), listOf(
            debit("cash", "250.00"), debit("cash", "250.00"), credit("bank", "600.00"),
        ))

        assertScore(result, earned = 3, maximum = 4, correct = false)
        assertTrue("wrong_amount" in result.feedbackCodes)
        assertTrue("unbalanced" in result.feedbackCodes)
    }

    @Test
    fun aggregationGroupsByBothAccountAndSide() {
        val specification = postingSpecification(
            listOf(debit("cash", "100.00"), debit("goods", "200.00"), credit("cash", "300.00")),
            duplicatePolicy = DuplicatePolicy.AGGREGATE,
        )

        val result = PostingChecker.check(specification, listOf(
            debit("cash", "40.00"), debit("cash", "60.00"),
            debit("goods", "200.00"), credit("cash", "300.00"),
        ))

        assertScore(result, earned = 6, maximum = 6, correct = true)
    }
}
