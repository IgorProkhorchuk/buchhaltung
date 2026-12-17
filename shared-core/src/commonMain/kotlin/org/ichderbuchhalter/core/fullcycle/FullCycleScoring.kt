package org.ichderbuchhalter.core.fullcycle

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import org.ichderbuchhalter.core.posting.PostingRow

/** Applies stage policies and preserves root causes when closing balances move to the final balance. */
internal class FullCycleScoring(
    private val specification: FullCycleSpecification,
    private val input: FullCycleInput,
    private val ledger: FullCycleLedger,
) {
    private val components = FullCycleComponents(specification.normalSides)
    private val unclosed = specification.mustCloseAccountIds.filter { id ->
        nonzero(ledger.accounts.getValue(id).balance.value) || nonzero(submittedClosing(id))
    }.toSet()
    val opening = specification.opening.map { reference ->
        val id = checkNotNull(reference.accountId)
        FullCycleBalanceResult(id, components.balance(reference, input.opening[id]))
    }
    val closing = specification.closingReference.map { reference -> closing(reference) }
    private val closingById = closing.associateBy { it.accountId }
    val balance = specification.balanceReference.map { reference ->
        val id = checkNotNull(reference.accountId)
        FullCycleBalanceResult(id, components.balance(reference, input.balance[id], finalDependency(id)))
    }
    val feedbackCodes: Set<String> = buildSet {
        if (input.opening.size == specification.opening.size &&
            FullCycleAmounts.unbalanced(input.opening.values, specification.normalSides)) add("unbalanced_opening")
        if (input.balance.size == specification.balanceReference.size &&
            FullCycleAmounts.unbalanced(input.balance.values, specification.normalSides)) add("unbalanced_balance")
        if (unclosed.isNotEmpty()) add("account_not_closed")
    }

    private fun closing(reference: FullCycleAccountClosing): FullCycleClosingResult {
        val id = reference.accountId
        val row = input.closing[id]
        val account = ledger.accounts.getValue(id)
        val balance = components.balance(reference.balance, row?.balance, account.balance)
        val feedback = balance.feedbackCodes + if (id in unclosed) setOf("account_not_closed") else emptySet()
        return FullCycleClosingResult(id,
            components.amount(checkNotNull(reference.debitTurnover), row?.debitTurnover, account.debit),
            components.amount(checkNotNull(reference.creditTurnover), row?.creditTurnover, account.credit),
            balance.copy(feedbackCodes = feedback))
    }

    private fun finalDependency(id: String): CycleAmount {
        val value = submittedClosing(id)
        val checked = closingById.getValue(id).balance
        val sources = when {
            value == null -> emptySet()
            checked.followThroughSources.isNotEmpty() -> checked.followThroughSources
            checked.earnedPoints == 0 -> setOf(FullCycleSource(FullCycleStage.CLOSING, id))
            else -> emptySet()
        }
        return CycleAmount(value, sources)
    }

    private fun submittedClosing(id: String): BigDecimal? =
        FullCycleAmounts.balance(input.closing[id]?.balance, id, specification.normalSides.getValue(id))

    private fun nonzero(value: BigDecimal?): Boolean = value != null && value.compareTo(BigDecimal.ZERO) != 0
}
