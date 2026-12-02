package org.ichderbuchhalter.core.posting

enum class PostingSide { DEBIT, CREDIT }
enum class DuplicatePolicy { REJECT, AGGREGATE }

/** Amounts are canonical decimal strings; null denotes an unfinished answer field. */
data class PostingRow(val accountId: String?, val side: PostingSide, val amount: String?)

/** References must already satisfy the content contract, including equal row counts. */
data class PostingSpecification(
    val allowedAccountIds: Set<String>,
    val references: List<List<PostingRow>>,
    val duplicatePolicy: DuplicatePolicy = DuplicatePolicy.REJECT,
    val tolerance: String = "0.00",
)

data class PostingRowScore(val accountPoints: Int, val amountPoints: Int) {
    val earnedPoints: Int get() = accountPoints + amountPoints
}

data class PostingResult(
    val rowScores: List<PostingRowScore>,
    val selectedReferenceIndex: Int,
    val feedbackCodes: Set<String>,
) {
    val earnedPoints: Int get() = rowScores.sumOf { it.earnedPoints }
    val maxPoints: Int get() = rowScores.size * 2
    val isCorrect: Boolean get() = earnedPoints == maxPoints && feedbackCodes.isEmpty()
}
