package org.ichderbuchhalter.core.fullcycle

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import org.ichderbuchhalter.core.posting.PostingRow
import org.ichderbuchhalter.core.posting.PostingSide

internal data class CycleLedgerAccount(val debit: CycleAmount, val credit: CycleAmount, val balance: CycleAmount)

/** Reconstructs balances from submitted opening values and movements, carrying their original sources. */
internal class FullCycleLedger(
    specification: FullCycleSpecification,
    input: FullCycleInput,
    postings: List<FullCyclePosting>,
) {
    private val openingReference = specification.opening.associateBy { it.accountId }
    val accounts: Map<String, CycleLedgerAccount> = specification.closingReference.associate { closing ->
        val id = closing.accountId
        val normalSide = specification.normalSides.getValue(id)
        val opening = opening(id, input.opening[id], normalSide)
        val debit = turnover(id, PostingSide.DEBIT, postings)
        val credit = turnover(id, PostingSide.CREDIT, postings)
        id to CycleLedgerAccount(debit, credit, opening + debit - credit)
    }

    private fun opening(id: String, row: PostingRow?, normalSide: PostingSide): CycleAmount {
        val reference = openingReference[id] ?: return CycleAmount(BigDecimal.ZERO)
        val amount = FullCycleAmounts.balance(row, id, normalSide)
        val canonical = checkNotNull(FullCycleAmounts.balance(reference, id, normalSide))
        val sources = if (amount != null && amount.compareTo(canonical) != 0) {
            setOf(FullCycleSource(FullCycleStage.OPENING, id))
        } else emptySet()
        return CycleAmount(amount, sources)
    }

    private fun turnover(id: String, side: PostingSide, postings: List<FullCyclePosting>): CycleAmount =
        postings.fold(CycleAmount(BigDecimal.ZERO)) { sum, posting -> sum + posting.turnover(id, side) }
}
