package org.ichderbuchhalter.trainer

/** Binds the overall result to the exercise's shared help and mastery state. */
internal class ExerciseFeedbackView(
    points: String, correct: String, private val help: ExerciseHelpView,
    language: String,
) {
    private val result = ExerciseResultView(points, correct, language)
    val root: dynamic get() = result.root

    fun clear() {
        result.clear()
        help.edited()
    }

    fun show(earned: Int, maximum: Int, isCorrect: Boolean, feedback: List<String>) {
        result.show(earned, maximum, isCorrect, feedback)
        help.checked(isCorrect)
    }
}
