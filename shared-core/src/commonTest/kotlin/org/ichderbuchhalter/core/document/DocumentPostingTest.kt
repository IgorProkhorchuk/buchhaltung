package org.ichderbuchhalter.core.document

import org.ichderbuchhalter.core.posting.*
import kotlin.test.*

class DocumentPostingTest {
    @Test
    fun anAbsentPostingPreservesQuestionPointsAndTheFullPostingMaximum() {
        val specification = documentSpecification()
        val result = DocumentChecker.check(specification, documentAnswer().copy(posting = null))

        assertDocumentScore(result, 2, 6, false)
        assertEquals(PostingChecker.check(specification.posting, emptyList()), result.posting)
        assertContains(result.posting.feedbackCodes, "incomplete")
    }

    @Test
    fun anExplicitlyEmptyPostingIsAssessedAsUnfinished() {
        val result = DocumentChecker.check(documentSpecification(), documentAnswer().copy(posting = emptyList()))

        assertDocumentScore(result, 2, 6, false)
        assertContains(result.posting.feedbackCodes, "incomplete")
    }

    @Test
    fun wrongAmountsRetainAccountPointsAndAllCorrectQuestionPoints() {
        val specification = documentSpecification()
        val rows = documentPosting("180.00")
        val result = DocumentChecker.check(specification, documentAnswer().copy(posting = rows))

        assertDocumentScore(result, 4, 6, false)
        assertEquals(PostingChecker.check(specification.posting, rows), result.posting)
        assertContains(result.posting.feedbackCodes, "wrong_amount")
    }

    @Test
    fun aWrongAccountKeepsItsAmountPointAndTheOtherComponents() {
        val specification = documentSpecification()
        val rows = documentPosting().mapIndexed { index, row -> if (index == 0) row.copy(accountId = "revenue") else row }
        val result = DocumentChecker.check(specification, documentAnswer().copy(posting = rows))

        assertDocumentScore(result, 5, 6, false)
        assertEquals(PostingChecker.check(specification.posting, rows), result.posting)
        assertContains(result.posting.feedbackCodes, "wrong_account")
    }

    @Test
    fun anAlternativeReferenceUsesTheExistingPostingSelectionAndMaximum() {
        val original = documentSpecification()
        val specification = original.copy(posting = original.posting.copy(
            references = listOf(documentPosting(), documentPosting("210.00"))))
        val rows = documentPosting("210.00")
        val result = DocumentChecker.check(specification, documentAnswer().copy(posting = rows))

        assertDocumentScore(result, 6, 6, true)
        assertEquals(1, result.posting.selectedReferenceIndex)
        assertEquals(PostingChecker.check(specification.posting, rows), result.posting)
    }

    @Test
    fun explicitPostingToleranceAlsoAppliesInsideDocumentAssessment() {
        val original = documentSpecification()
        val specification = original.copy(posting = original.posting.copy(tolerance = "0.01"))
        val rows = documentPosting("200.01")
        val result = DocumentChecker.check(specification, documentAnswer().copy(posting = rows))

        assertDocumentScore(result, 6, 6, true)
        assertEquals(PostingChecker.check(specification.posting, rows), result.posting)
    }

    @Test
    fun theDefaultPostingToleranceDoesNotSilentlyAcceptACentDifference() {
        val result = DocumentChecker.check(documentSpecification(), documentAnswer().copy(posting = documentPosting("200.01")))

        assertDocumentScore(result, 4, 6, false)
        assertContains(result.posting.feedbackCodes, "wrong_amount")
    }

    @Test
    fun aggregatedPostingRowsKeepTheAuthoredDuplicatePolicy() {
        val original = documentSpecification()
        val specification = original.copy(posting = original.posting.copy(duplicatePolicy = DuplicatePolicy.AGGREGATE))
        val rows = listOf(documentPosting("100.00")[0], documentPosting("100.00")[0], documentPosting()[1])
        val result = DocumentChecker.check(specification, documentAnswer().copy(posting = rows))

        assertDocumentScore(result, 6, 6, true)
        assertEquals(PostingChecker.check(specification.posting, rows), result.posting)
    }

    @Test
    fun anExtraPostingRowCannotHideBehindAnOtherwisePerfectScore() {
        val specification = documentSpecification()
        val rows = documentPosting() + PostingRow("revenue", PostingSide.DEBIT, "1.00")
        val result = DocumentChecker.check(specification, documentAnswer().copy(posting = rows))

        assertDocumentScore(result, 6, 6, false)
        assertContains(result.posting.feedbackCodes, "extra_row")
        assertEquals(PostingChecker.check(specification.posting, rows), result.posting)
    }

    @Test
    fun unfinishedPostingFieldsDoNotCrashOrRemoveCorrectQuestionPoints() {
        val specification = documentSpecification()
        val rows = listOf(PostingRow(null, PostingSide.DEBIT, null), documentPosting()[1])
        val result = DocumentChecker.check(specification, documentAnswer().copy(posting = rows))

        assertDocumentScore(result, 4, 6, false)
        assertEquals(PostingChecker.check(specification.posting, rows), result.posting)
        assertContains(result.posting.feedbackCodes, "incomplete")
    }

    @Test
    fun malformedPostingAmountsAreDiagnosedWithoutLosingQuestionCredit() {
        val specification = documentSpecification()
        val rows = documentPosting("not-a-number")
        val result = DocumentChecker.check(specification, documentAnswer().copy(posting = rows))

        assertDocumentScore(result, 4, 6, false)
        assertEquals(PostingChecker.check(specification.posting, rows), result.posting)
        assertFalse(result.posting.isCorrect)
        assertTrue(result.posting.feedbackCodes.isNotEmpty())
    }
}
