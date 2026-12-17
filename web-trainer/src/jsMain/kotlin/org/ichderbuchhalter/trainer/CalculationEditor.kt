package org.ichderbuchhalter.trainer

import org.ichderbuchhalter.core.calculation.CalculationInputKind

internal class CalculationEditor(
    private val root: dynamic,
    private val model: CalculationModel,
    private val draft: CalculationDraft,
    help: ExerciseHelpView,
) : ExerciseEditor {
    private val copy = calculationText(model.language)
    private val common = postingCheckText(model.language)
    private val feedback = CalculationFeedback(model, help)
    private val summary = ExerciseFeedbackView(common.points, copy.correct, help, model.language)
    private val inputs = mutableMapOf<String, dynamic>()
    private val messages = mutableMapOf<String, dynamic>()
    private var posting: PostingFields? = null

    init {
        root.className = "calculation-editor"
        root.replaceChildren()
        renderFields()
        model.posting?.let { postingModel ->
            val group = element("fieldset", css = "calculation-posting")
            group.appendChild(element("legend", copy.posting))
            val body = element("div")
            group.appendChild(body)
            root.appendChild(group)
            posting = PostingFields(body, postingModel, draft.posting) { clear() }
        }
        root.appendChild(button(common.check, "posting-check") { check() })
        root.appendChild(summary.root)
    }

    private fun renderFields() {
        val fields = element("div", css = "calculation-values")
        model.specification.fields.forEach { field ->
            val row = element("div", css = "calculation-field")
            val label = element("label", model.labels.getValue(field.id))
            val input = textInput(field.id, model.labels.getValue(field.id), draft.values[field.id].orEmpty()) {
                draft.values[field.id] = it
                clear()
            }
            input.inputMode = "decimal"
            label.appendChild(input)
            val hint = element("p", if (field.inputKind == CalculationInputKind.MONEY)
                "${common.moneyHint} (${model.currency})" else copy.decimalHint(field.scale), "calculation-hint")
            val message = element("p", css = "calculation-feedback")
            val id = js("crypto.randomUUID()") as String
            hint.id = "calculation-hint-$id"
            message.id = "calculation-feedback-$id"
            input.setAttribute("aria-describedby", "${hint.id} ${message.id}")
            row.appendChild(label)
            row.appendChild(hint)
            row.appendChild(message)
            fields.appendChild(row)
            inputs[field.id] = input
            messages[field.id] = message
        }
        root.appendChild(fields)
    }

    private fun clear() {
        inputs.values.forEach { it.removeAttribute("aria-invalid") }
        messages.values.forEach { it.textContent = "" }
        posting?.clearInvalid()
        summary.clear()
    }

    private fun check() {
        clear()
        val checked = CalculationSubmission(model).check(draft)
        checked.invalidFields.forEach { inputs.getValue(it).setAttribute("aria-invalid", "true") }
        checked.result.fieldResults.forEach { messages.getValue(it.id).textContent = feedback.field(it) }
        posting?.markInvalid(checkNotNull(checked.postingInput).invalidRows)
        val result = checked.result
        summary.show(result.earnedPoints, result.maxPoints, result.isCorrect, feedback.summary(checked))
    }

    override fun unmount() {
        posting?.close()
        root.replaceChildren()
    }
}
