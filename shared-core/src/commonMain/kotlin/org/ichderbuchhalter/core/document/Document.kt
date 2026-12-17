package org.ichderbuchhalter.core.document

import org.ichderbuchhalter.core.posting.PostingResult
import org.ichderbuchhalter.core.posting.PostingRow
import org.ichderbuchhalter.core.posting.PostingSpecification

/** References and document field links have already passed content validation. */
data class DocumentQuestion(val id: String, val reference: Set<String>, val documentFieldIds: List<String>)
data class DocumentSpecification(val questions: List<DocumentQuestion>, val posting: PostingSpecification)

/** Empty selections and an absent posting represent unfinished input. */
data class DocumentQuestionAnswer(val id: String, val selected: Set<String>)
data class DocumentAnswer(val questions: List<DocumentQuestionAnswer>, val posting: List<PostingRow>? = null)

data class DocumentQuestionResult(
    val id: String,
    val earnedPoints: Int,
    val documentFieldIds: List<String>,
    val feedbackCodes: Set<String> = emptySet(),
)

data class DocumentResult(
    val questionResults: List<DocumentQuestionResult>,
    val posting: PostingResult,
    val earnedPoints: Int,
    val maxPoints: Int,
    val isCorrect: Boolean,
    val feedbackCodes: Set<String>,
)
