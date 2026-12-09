package org.ichderbuchhalter.trainer

import org.ichderbuchhalter.core.money.MoneyInputResult

internal class BalanceChangeEditor(
    private val root: dynamic,
    private val model: BalanceChangeModel,
    private val draft: BalanceChangeDraft,
    private val help: ExerciseHelpView,
) : ExerciseEditor {
    private val copy = choiceText(model.language)
    private val text = balanceChangeText(model.language)
    private val feedback = ExerciseFeedbackView(copy.points, copy.correct, help, model.language)
    private val submission = BalanceChangeSubmission(model)
    private val typeField: dynamic = typeField()
    private val amountField: dynamic = if (model.referenceDelta == null) null else moneyField()

    init {
        root.replaceChildren()
        root.className = "balance-change-editor"
        root.appendChild(label(text.type, typeField))
        if (amountField != null) {
            root.appendChild(label(text.amount, amountField))
            root.appendChild(element("p", "${postingCheckText(model.language).moneyHint} (${model.currency})",
                "posting-money-hint"))
        }
        root.appendChild(button(copy.check, "posting-check") { check() })
        root.appendChild(feedback.root)
    }

    private fun typeField(): dynamic {
        val select = element("select")
        val placeholder = element("option", text.choose)
        placeholder.value = ""
        select.appendChild(placeholder)
        model.changeTypes.forEach { id ->
            val option = element("option", text.types.getValue(id))
            option.value = id
            select.appendChild(option)
        }
        select.value = draft.changeType ?: ""
        select.setAttribute("aria-label", text.type)
        select.addEventListener("change", { _: dynamic ->
            draft.changeType = (select.value as String).takeIf { it.isNotEmpty() }
            changed()
        })
        return select
    }

    private fun moneyField(): dynamic = textInput("delta", text.amount, draft.amount) {
        draft.amount = it
        changed()
    }

    private fun label(title: String, control: dynamic): dynamic {
        val label = element("label", css = "balance-change-field")
        label.appendChild(element("span", title))
        label.appendChild(control)
        return label
    }

    private fun changed() {
        typeField.removeAttribute("aria-invalid")
        amountField?.removeAttribute("aria-invalid")
        feedback.clear()
    }

    private fun check() {
        val checked = submission.check(draft)
        val result = checked.result
        typeField.setAttribute("aria-invalid", (draft.changeType == null || "wrong_change_type" in result.feedbackCodes).toString())
        amountField?.setAttribute("aria-invalid", (checked.amountInput !is MoneyInputResult.Complete ||
            "wrong_delta" in result.feedbackCodes).toString())
        feedback.show(result.earnedPoints, result.maxPoints, result.isCorrect,
            result.feedbackCodes.map { help.message(it, text.feedback.getValue(it)) })
    }

    override fun unmount() { root.replaceChildren() }
}
