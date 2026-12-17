package org.ichderbuchhalter.trainer

import org.ichderbuchhalter.core.fullcycle.*
import org.ichderbuchhalter.core.money.MoneyInput
import org.ichderbuchhalter.core.money.MoneyInputResult
import org.ichderbuchhalter.core.posting.PostingRow as CoreRow

internal data class CheckedFullCycle(
    val result: FullCycleResult,
    val postingInputs: Map<String, PostingInput>,
    val invalidAmounts: Set<CycleMoney>,
    val stageCodes: List<Set<String>>,
)

/** Parses copies of editable values; raw drafts and grading policy remain with their respective owners. */
internal class FullCycleSubmission(private val model: FullCycleModel) {
    fun check(draft: FullCycleDraft): CheckedFullCycle {
        val invalid = mutableSetOf<CycleMoney>()
        val codes = List(4) { mutableSetOf<String>() }
        val inputs = model.operations.associate { it.id to PostingSubmission(it.model).prepare(draft.operations.getValue(it.id)) }
        inputs.values.forEach { codes[1].addAll(it.feedbackCodes) }
        val operations = model.operations.filter { operation ->
            val posting = draft.operations.getValue(operation.id)
            (posting.debit + posting.credit).any { it.account.isNotBlank() || it.amount.isNotBlank() }
        }.map { FullCycleOperationAnswer(it.id, inputs.getValue(it.id).rows) }
        val opening = draft.opening.map { (id, value) -> row(id, value, invalid, codes[0]) }
        val closing = draft.closing.map { (id, value) ->
            FullCycleAccountClosing(id, amount(value.debit, invalid, codes[2]), amount(value.credit, invalid, codes[2]),
                row(id, value.balance, invalid, codes[2]))
        }
        val balance = draft.balance.map { (id, value) -> row(id, value, invalid, codes[3]) }
        val result = FullCycleChecker.check(model.specification, FullCycleAnswer(opening, operations, closing, balance))
        return CheckedFullCycle(result.copy(isCorrect = result.isCorrect && codes.all { it.isEmpty() }), inputs, invalid, codes)
    }

    private fun row(id: String, value: CycleBalanceDraft, invalid: MutableSet<CycleMoney>, codes: MutableSet<String>) =
        CoreRow(id, value.side, amount(value.amount, invalid, codes))

    private fun amount(value: CycleMoney, invalid: MutableSet<CycleMoney>, codes: MutableSet<String>): String? =
        when (val parsed = MoneyInput.parse(value.raw, model.base.currency)) {
            is MoneyInputResult.Complete -> parsed.canonical
            MoneyInputResult.Incomplete -> {
                if (value.raw.isNotBlank()) codes += "incomplete"
                null
            }
            MoneyInputResult.Invalid -> {
                invalid += value
                codes += "invalid_amount"
                null
            }
        }
}
