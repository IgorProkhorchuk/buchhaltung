package org.ichderbuchhalter.core.document

import org.ichderbuchhalter.core.posting.PostingRow
import org.ichderbuchhalter.core.posting.PostingSide
import org.ichderbuchhalter.core.posting.PostingSpecification
import kotlin.test.assertEquals

/** Input data only: all assessment is performed through DocumentChecker. */
internal fun documentSpecification() = DocumentSpecification(
    listOf(
        DocumentQuestion("method", setOf("bank"), listOf("description")),
        DocumentQuestion("evidence", setOf("bank", "cash"), listOf("date", "description")),
    ),
    PostingSpecification(setOf("bank", "receivable", "revenue"), listOf(documentPosting())),
)

internal fun documentPosting(amount: String = "200.00") = listOf(
    PostingRow("bank", PostingSide.DEBIT, amount),
    PostingRow("receivable", PostingSide.CREDIT, amount),
)

internal fun documentAnswer(
    method: Set<String> = setOf("bank"),
    evidence: Set<String> = setOf("bank", "cash"),
) = DocumentAnswer(listOf(DocumentQuestionAnswer("method", method), DocumentQuestionAnswer("evidence", evidence)), documentPosting())

internal fun assertDocumentScore(result: DocumentResult, earned: Int, maximum: Int, correct: Boolean) {
    assertEquals(earned, result.earnedPoints)
    assertEquals(maximum, result.maxPoints)
    assertEquals(correct, result.isCorrect)
}
