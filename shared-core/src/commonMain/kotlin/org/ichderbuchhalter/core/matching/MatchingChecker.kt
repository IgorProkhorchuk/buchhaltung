package org.ichderbuchhalter.core.matching

import org.ichderbuchhalter.core.classification.ClassificationChecker
import org.ichderbuchhalter.core.classification.ClassificationResult

/** Matching shares per-item scoring with classification and adds the explicit right-reuse policy. */
class MatchingChecker(reference: Map<String, String>, private val reuseRight: Boolean) {
    private val assignments = ClassificationChecker(reference)

    fun check(answer: Map<String, String>): MatchingResult {
        val reused = if (reuseRight) emptySet() else
            answer.values.groupingBy { it }.eachCount().filterValues { it > 1 }.keys
        return MatchingResult(assignments.check(answer), reused)
    }
}

data class MatchingResult(private val assignments: ClassificationResult, val reusedRightIds: Set<String>) {
    val earnedPoints: Int get() = assignments.earnedPoints
    val maxPoints: Int get() = assignments.maxPoints
    val incorrectItemIds: Set<String> get() = assignments.incorrectItemIds
    val missingItemIds: Set<String> get() = assignments.missingItemIds
    val extraItemIds: Set<String> get() = assignments.extraItemIds
    val isCorrect: Boolean get() = assignments.isCorrect && reusedRightIds.isEmpty()
}
