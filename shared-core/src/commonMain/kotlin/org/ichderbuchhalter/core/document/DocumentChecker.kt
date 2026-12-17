package org.ichderbuchhalter.core.document

import org.ichderbuchhalter.core.choice.ChoiceChecker
import org.ichderbuchhalter.core.posting.PostingChecker

/** Scores questions and their independent posting without changing the authored document links. */
object DocumentChecker {
    fun check(specification: DocumentSpecification, answer: DocumentAnswer): DocumentResult {
        val input = DocumentInput(specification, answer)
        val questions = specification.questions.map { question ->
            score(question, input.questions[question.id]?.selected.orEmpty())
        }
        val posting = PostingChecker.check(specification.posting, answer.posting.orEmpty())
        val earned = questions.sumOf { it.earnedPoints } + posting.earnedPoints
        val maximum = questions.size + posting.maxPoints
        val correct = earned == maximum && input.feedbackCodes.isEmpty() && posting.isCorrect
        return DocumentResult(questions, posting, earned, maximum, correct, input.feedbackCodes)
    }

    private fun score(question: DocumentQuestion, selected: Set<String>): DocumentQuestionResult {
        val choice = ChoiceChecker(question.reference).check(selected)
        val feedback = when {
            selected.isEmpty() -> setOf("incomplete")
            !choice.isCorrect -> setOf("wrong_answer")
            else -> emptySet()
        }
        return DocumentQuestionResult(question.id, choice.earnedPoints, question.documentFieldIds, feedback)
    }
}
