package org.ichderbuchhalter.trainer

import org.ichderbuchhalter.core.classification.ClassificationChecker

internal class ClassificationEditor(
    private val root: dynamic,
    private val model: ClassificationModel,
    private val assignments: MutableMap<String, String>,
    private val help: ExerciseHelpView,
) : ExerciseEditor {
    private val copy = choiceText(model.language)
    private val text = classificationText(model.language)
    private val feedback = ExerciseFeedbackView(copy.points, copy.correct, help, model.language)
    private val fields = AssignmentFields(model.items, model.categories, assignments, text.choose,
        "classification-item") { feedback.clear() }
    private val checker = ClassificationChecker(model.reference)

    init {
        root.replaceChildren()
        root.className = "classification-editor"
        root.appendChild(fields.root)
        root.appendChild(button(copy.check, "posting-check") { check() })
        root.appendChild(feedback.root)
    }

    private fun check() {
        val result = checker.check(assignments)
        fields.markInvalid(result.missingItemIds + result.incorrectItemIds)
        val messages = model.items.mapNotNull { item ->
            val message = when (item.id) {
                in result.missingItemIds -> help.message("incomplete", text.choose)
                in result.incorrectItemIds -> help.message("misclassified", text.incorrect)
                else -> null
            }
            message?.let { "${item.label}: $it" }
        } + result.extraItemIds.map { "$it: ${help.message("incorrect", text.extra)}" }
        feedback.show(result.earnedPoints, result.maxPoints, result.isCorrect, messages)
    }

    override fun unmount() { root.replaceChildren() }
}
