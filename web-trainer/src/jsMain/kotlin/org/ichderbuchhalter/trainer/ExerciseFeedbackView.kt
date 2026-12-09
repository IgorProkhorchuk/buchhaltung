package org.ichderbuchhalter.trainer

internal class ExerciseFeedbackView(
    private val points: String, private val correct: String, private val help: ExerciseHelpView,
    language: String,
) {
    val root: dynamic = element("div", css = "posting-result")
    private val incorrect = exerciseIncorrectText(language)

    init {
        root.setAttribute("role", "status")
        root.setAttribute("aria-live", "polite")
        root.setAttribute("aria-atomic", "true")
    }

    fun clear() {
        root.replaceChildren()
        help.edited()
    }

    fun show(earned: Int, maximum: Int, isCorrect: Boolean, feedback: List<String>) {
        clear()
        help.checked(isCorrect)
        root.appendChild(element("p", "${points}: $earned / $maximum", "posting-score"))
        if (isCorrect) {
            root.appendChild(element("p", correct))
        } else {
            root.appendChild(element("p", incorrect))
            val messages = element("ul")
            feedback.forEach { messages.appendChild(element("li", it)) }
            root.appendChild(messages)
        }
    }
}
