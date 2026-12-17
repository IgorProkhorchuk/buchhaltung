package org.ichderbuchhalter.core.posting

import com.ionspin.kotlin.bignum.decimal.BigDecimal

internal data class PostingValues(val accountId: String?, val side: PostingSide, val amount: BigDecimal?) {
    val empty: Boolean get() = accountId == null && amount == null
    val complete: Boolean get() = accountId != null && amount != null

    companion object {
        private val decimalAmount = Regex("-?[0-9]+(?:\\.[0-9]+)?")

        fun from(row: PostingRow): PostingValues =
            PostingValues(row.accountId, row.side,
                row.amount?.takeIf { decimalAmount.matches(it) }?.let(BigDecimal::parseString))
    }
}
