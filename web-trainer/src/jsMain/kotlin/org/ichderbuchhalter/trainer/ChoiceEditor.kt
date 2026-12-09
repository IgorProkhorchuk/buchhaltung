package org.ichderbuchhalter.trainer

import org.ichderbuchhalter.core.choice.ChoiceChecker

internal class ChoiceEditor(
    private val root: dynamic,
    private val model: ChoiceModel,
    private val selected: MutableSet<String>,
    private val help: ExerciseHelpView,
) : ExerciseEditor {
    private val copy = choiceText(model.language)
    private val feedback = ExerciseFeedbackView(copy.points, copy.correct, help, model.language)
    private val checker = ChoiceChecker(model.reference)

    init {
        root.replaceChildren()
        root.className = "choice-editor"
        // Each form owns its radio group, including when several exercises share a page.
        val form = element("form")
        form.addEventListener("submit", { event: dynamic -> event.preventDefault() })
        val group = element("fieldset")
        group.appendChild(element("legend", if (model.multiple) copy.multiple else copy.single))
        model.options.forEach { group.appendChild(option(it)) }
        form.appendChild(group)
        form.appendChild(button(copy.check, "posting-check") { check() })
        form.appendChild(feedback.root)
        root.appendChild(form)
    }

    private fun option(option: ChoiceOption): dynamic {
        val label = element("label", css = "choice-option")
        val input = element("input")
        input.type = if (model.multiple) "checkbox" else "radio"
        input.name = "choice"
        input.value = option.id
        input.checked = option.id in selected
        input.addEventListener("change", { _: dynamic ->
            if (!model.multiple) selected.clear()
            if (input.checked == true) selected.add(option.id) else selected.remove(option.id)
            feedback.clear()
        })
        label.appendChild(input)
        label.appendChild(element("span", option.label))
        return label
    }

    private fun check() {
        val result = checker.check(selected)
        val messages = if (result.isCorrect) emptyList() else
            listOf(if (selected.isEmpty()) help.message("incomplete", copy.incomplete) else
                help.message("incorrect", copy.incorrect))
        feedback.show(result.earnedPoints, result.maxPoints, result.isCorrect, messages)
    }

    override fun unmount() { root.replaceChildren() }
}
