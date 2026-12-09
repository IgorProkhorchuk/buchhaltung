package org.ichderbuchhalter.trainer

/** Lives with the guest draft, independently of DOM components and the numeric score. */
internal class ExerciseHelpState {
    val usedHintIds = mutableSetOf<String>()
    var solutionRevealed = false
    var hasChecked = false
    var lastCorrect: Boolean? = null
    var lastAssisted = false

    fun checked(correct: Boolean) {
        hasChecked = true
        lastCorrect = correct
        lastAssisted = usedHintIds.isNotEmpty() || solutionRevealed
    }
}
