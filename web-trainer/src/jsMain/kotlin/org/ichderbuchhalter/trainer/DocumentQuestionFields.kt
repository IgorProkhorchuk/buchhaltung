package org.ichderbuchhalter.trainer

import org.ichderbuchhalter.core.document.DocumentQuestionResult

/** Accessible question groups own selections and keep feedback linked to the source document fields. */
internal class DocumentQuestionFields(
    private val model: DocumentModel,
    private val draft: DocumentDraft,
    private val documentView: TrainingDocumentView,
    private val feedback: DocumentFeedback,
    private val changed: () -> Unit,
) {
    val root: dynamic = element("div", css = "document-questions")
    private val messages = mutableMapOf<String, dynamic>()
    private val groups = mutableMapOf<String, dynamic>()
    private val inputs = mutableMapOf<String, List<dynamic>>()

    init { model.questions.forEach { render(it) } }

    private fun render(question: DocumentQuestionModel) {
        val definition = model.specification.questions.single { it.id == question.id }
        val group = element("fieldset", css = "document-question")
        group.appendChild(element("legend", question.label))
        val copy = choiceText(model.posting.language)
        group.appendChild(element("p", if (definition.reference.size > 1) copy.multiple else copy.single, "document-selection-hint"))
        val message = element("p", css = "document-question-feedback")
        message.id = "document-question-feedback-${js("crypto.randomUUID()") as String}"
        group.setAttribute("aria-describedby", (listOf(message.id as String) +
            documentView.descriptionIds(definition.documentFieldIds)).joinToString(" "))
        val selected = draft.selected.getOrPut(question.id) { mutableSetOf() }
        val name = "document-question-${js("crypto.randomUUID()") as String}"
        inputs[question.id] = question.options.map { option ->
            val label = element("label", css = "choice-option")
            val input = element("input")
            input.type = if (definition.reference.size > 1) "checkbox" else "radio"
            input.name = name
            input.value = option.id
            input.checked = option.id in selected
            input.addEventListener("change", { _: dynamic ->
                if (definition.reference.size == 1) selected.clear()
                if (input.checked == true) selected.add(option.id) else selected.remove(option.id)
                changed()
            })
            label.appendChild(input)
            label.appendChild(element("span", option.label))
            group.appendChild(label)
            input
        }
        group.appendChild(message)
        root.appendChild(group)
        messages[question.id] = message
        groups[question.id] = group
    }

    fun clear() {
        messages.values.forEach { it.textContent = "" }
        groups.values.forEach { it.removeAttribute("aria-invalid") }
        inputs.values.flatten().forEach { it.removeAttribute("aria-invalid") }
        documentView.clear()
    }

    fun show(results: List<DocumentQuestionResult>) {
        results.forEach { result ->
            messages.getValue(result.id).textContent = feedback.question(result)
            if (result.earnedPoints == 0) {
                groups.getValue(result.id).setAttribute("aria-invalid", "true")
                inputs.getValue(result.id).forEach { it.setAttribute("aria-invalid", "true") }
                documentView.mark(result.documentFieldIds)
            }
        }
    }
}
