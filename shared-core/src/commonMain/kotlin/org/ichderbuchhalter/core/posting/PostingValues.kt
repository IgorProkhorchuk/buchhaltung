package org.ichderbuchhalter.core.posting

import com.ionspin.kotlin.bignum.decimal.BigDecimal

internal data class PostingValues(val accountId: String?, val side: PostingSide, val amount: BigDecimal?) {
    val empty: Boolean get() = accountId == null && amount == null
    val complete: Boolean get() = accountId != null && amount != null

    companion object {
        fun from(row: PostingRow): PostingValues =
            PostingValues(row.accountId, row.side, row.amount?.let(BigDecimal::parseString))
    }
}
