package org.ichderbuchhalter.trainer

/** Displays a result without changing exercise-wide help or mastery state. */
internal class ExerciseResultView(
    private val points: String, private val correct: String,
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
    }

    fun show(earned: Int, maximum: Int, isCorrect: Boolean, feedback: List<String>) {
        clear()
        root.appendChild(element("p", "${points}: $earned / $maximum", "posting-score"))
        if (isCorrect) {
            root.appendChild(element("p", correct))
        } else {
            root.appendChild(element("p", incorrect))
        }
        if (feedback.isNotEmpty()) {
            val messages = element("ul")
            feedback.forEach { messages.appendChild(element("li", it)) }
            root.appendChild(messages)
        }
    }
}
