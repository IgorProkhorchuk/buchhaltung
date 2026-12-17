package org.ichderbuchhalter.core.document

import kotlin.test.*

class DocumentQuestionScoringTest {
    @Test
    fun completeAnswersEarnOnePointPerQuestionAndAllPostingPoints() {
        val result = DocumentChecker.check(documentSpecification(), documentAnswer())

        assertDocumentScore(result, 6, 6, true)
        assertEquals(listOf(1, 1), result.questionResults.map { it.earnedPoints })
        assertTrue(result.questionResults.all { it.feedbackCodes.isEmpty() })
        assertTrue(result.feedbackCodes.isEmpty())
    }

    @Test
    fun aSubsetOfAMultipleSelectionEarnsNoFractionOfTheQuestionPoint() {
        val result = DocumentChecker.check(documentSpecification(), documentAnswer(evidence = setOf("bank")))

        assertDocumentScore(result, 5, 6, false)
        assertEquals(listOf(1, 0), result.questionResults.map { it.earnedPoints })
        assertContains(result.questionResults[1].feedbackCodes, "wrong_answer")
    }

    @Test
    fun selectingAnExtraOptionInvalidatesAnOtherwiseCorrectSingleSelection() {
        val result = DocumentChecker.check(documentSpecification(), documentAnswer(method = setOf("bank", "cash")))

        assertDocumentScore(result, 5, 6, false)
        assertEquals(listOf(0, 1), result.questionResults.map { it.earnedPoints })
        assertContains(result.questionResults[0].feedbackCodes, "wrong_answer")
    }

    @Test
    fun anEmptySelectionIsIncompleteAndKeepsTheOtherQuestionPoints() {
        val result = DocumentChecker.check(documentSpecification(), documentAnswer(method = emptySet()))

        assertDocumentScore(result, 5, 6, false)
        assertEquals(0, result.questionResults[0].earnedPoints)
        assertEquals(setOf("incomplete"), result.questionResults[0].feedbackCodes)
    }

    @Test
    fun aWrongKnownOptionDoesNotInvalidateTheIndependentCorrectQuestionOrPosting() {
        val result = DocumentChecker.check(documentSpecification(), documentAnswer(method = setOf("cash")))

        assertDocumentScore(result, 5, 6, false)
        assertEquals(1, result.questionResults[1].earnedPoints)
        assertTrue(result.posting.isCorrect)
    }

    @Test
    fun anUnknownSelectedOptionCannotBeIgnoredToRecoverAnExactSet() {
        val result = DocumentChecker.check(documentSpecification(), documentAnswer(evidence = setOf("bank", "cash", "unknown")))

        assertDocumentScore(result, 5, 6, false)
        assertContains(result.questionResults[1].feedbackCodes, "wrong_answer")
    }

    @Test
    fun selectionOrderDoesNotChangeTheExactSetScore() {
        val result = DocumentChecker.check(documentSpecification(), documentAnswer(evidence = linkedSetOf("cash", "bank")))

        assertDocumentScore(result, 6, 6, true)
    }

    @Test
    fun allWrongQuestionsStillPreserveTheFourCorrectPostingPoints() {
        val result = DocumentChecker.check(documentSpecification(), documentAnswer(setOf("cash"), setOf("cash")))

        assertDocumentScore(result, 4, 6, false)
        assertEquals(listOf(0, 0), result.questionResults.map { it.earnedPoints })
    }

    @Test
    fun feedbackRetainsTheAuthoredFieldLinksForEachQuestionInSpecificationOrder() {
        val result = DocumentChecker.check(documentSpecification(), documentAnswer(method = setOf("cash")))

        assertDocumentScore(result, 5, 6, false)
        assertEquals(listOf("method", "evidence"), result.questionResults.map { it.id })
        assertEquals(listOf("description"), result.questionResults[0].documentFieldIds)
        assertEquals(listOf("date", "description"), result.questionResults[1].documentFieldIds)
        assertContains(result.questionResults[0].feedbackCodes, "wrong_answer")
    }

    @Test
    fun aSingleQuestionAndATwoRowPostingHaveAFivePointMaximum() {
        val specification = documentSpecification().let { it.copy(questions = it.questions.take(1)) }
        val answer = documentAnswer().let { it.copy(questions = it.questions.take(1)) }

        assertDocumentScore(DocumentChecker.check(specification, answer), 5, 5, true)
    }
}
