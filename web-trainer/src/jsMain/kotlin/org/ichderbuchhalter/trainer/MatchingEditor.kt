package org.ichderbuchhalter.trainer

import org.ichderbuchhalter.core.matching.MatchingChecker

internal class MatchingEditor(
    private val root: dynamic,
    private val model: MatchingModel,
    private val assignments: MutableMap<String, String>,
    private val help: ExerciseHelpView,
) : ExerciseEditor {
    private val copy = choiceText(model.language)
    private val text = matchingText(model.language)
    private val feedback = ExerciseFeedbackView(copy.points, copy.correct, help, model.language)
    private val checker = MatchingChecker(model.reference, model.reuseRight)
    private val fields = AssignmentFields(model.left, model.right, assignments, text.choose,
        "matching-item") { feedback.clear() }

    init {
        root.replaceChildren()
        root.className = "matching-editor"
        root.appendChild(fields.root)
        root.appendChild(button(copy.check, "posting-check") { check() })
        root.appendChild(feedback.root)
    }

    private fun check() {
        val result = checker.check(assignments)
        val reusedItems = assignments.filterValues { it in result.reusedRightIds }.keys
        fields.markInvalid(result.missingItemIds + result.incorrectItemIds + reusedItems)
        val messages = model.left.mapNotNull { item ->
            val message = when (item.id) {
                in result.missingItemIds -> help.message("incomplete", text.choose)
                in result.incorrectItemIds -> help.message("incorrect", text.incorrect)
                else -> null
            }
            message?.let { "${item.label}: $it" }
        } + result.extraItemIds.map { "$it: ${help.message("incorrect", text.extra)}" } +
            result.reusedRightIds.map { id -> "${model.right.first { it.id == id }.label}: ${help.message("incorrect", text.reused)}" }
        feedback.show(result.earnedPoints, result.maxPoints, result.isCorrect, messages)
    }

    override fun unmount() { root.replaceChildren() }
}
