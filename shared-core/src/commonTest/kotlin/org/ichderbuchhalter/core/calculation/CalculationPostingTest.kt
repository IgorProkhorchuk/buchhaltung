package org.ichderbuchhalter.core.calculation

import org.ichderbuchhalter.core.posting.DuplicatePolicy
import org.ichderbuchhalter.core.posting.PostingChecker
import kotlin.test.*

class CalculationPostingTest {
    @Test
    fun optionalPostingAddsItsComponentPointsToTheNumericFields() {
        val posting = postingSpecification()
        val result = CalculationChecker.check(discountSpecification().copy(posting = posting),
            discountAnswer().copy(posting = finalPosting()))

        assertScore(result, 6, 6, true)
        assertEquals(PostingChecker.check(posting, finalPosting()), result.posting)
    }

    @Test
    fun missingRequiredPostingKeepsNumericPointsAndTheFullMaximum() {
        val posting = postingSpecification()
        val result = CalculationChecker.check(discountSpecification().copy(posting = posting), discountAnswer())

        assertScore(result, 2, 6, false)
        assertEquals(PostingChecker.check(posting, emptyList()), result.posting)
    }

    @Test
    fun wrongPostingAmountsRetainAccountPointsAndNumericCredit() {
        val rows = finalPosting("800.00")
        val posting = postingSpecification()
        val result = CalculationChecker.check(discountSpecification().copy(posting = posting), discountAnswer().copy(posting = rows))

        assertScore(result, 4, 6, false)
        assertEquals(PostingChecker.check(posting, rows), result.posting)
    }

    @Test
    fun numericFollowThroughDoesNotImplicitlyChangeThePostingReference() {
        val posting = postingSpecification()
        val result = CalculationChecker.check(discountSpecification().copy(posting = posting),
            discountAnswer("90.00", "910.00").copy(posting = finalPosting("910.00")))

        assertScore(result, 3, 6, false)
        assertTransferred(result, "payable", "discount")
        assertEquals(PostingChecker.check(posting, finalPosting("910.00")), result.posting)
    }

    @Test
    fun correctPostingPreservesItsPointsWithoutRepairingTheNumericMistake() {
        val result = CalculationChecker.check(discountSpecification().copy(posting = postingSpecification()),
            discountAnswer("90.00", "910.00").copy(posting = finalPosting()))

        assertScore(result, 5, 6, false)
        assertTrue(assertNotNull(result.posting).isCorrect)
        assertEquals(0, result.fieldResults[0].earnedPoints)
    }

    @Test
    fun postingAlternativesKeepTheirExistingSelectionAndMaximum() {
        val posting = postingSpecification().copy(references = listOf(finalPosting(), finalPosting("950.00")))
        val result = CalculationChecker.check(discountSpecification().copy(posting = posting),
            discountAnswer().copy(posting = finalPosting("950.00")))

        assertScore(result, 6, 6, true)
        assertEquals(1, assertNotNull(result.posting).selectedReferenceIndex)
        assertEquals(PostingChecker.check(posting, finalPosting("950.00")), result.posting)
    }

    @Test
    fun postingAggregationHonorsTheExistingDuplicatePolicy() {
        val posting = postingSpecification().copy(duplicatePolicy = DuplicatePolicy.AGGREGATE)
        val rows = listOf(finalPosting("450.00")[0], finalPosting("450.00")[0], finalPosting()[1])
        val result = CalculationChecker.check(discountSpecification().copy(posting = posting), discountAnswer().copy(posting = rows))

        assertScore(result, 6, 6, true)
        assertEquals(PostingChecker.check(posting, rows), result.posting)
    }

    @Test
    fun unexpectedPostingCannotIncreasePointsWhenTheSpecificationHasNoPosting() {
        val result = CalculationChecker.check(discountSpecification(), discountAnswer().copy(posting = finalPosting()))

        assertScore(result, 2, 2, false)
        assertNull(result.posting)
        assertTrue("unexpected_posting" in result.feedbackCodes)
    }
}
