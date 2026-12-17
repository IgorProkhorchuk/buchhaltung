package org.ichderbuchhalter.core.posting

import com.ionspin.kotlin.bignum.decimal.BigDecimal

internal data class PreparedPosting(val rows: List<PostingValues>, val feedbackCodes: Set<String>) {
    companion object {
        fun from(answer: List<PostingRow>, policy: DuplicatePolicy): PreparedPosting {
            val values = answer.map(PostingValues::from)
            val rows = values.filterNot { it.empty }
            val codes = mutableSetOf<String>()
            if (answer.indices.any { answer[it].amount != null && values[it].amount == null }) codes += "invalid_amount"
            if (rows.any { !it.complete }) codes += "incomplete"
            if (rows.all { it.amount != null } && !balanced(rows)) codes += "unbalanced"
            val prepared = when (policy) {
                DuplicatePolicy.REJECT -> {
                    if (duplicates(rows)) codes += "duplicate_row"
                    rows
                }
                DuplicatePolicy.AGGREGATE -> aggregate(rows)
            }
            // Stable ordering makes tied assignments independent of the order entered by the learner.
            val ordered = prepared.sortedWith(compareBy<PostingValues> { it.side.ordinal }
                .thenBy { it.accountId ?: "" }.thenBy { it.amount?.toPlainString() ?: "" })
            return PreparedPosting(ordered, codes)
        }

        private fun balanced(rows: List<PostingValues>): Boolean {
            val balance = rows.fold(BigDecimal.ZERO) { total, row ->
                val amount = checkNotNull(row.amount)
                if (row.side == PostingSide.DEBIT) total + amount else total - amount
            }
            return balance.compareTo(BigDecimal.ZERO) == 0
        }

        private fun duplicates(rows: List<PostingValues>): Boolean = rows
            .filter { it.accountId != null }
            .groupingBy { it.accountId to it.side }.eachCount().any { it.value > 1 }

        private fun aggregate(rows: List<PostingValues>): List<PostingValues> {
            val combined = rows.filter { it.complete }.groupBy { it.accountId to it.side }.values.map { group ->
                val amount = group.fold(BigDecimal.ZERO) { total, row -> total + checkNotNull(row.amount) }
                group.first().copy(amount = amount)
            }
            return combined + rows.filterNot { it.complete }
        }
    }
}
