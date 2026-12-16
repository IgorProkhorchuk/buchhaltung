package org.ichderbuchhalter.core.linkedposting

import org.ichderbuchhalter.core.posting.DuplicatePolicy
import org.ichderbuchhalter.core.posting.credit
import org.ichderbuchhalter.core.posting.debit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SubmittedDependencyMatchingTest {
    @Test
    fun sourceAmountsFollowMatchedReferenceRowsRegardlessOfAnswerRowOrder() {
        val specification = dependentSpecification(
            LinkedPostingExpression.StepAmount("cash-out", 1),
            splitFirst("1500.00", "500.00", "2000.00"), secondAmounts("500.00"),
        )
        val submitted = splitFirst("1400.00", "600.00", "2000.00")
        val answer = linkedAnswer(submitted, secondAmounts("600.00"))

        val result = LinkedPostingChecker.check(specification, answer)
        val reversed = LinkedPostingChecker.check(specification, answer.map { it.copy(rows = it.rows.reversed()) })

        assertLinkedScore(result, 8, 10, false)
        assertEquals(result, reversed)
        assertTransferred(result)
    }

    @Test
    fun aSourceAlternativeSuppliesItsOwnMatchedRows() {
        val base = dependentSpecification()
        val first = base.steps[0].copy(posting = base.steps[0].posting.copy(references = listOf(
            cashOut, listOf(debit("goods", "2000.00"), credit("cash", "2000.00")),
        )))
        val result = LinkedPostingChecker.check(base.copy(steps = listOf(first, base.steps[1])), linkedAnswer(
            listOf(debit("goods", "1900.00"), credit("cash", "1900.00")), secondAmounts("1900.00"),
        ))

        assertLinkedScore(result, 6, 8, false)
        assertEquals(1, result.stepResults[0].posting.selectedReferenceIndex)
        assertTransferred(result)
    }

    @Test
    fun aDerivedTargetAlternativeRetainsItsAuthoredReferenceIndex() {
        val base = dependentSpecification()
        val second = base.steps[1].copy(posting = base.steps[1].posting.copy(references = listOf(
            bankIn, listOf(debit("goods", "2000.00"), credit("transit", "2000.00")),
        )))
        val result = LinkedPostingChecker.check(base.copy(steps = listOf(base.steps[0], second)), linkedAnswer(
            firstAmounts("1900.00"), listOf(debit("goods", "1900.00"), credit("transit", "1900.00")),
        ))

        assertLinkedScore(result, 6, 8, false)
        assertEquals(1, result.stepResults[1].posting.selectedReferenceIndex)
        assertTransferred(result)
    }

    @Test
    fun fixedDocumentsKeepTheirIdentityWhenTheAnswerBlocksAreReversed() {
        val answer = linkedAnswer(firstAmounts("1900.00"), secondAmounts("1900.00"))
        val result = LinkedPostingChecker.check(dependentSpecification(), answer.reversed())

        assertLinkedScore(result, 6, 8, false)
        assertEquals(listOf("cash-out", "bank-in"), result.stepResults.map { it.answerStepId })
        assertTransferred(result)
    }

    @Test
    fun unorderedDependenciesResolveThroughMatchedBlocksRatherThanLearnerBlockIds() {
        val result = LinkedPostingChecker.check(dependentSpecification(chronology = StepChronology.UNORDERED), listOf(
            LinkedPostingAnswerStep("a", secondAmounts("1900.00")),
            LinkedPostingAnswerStep("b", firstAmounts("1900.00")),
        ))

        assertLinkedScore(result, 6, 8, false)
        assertEquals(listOf("b", "a"), result.stepResults.map { it.answerStepId })
        assertTransferred(result)
    }

    @Test
    fun unorderedAssignmentMaximizesScoresIncludingDependenciesInsteadOfFixingCanonicalTiesFirst() {
        val specification = dependentSpecification(product(previousAmount, constant("0.5")),
            cashOut, firstAmounts("1000.00"), StepChronology.UNORDERED)
        // Canonical scores are tied at 2 everywhere. Only b -> first, a -> second earns 6.
        val result = LinkedPostingChecker.check(specification, listOf(
            LinkedPostingAnswerStep("a", firstAmounts("600.00")),
            LinkedPostingAnswerStep("b", firstAmounts("1200.00")),
        ))

        assertLinkedScore(result, 6, 8, false)
        assertEquals(listOf("b", "a"), result.stepResults.map { it.answerStepId })
        assertTransferred(result)
    }

    @Test
    fun aggregateSourcesSupplyTheCombinedAmountOfTheMatchedReferenceRow() {
        val base = dependentSpecification()
        val first = base.steps[0].copy(posting = base.steps[0].posting.copy(duplicatePolicy = DuplicatePolicy.AGGREGATE))
        val result = LinkedPostingChecker.check(base.copy(steps = listOf(first, base.steps[1])), linkedAnswer(
            listOf(debit("transit", "900.00"), debit("transit", "1000.00"), credit("cash", "1900.00")),
            secondAmounts("1900.00"),
        ))

        assertLinkedScore(result, 6, 8, false)
        assertTrue("duplicate_row" !in result.stepResults[0].posting.feedbackCodes)
        assertTransferred(result)
    }

    @Test
    fun repeatedBlockIdsCannotOfferAnotherSourceAmountOrAddDependentPoints() {
        val result = LinkedPostingChecker.check(dependentSpecification(), linkedAnswer(
            firstAmounts("1900.00"), secondAmounts("1800.00"),
        ) + LinkedPostingAnswerStep("cash-out", firstAmounts("1800.00")))

        assertLinkedScore(result, 4, 8, false)
        assertTrue("duplicate_step" in result.feedbackCodes)
        assertTrue(result.stepResults[1].followThroughRows.isEmpty())
    }

    @Test
    fun targetToleranceAppliesToDerivedAmountsWithoutChangingTheSourcePolicy() {
        val base = dependentSpecification()
        val second = base.steps[1].copy(posting = base.steps[1].posting.copy(tolerance = "0.01"))
        val result = LinkedPostingChecker.check(base.copy(steps = listOf(base.steps[0], second)), linkedAnswer(
            firstAmounts("1900.00"), secondAmounts("1899.99"),
        ))

        assertLinkedScore(result, 6, 8, false)
        assertEquals(2, result.stepResults[0].posting.earnedPoints)
        assertTransferred(result)
    }
}
