package org.ichderbuchhalter.core.posting

import com.ionspin.kotlin.bignum.decimal.BigDecimal

internal data class PostingMatch(val answerIndices: List<Int?>, val rowScores: List<PostingRowScore>) {
    val earnedPoints: Int get() = rowScores.sumOf { it.earnedPoints }
}

internal class PostingMatcher(private val allowedAccounts: Set<String>, private val tolerance: BigDecimal) {
    fun match(reference: List<PostingValues>, answer: List<PostingValues>): PostingMatch {
        val scores = reference.map { expected -> answer.map { componentScore(expected, it) } }
        // Dummy columns permit missing rows; opposite sides are worse than a dummy and never paired.
        val weights = Array(reference.size) { row ->
            IntArray(answer.size + reference.size) { column ->
                when {
                    column >= answer.size -> 0
                    reference[row].side != answer[column].side -> -1
                    else -> scores[row][column].earnedPoints
                }
            }
        }
        val indices = MaximumAssignment(weights).solve().map { it.takeIf { column -> column < answer.size } }
        val rowScores = indices.mapIndexed { row, column ->
            if (column == null) PostingRowScore(0, 0) else scores[row][column]
        }
        return PostingMatch(indices, rowScores)
    }

    private fun componentScore(reference: PostingValues, answer: PostingValues): PostingRowScore {
        val account = answer.accountId == reference.accountId && answer.accountId in allowedAccounts
        val amount = answer.amount?.let {
            it > BigDecimal.ZERO && (it - checkNotNull(reference.amount)).abs() <= tolerance
        } ?: false
        return PostingRowScore(if (account) 1 else 0, if (amount) 1 else 0)
    }
}
