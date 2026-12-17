package org.ichderbuchhalter.trainer

import org.ichderbuchhalter.core.document.DocumentAnswer
import org.ichderbuchhalter.core.document.DocumentChecker
import org.ichderbuchhalter.core.document.DocumentQuestionAnswer
import org.ichderbuchhalter.core.document.DocumentResult

internal data class CheckedDocument(val result: DocumentResult, val postingInput: PostingInput)

internal class DocumentSubmission(private val model: DocumentModel) {
    fun check(draft: DocumentDraft): CheckedDocument {
        val posting = PostingSubmission(model.posting).prepare(draft.posting)
        val questions = model.questions.map { DocumentQuestionAnswer(it.id, draft.selected[it.id].orEmpty()) }
        val result = DocumentChecker.check(model.specification, DocumentAnswer(questions, posting.rows))
        return CheckedDocument(result.copy(
            posting = result.posting.copy(feedbackCodes = result.posting.feedbackCodes + posting.feedbackCodes),
            isCorrect = result.isCorrect && posting.feedbackCodes.isEmpty(),
        ), posting)
    }
}
