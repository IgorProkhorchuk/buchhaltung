package org.ichderbuchhalter.core.posting

import kotlin.test.assertEquals

/**
 * Proposed T-007 API, following content-contract.md section 6, Type 3.
 * PostingChecker.check accepts a specification and answer rows with canonical money strings.
 * Reference rows are complete and validated by the content boundary; answer fields may be null.
 * Result rowScores follow the selected reference's row order and expose accountPoints/amountPoints.
 * feedbackCodes are language-independent; selectedReferenceIndex is zero-based.
 * Production declarations and the checker are intentionally left for the implementation stage.
 */
internal fun debit(account: String? = null, amount: String? = null): PostingRow =
    PostingRow(accountId = account, side = PostingSide.DEBIT, amount = amount)

internal fun credit(account: String? = null, amount: String? = null): PostingRow =
    PostingRow(accountId = account, side = PostingSide.CREDIT, amount = amount)

internal fun postingSpecification(
    vararg references: List<PostingRow>,
    duplicatePolicy: DuplicatePolicy = DuplicatePolicy.REJECT,
    tolerance: String = "0.00",
): PostingSpecification = PostingSpecification(
    allowedAccountIds = setOf("cash", "bank", "goods", "vat", "payable", "expense", "equity"),
    references = references.toList(),
    duplicatePolicy = duplicatePolicy,
    tolerance = tolerance,
)

internal fun simpleSpecification(
    duplicatePolicy: DuplicatePolicy = DuplicatePolicy.REJECT,
    tolerance: String = "0.00",
): PostingSpecification = postingSpecification(
    listOf(debit("cash", "600.00"), credit("bank", "600.00")),
    duplicatePolicy = duplicatePolicy,
    tolerance = tolerance,
)

internal fun assertScore(result: PostingResult, earned: Int, maximum: Int, correct: Boolean) {
    assertEquals(earned, result.earnedPoints, "Earned component points")
    assertEquals(maximum, result.maxPoints, "Maximum from reference rows")
    assertEquals(correct, result.isCorrect, "Full correctness is separate from the score")
    assertEquals(earned, result.rowScores.sumOf { it.accountPoints + it.amountPoints })
}
