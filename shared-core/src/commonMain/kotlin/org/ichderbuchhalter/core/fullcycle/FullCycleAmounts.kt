package org.ichderbuchhalter.core.fullcycle

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import org.ichderbuchhalter.core.posting.PostingRow
import org.ichderbuchhalter.core.posting.PostingSide

/** An unavailable dependency stays unavailable when combined with other amounts. */
internal data class CycleAmount(val value: BigDecimal?, val sources: Set<FullCycleSource> = emptySet()) {
    operator fun plus(other: CycleAmount): CycleAmount = CycleAmount(
        value?.let { left -> other.value?.let { left + it } }, sources + other.sources,
    )

    operator fun minus(other: CycleAmount): CycleAmount = CycleAmount(
        value?.let { left -> other.value?.let { left - it } }, sources + other.sources,
    )
}

/** Answer amounts cross a nullable, editable boundary before reaching canonical posting arithmetic. */
internal object FullCycleAmounts {
    private val money = Regex("[0-9]+\\.[0-9]{2}")

    fun read(raw: String?): BigDecimal? = raw?.takeIf { money.matches(it) }?.let(BigDecimal::parseString)

    fun balance(row: PostingRow?, id: String, normalSide: PostingSide): BigDecimal? {
        if (row?.accountId != id) return null
        val amount = read(row.amount) ?: return null
        if (amount.compareTo(BigDecimal.ZERO) == 0 && row.side != normalSide) return null
        return if (row.side == PostingSide.DEBIT) amount else -amount
    }

    fun unbalanced(rows: Collection<PostingRow>, normalSides: Map<String, PostingSide>): Boolean {
        val values = rows.map { row ->
            val id = row.accountId ?: return false
            val side = normalSides[id] ?: return false
            balance(row, id, side) ?: return false
        }
        return values.fold(BigDecimal.ZERO) { sum, value -> sum + value }.compareTo(BigDecimal.ZERO) != 0
    }
}
