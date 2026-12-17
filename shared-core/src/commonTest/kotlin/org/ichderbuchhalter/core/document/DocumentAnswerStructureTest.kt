package org.ichderbuchhalter.core.document

import kotlin.test.*

class DocumentAnswerStructureTest {
    @Test
    fun questionIdsBindAnswersIndependentlyOfSubmissionOrder() {
        val answer = documentAnswer()
        val result = DocumentChecker.check(documentSpecification(), answer.copy(questions = answer.questions.reversed()))

        assertDocumentScore(result, 6, 6, true)
        assertEquals(listOf("method", "evidence"), result.questionResults.map { it.id })
    }

    @Test
    fun anOmittedQuestionRemainsInTheResultAndInTheMaximum() {
        val answer = documentAnswer()
        val result = DocumentChecker.check(documentSpecification(), answer.copy(questions = answer.questions.drop(1)))

        assertDocumentScore(result, 5, 6, false)
        assertContains(result.feedbackCodes, "missing_question")
        assertEquals(0, result.questionResults[0].earnedPoints)
        assertEquals(setOf("incomplete"), result.questionResults[0].feedbackCodes)
        assertEquals(listOf("description"), result.questionResults[0].documentFieldIds)
    }

    @Test
    fun aCompletelyMissingAnswerHasZeroPointsAndTheFullMaximum() {
        val result = DocumentChecker.check(documentSpecification(), DocumentAnswer(emptyList()))

        assertDocumentScore(result, 0, 6, false)
        assertEquals(2, result.questionResults.size)
        assertTrue(result.questionResults.all { "incomplete" in it.feedbackCodes })
        assertContains(result.feedbackCodes, "missing_question")
        assertContains(result.posting.feedbackCodes, "incomplete")
    }

    @Test
    fun aCorrectDuplicateDoesNotProvideASecondAttemptAfterTheWrongFirstAnswer() {
        val answer = documentAnswer(method = setOf("cash"))
        val result = DocumentChecker.check(documentSpecification(), answer.copy(
            questions = answer.questions + DocumentQuestionAnswer("method", setOf("bank"))))

        assertDocumentScore(result, 5, 6, false)
        assertContains(result.feedbackCodes, "duplicate_question")
        assertEquals(0, result.questionResults[0].earnedPoints)
        assertEquals(2, result.questionResults.size)
    }

    @Test
    fun aWrongDuplicateDoesNotReplaceTheCorrectFirstAnswerButIsDiagnosed() {
        val answer = documentAnswer()
        val result = DocumentChecker.check(documentSpecification(), answer.copy(
            questions = answer.questions + DocumentQuestionAnswer("method", setOf("cash"))))

        assertDocumentScore(result, 6, 6, false)
        assertContains(result.feedbackCodes, "duplicate_question")
        assertEquals(1, result.questionResults[0].earnedPoints)
    }

    @Test
    fun anExtraQuestionCannotIncreaseTheScoreOrDisappearWithoutDiagnosis() {
        val answer = documentAnswer()
        val result = DocumentChecker.check(documentSpecification(), answer.copy(
            questions = answer.questions + DocumentQuestionAnswer("unknown", setOf("bank"))))

        assertDocumentScore(result, 6, 6, false)
        assertContains(result.feedbackCodes, "extra_question")
        assertEquals(2, result.questionResults.size)
    }

    @Test
    fun reusedOptionIdsAreAssessedOnlyWithinTheirOwnQuestion() {
        val result = DocumentChecker.check(documentSpecification(), documentAnswer(setOf("bank"), setOf("bank")))

        assertDocumentScore(result, 5, 6, false)
        assertEquals(listOf(1, 0), result.questionResults.map { it.earnedPoints })
    }

    @Test
    fun repeatedCheckingIsDeterministicAndDoesNotMutateTheAnswerOrSpecification() {
        val specification = documentSpecification()
        val answer = documentAnswer(method = setOf("cash"))
        val originalSpecification = documentSpecification()
        val originalAnswer = documentAnswer(method = setOf("cash"))

        val first = DocumentChecker.check(specification, answer)
        val second = DocumentChecker.check(specification, answer)

        assertDocumentScore(first, 5, 6, false)
        assertEquals(first, second)
        assertEquals(originalSpecification, specification)
        assertEquals(originalAnswer, answer)
    }
}
