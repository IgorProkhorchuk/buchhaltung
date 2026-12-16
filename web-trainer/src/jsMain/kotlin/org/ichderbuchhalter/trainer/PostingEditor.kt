package org.ichderbuchhalter.trainer

internal class PostingEditor(
    private val root: dynamic,
    private val model: EditorModel,
    private val draft: PostingDraft,
    private val help: ExerciseHelpView,
) : ExerciseEditor {
    private val copy = postingCheckText(model.language)
    private val submission = PostingSubmission(model)
    private val feedback = ExerciseFeedbackView(copy.points, copy.correct, help, model.language)
    private val inputs = element("div")
    private val fields = PostingFields(inputs, model, draft) { feedback.clear() }

    init {
        root.replaceChildren(inputs, button(copy.check, "posting-check") { check() }, feedback.root)
    }

    override fun unmount() {
        fields.close()
        root.replaceChildren()
    }

    private fun check() {
        feedback.clear()
        val checked = submission.check(draft)
        fields.markInvalid(checked.invalidRows)
        val result = checked.result
        feedback.show(result.earnedPoints, result.maxPoints, result.isCorrect,
            result.feedbackCodes.map { help.message(it, copy.feedback.getValue(it)) })
    }
}
