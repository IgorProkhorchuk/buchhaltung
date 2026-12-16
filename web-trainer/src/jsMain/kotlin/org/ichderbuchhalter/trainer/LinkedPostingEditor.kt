package org.ichderbuchhalter.trainer

internal class LinkedPostingEditor(
    private val root: dynamic,
    private val model: LinkedPostingModel,
    private val draft: LinkedPostingDraft,
    private val help: ExerciseHelpView,
) : ExerciseEditor {
    private val copy = linkedPostingText(model.language)
    private val postingCopy = postingCheckText(model.language)
    private val feedbackText = postingCopy.feedback + copy.feedback
    private val submission = LinkedPostingSubmission(model)
    private val summary = ExerciseFeedbackView(postingCopy.points, copy.correct, help, model.language)
    private val views = model.steps.mapIndexed { index, step -> stepView(index, step) }

    init {
        root.className = "linked-posting-editor"
        root.replaceChildren()
        views.forEach { root.appendChild(it.root) }
        root.appendChild(button(postingCopy.check, "posting-check") { check() })
        root.appendChild(summary.root)
    }

    private fun stepView(index: Int, step: LinkedPostingEditorStep): StepView {
        val group = element("fieldset", css = "linked-posting-step")
        group.appendChild(element("legend", "${copy.step} ${index + 1}"))
        val inputs = element("div")
        group.appendChild(inputs)
        val fields = PostingFields(inputs, step.model, draft.steps.getOrPut(step.id) { PostingDraft() }) { clear() }
        val result = ExerciseResultView(postingCopy.points, postingCopy.correct, model.language)
        group.appendChild(result.root)
        return StepView(step.id, group, fields, result)
    }

    private fun clear() {
        views.forEach {
            it.fields.clearInvalid()
            it.result.clear()
        }
        summary.clear()
    }

    private fun check() {
        clear()
        val checked = submission.check(draft)
        val byAnswer = checked.result.stepResults.filter { it.answerStepId != null }.associateBy { it.answerStepId }
        val missing = checked.result.stepResults.filter { it.answerStepId == null }.iterator()
        views.forEach { view ->
            val step = byAnswer[view.id] ?: missing.next()
            view.fields.markInvalid(checked.inputs.getValue(view.id).invalidRows)
            view.result.show(step.posting.earnedPoints, step.posting.maxPoints, step.posting.isCorrect,
                messages(step.posting.feedbackCodes + step.feedbackCodes))
        }
        val result = checked.result
        summary.show(result.earnedPoints, result.maxPoints, result.isCorrect, messages(result.feedbackCodes))
    }

    private fun messages(codes: Set<String>): List<String> =
        codes.map { help.message(it, feedbackText.getValue(it)) }

    override fun unmount() {
        views.forEach { it.fields.close() }
        root.replaceChildren()
    }

    private data class StepView(
        val id: String,
        val root: dynamic,
        val fields: PostingFields,
        val result: ExerciseResultView,
    )
}
