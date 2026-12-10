package org.ichderbuchhalter.trainer

/** One help panel for every editor; it never reads or changes the learner's answer or score. */
internal class ExerciseHelpView(private val model: ExerciseHelpModel, private val state: ExerciseHelpState) {
    val root: dynamic = element("div", css = "exercise-help")
    private val copy = exerciseHelpText(model.language)
    private val mastery: dynamic = element("p", css = "exercise-mastery")
    private val hints: dynamic = element("ol", css = "exercise-hints")
    private val solution: dynamic = element("section", css = "exercise-solution")
    private val hintButton: dynamic = button(copy.hint, "exercise-help-button") {
        model.hints.firstOrNull { it.id !in state.usedHintIds }?.let { state.usedHintIds.add(it.id) }
        renderHints()
    }
    private val solutionButton: dynamic = button(copy.solution, "exercise-help-button") {
        state.solutionRevealed = true
        renderSolution()
    }

    init {
        root.appendChild(mastery)
        if (model.hints.isNotEmpty()) {
            hints.setAttribute("aria-label", copy.hintsTitle)
            hints.setAttribute("aria-live", "polite")
            root.appendChild(hintButton)
            root.appendChild(hints)
        }
        if (model.solution != null) {
            solution.setAttribute("aria-label", copy.solutionTitle)
            solution.appendChild(element("h3", copy.solutionTitle))
            solution.appendChild(element("p", model.solution))
            root.appendChild(solutionButton)
            root.appendChild(solution)
        }
        renderStatus()
        renderHints()
        renderSolution()
    }

    fun message(code: String, fallback: String): String =
        model.feedback[code] ?: model.feedback["incorrect"] ?: fallback

    fun checked(correct: Boolean) {
        state.checked(correct)
        renderStatus()
    }

    fun edited() {
        state.lastCorrect = null
        renderStatus()
    }

    private fun renderStatus() {
        mastery.hidden = state.lastCorrect != true
        mastery.textContent = if (state.lastAssisted) copy.assisted else copy.independent
        solutionButton.disabled = !state.hasChecked || state.solutionRevealed
    }

    private fun renderSolution() {
        solution.hidden = !state.solutionRevealed
        solutionButton.disabled = !state.hasChecked || state.solutionRevealed
    }

    private fun renderHints() {
        hintButton.disabled = model.hints.all { it.id in state.usedHintIds }
        val revealed = model.hints.filter { it.id in state.usedHintIds }
        hints.hidden = revealed.isEmpty()
        hints.replaceChildren()
        revealed.forEach { hints.appendChild(element("li", it.text)) }
    }
}
