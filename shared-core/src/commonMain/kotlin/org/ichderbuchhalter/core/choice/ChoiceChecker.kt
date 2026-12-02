package org.ichderbuchhalter.core.choice

/** A choice is one atomic element: only the complete reference set earns its point. */
class ChoiceChecker(private val reference: Set<String>) {
    init { require(reference.isNotEmpty()) { "A choice must have a correct answer" } }

    fun check(selected: Set<String>): ChoiceResult = ChoiceResult(selected == reference)
}

data class ChoiceResult(val isCorrect: Boolean) {
    val earnedPoints: Int get() = if (isCorrect) 1 else 0
    val maxPoints: Int get() = 1
}
