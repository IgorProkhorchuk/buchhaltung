package org.ichderbuchhalter.core.classification

/** One point per referenced item; extra assignments prevent a fully correct answer. */
class ClassificationChecker(reference: Map<String, String>) {
    private val reference = reference.toMap()

    fun check(assignments: Map<String, String>): ClassificationResult {
        val missing = reference.keys - assignments.keys
        val incorrect = reference.keys.filterTo(mutableSetOf()) {
            it in assignments && assignments[it] != reference.getValue(it)
        }
        return ClassificationResult(
            earnedPoints = reference.size - missing.size - incorrect.size,
            maxPoints = reference.size,
            incorrectItemIds = incorrect,
            missingItemIds = missing,
            extraItemIds = assignments.keys - reference.keys,
        )
    }
}

data class ClassificationResult(
    val earnedPoints: Int,
    val maxPoints: Int,
    val incorrectItemIds: Set<String>,
    val missingItemIds: Set<String>,
    val extraItemIds: Set<String>,
) {
    val isCorrect: Boolean get() =
        incorrectItemIds.isEmpty() && missingItemIds.isEmpty() && extraItemIds.isEmpty()
}
