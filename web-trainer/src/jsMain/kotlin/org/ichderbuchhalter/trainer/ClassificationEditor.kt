package org.ichderbuchhalter.trainer

import org.ichderbuchhalter.core.classification.ClassificationChecker

internal class ClassificationEditor(
    private val root: dynamic,
    private val model: ClassificationModel,
    private val assignments: MutableMap<String, String>,
) : ExerciseEditor {
    private val copy = choiceText(model.language)
    private val text = classificationText(model.language)
    private val feedback = ExerciseFeedbackView(copy.points, copy.correct)
    private val controls = mutableMapOf<String, dynamic>()
    private val checker = ClassificationChecker(model.reference)

    init {
        root.replaceChildren()
        root.className = "classification-editor"
        model.items.forEach { root.appendChild(item(it)) }
        root.appendChild(button(copy.check, "posting-check") { check() })
        root.appendChild(feedback.root)
    }

    private fun item(item: ClassificationOption): dynamic {
        val label = element("label", css = "classification-item")
        label.appendChild(element("span", item.label))
        val select = element("select")
        val placeholder = element("option", text.choose)
        placeholder.value = ""
        select.appendChild(placeholder)
        model.categories.forEach { category ->
            val option = element("option", category.label)
            option.value = category.id
            select.appendChild(option)
        }
        select.value = assignments[item.id] ?: ""
        select.addEventListener("change", { _: dynamic ->
            val value = select.value as String
            if (value.isEmpty()) assignments.remove(item.id) else assignments[item.id] = value
            controls.values.forEach { it.removeAttribute("aria-invalid") }
            feedback.clear()
        })
        controls[item.id] = select
        label.appendChild(select)
        return label
    }

    private fun check() {
        val result = checker.check(assignments)
        val messages = model.items.mapNotNull { item ->
            val message = when (item.id) {
                in result.missingItemIds -> text.choose
                in result.incorrectItemIds -> text.incorrect
                else -> null
            }
            controls.getValue(item.id).setAttribute("aria-invalid", (message != null).toString())
            message?.let { "${item.label}: $it" }
        } + result.extraItemIds.map { "$it: ${text.extra}" }
        feedback.show(result.earnedPoints, result.maxPoints, result.isCorrect, messages)
    }

    override fun unmount() { root.replaceChildren() }
}
