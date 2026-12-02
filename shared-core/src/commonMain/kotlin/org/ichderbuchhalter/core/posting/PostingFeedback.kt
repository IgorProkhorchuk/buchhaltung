package org.ichderbuchhalter.core.posting

internal object PostingFeedback {
    fun codes(
        reference: List<PostingValues>,
        answer: PreparedPosting,
        match: PostingMatch,
        matcher: PostingMatcher,
    ): Set<String> = buildSet {
        addAll(answer.feedbackCodes)
        match.answerIndices.forEachIndexed { index, answerIndex ->
            if (answerIndex == null) {
                add("incomplete")
            } else {
                val row = answer.rows[answerIndex]
                val score = match.rowScores[index]
                if (row.accountId != null && score.accountPoints == 0) add("wrong_account")
                if (row.amount != null && score.amountPoints == 0) add("wrong_amount")
            }
        }
        if (match.answerIndices.filterNotNull().size < answer.rows.size) add("extra_row")
        if ("wrong_account" in this && mirrored(reference, answer.rows, matcher)) add("mirrored_sides")
    }

    private fun mirrored(
        reference: List<PostingValues>,
        answer: List<PostingValues>,
        matcher: PostingMatcher,
    ): Boolean {
        if (reference.size != answer.size) return false
        val reversed = reference.map {
            it.copy(side = when (it.side) {
                PostingSide.DEBIT -> PostingSide.CREDIT
                PostingSide.CREDIT -> PostingSide.DEBIT
            })
        }
        return matcher.match(reversed, answer).earnedPoints == reference.size * 2
    }
}
