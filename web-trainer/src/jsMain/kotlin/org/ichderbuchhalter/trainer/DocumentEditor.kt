package org.ichderbuchhalter.trainer

internal class DocumentEditor(
    private val root: dynamic,
    private val model: DocumentModel,
    private val draft: DocumentDraft,
    help: ExerciseHelpView,
) : ExerciseEditor {
    private val common = postingCheckText(model.posting.language)
    private val feedback = DocumentFeedback(model.posting.language, help)
    private val summary = ExerciseFeedbackView(common.points, choiceText(model.posting.language).correct, help, model.posting.language)
    private val documentView = TrainingDocumentView(model)
    private val questions = DocumentQuestionFields(model, draft, documentView, feedback) { clear() }
    private val posting: PostingFields

    init {
        root.className = "document-editor"
        root.replaceChildren(documentView.root, questions.root)
        val group = element("fieldset", css = "document-posting")
        group.appendChild(element("legend", feedback.postingLabel))
        val body = element("div")
        group.appendChild(body)
        root.appendChild(group)
        posting = PostingFields(body, model.posting, draft.posting) { clear() }
        root.appendChild(button(common.check, "posting-check") { check() })
        root.appendChild(summary.root)
    }

    private fun clear() {
        questions.clear()
        posting.clearInvalid()
        summary.clear()
    }

    private fun check() {
        clear()
        val checked = DocumentSubmission(model).check(draft)
        questions.show(checked.result.questionResults)
        posting.markInvalid(checked.postingInput.invalidRows)
        val result = checked.result
        summary.show(result.earnedPoints, result.maxPoints, result.isCorrect, feedback.summary(result))
    }

    override fun unmount() {
        posting.close()
        root.replaceChildren()
    }
}
