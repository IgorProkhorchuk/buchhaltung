package org.ichderbuchhalter.core.posting

import com.ionspin.kotlin.bignum.decimal.BigDecimal

/** Matched amounts follow reference rows after the configured duplicate policy has been applied. */
internal data class PostingEvaluation(val result: PostingResult, val matchedAmounts: List<BigDecimal?>)

/** Deterministic Type 3 scoring. Inputs use account IDs and canonical money, never localized text. */
object PostingChecker {
    fun check(specification: PostingSpecification, answer: List<PostingRow>): PostingResult =
        evaluate(specification, answer).result

    internal fun evaluate(specification: PostingSpecification, answer: List<PostingRow>): PostingEvaluation {
        val prepared = PreparedPosting.from(answer, specification.duplicatePolicy)
        val matcher = PostingMatcher(specification.allowedAccountIds, BigDecimal.parseString(specification.tolerance))
        val references = specification.references.map { rows -> rows.map(PostingValues::from) }
        val matches = references.map { matcher.match(it, prepared.rows) }
        // maxBy returns the first maximum, preserving the contract's alternative tie rule.
        val selected = matches.indices.maxBy { matches[it].earnedPoints }
        val match = matches[selected]
        val result = PostingResult(
            rowScores = match.rowScores,
            selectedReferenceIndex = selected,
            feedbackCodes = PostingFeedback.codes(references[selected], prepared, match, matcher),
        )
        return PostingEvaluation(result, match.answerIndices.map { it?.let { index -> prepared.rows[index].amount } })
    }
}
