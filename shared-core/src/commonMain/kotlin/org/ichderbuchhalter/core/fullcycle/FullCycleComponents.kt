package org.ichderbuchhalter.core.fullcycle

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import org.ichderbuchhalter.core.posting.PostingRow
import org.ichderbuchhalter.core.posting.PostingSide

/** One point per component, with authored values taking precedence over propagated alternatives. */
internal class FullCycleComponents(private val normalSides: Map<String, PostingSide>) {
    fun amount(reference: String, answer: String?, derived: CycleAmount): FullCycleComponentResult =
        score(BigDecimal.parseString(reference), FullCycleAmounts.read(answer), derived, inputCode(answer))

    fun balance(reference: PostingRow, answer: PostingRow?, derived: CycleAmount? = null): FullCycleComponentResult {
        val id = checkNotNull(reference.accountId)
        val side = normalSides.getValue(id)
        val canonical = checkNotNull(FullCycleAmounts.balance(reference, id, side))
        val actual = FullCycleAmounts.balance(answer, id, side)
        val error = when {
            answer?.amount == null -> "incomplete"
            answer.accountId != id -> "wrong_account"
            FullCycleAmounts.read(answer.amount) == null -> "invalid_amount"
            answer.side != reference.side -> "wrong_side"
            else -> "wrong_amount"
        }
        return score(canonical, actual, derived, error)
    }

    private fun score(
        reference: BigDecimal,
        answer: BigDecimal?,
        derived: CycleAmount?,
        error: String,
    ): FullCycleComponentResult {
        if (answer != null && answer.compareTo(reference) == 0) return FullCycleComponentResult(1)
        if (answer != null && derived?.value != null && answer.compareTo(derived.value) == 0) {
            return FullCycleComponentResult(1,
                if (derived.sources.isEmpty()) emptySet() else setOf("follow_through"), derived.sources)
        }
        val codes = setOf(error) + if (derived != null && derived.value == null) setOf("dependency_unavailable") else emptySet()
        return FullCycleComponentResult(0, codes)
    }

    private fun inputCode(raw: String?): String = when {
        raw == null -> "incomplete"
        FullCycleAmounts.read(raw) == null -> "invalid_amount"
        else -> "wrong_amount"
    }
}
