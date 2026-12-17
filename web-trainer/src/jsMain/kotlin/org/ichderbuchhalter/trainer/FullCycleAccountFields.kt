package org.ichderbuchhalter.trainer

import org.ichderbuchhalter.core.posting.PostingSide

/** Editable account balances and turnovers; the owning editor handles submission and feedback. */
internal class FullCycleAccountFields(
    private val model: FullCycleModel,
    private val edited: () -> Unit,
) {
    private val copy = fullCycleText(model.base.language)
    private val common = trainerText(model.base.language)
    private val fields = mutableListOf<Pair<CycleMoney, dynamic>>()

    fun balance(root: dynamic, id: String, draft: CycleBalanceDraft) {
        val group = account(root, id)
        balanceFields(group, draft, common.amount)
    }

    fun closing(root: dynamic, id: String, draft: CycleClosingDraft) {
        val group = account(root, id)
        val turnovers = element("div", css = "cycle-turnovers")
        group.appendChild(turnovers)
        money(turnovers, copy.debitTurnover, draft.debit)
        money(turnovers, copy.creditTurnover, draft.credit)
        balanceFields(group, draft.balance, copy.balance)
    }

    private fun account(root: dynamic, id: String): dynamic {
        val group = element("fieldset", css = "cycle-account")
        group.appendChild(element("legend", model.accountLabel(id)))
        root.appendChild(group)
        return group
    }

    private fun balanceFields(group: dynamic, draft: CycleBalanceDraft, amountLabel: String) {
        val label = element("label", copy.side, "cycle-field")
        val select = element("select")
        select.setAttribute("aria-label", copy.side)
        listOf("debit" to common.debit, "credit" to common.credit).forEach { (value, text) ->
            val option = element("option", text)
            option.value = value
            select.appendChild(option)
        }
        select.value = if (draft.side == PostingSide.DEBIT) "debit" else "credit"
        select.addEventListener("change", { _: dynamic ->
            draft.side = if (select.value == "debit") PostingSide.DEBIT else PostingSide.CREDIT
            edited()
        })
        label.appendChild(select)
        group.appendChild(label)
        money(group, amountLabel, draft.amount)
    }

    private fun money(group: dynamic, title: String, draft: CycleMoney) {
        val label = element("label", title, "cycle-field")
        val input = textInput("amount", title, draft.raw) {
            draft.raw = it
            edited()
        }
        input.inputMode = "decimal"
        label.appendChild(input)
        group.appendChild(label)
        fields.add(Pair<CycleMoney, dynamic>(draft, input))
    }

    fun markInvalid(invalid: Set<CycleMoney>) {
        fields.forEach { (draft, input) ->
            if (draft in invalid) input.setAttribute("aria-invalid", "true") else input.removeAttribute("aria-invalid")
        }
    }
}
