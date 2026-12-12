package org.ichderbuchhalter.core.linkedposting

import org.ichderbuchhalter.core.posting.MaximumAssignment
import org.ichderbuchhalter.core.posting.PostingChecker

/** Scores independent document steps without moving rows between answer blocks. */
object LinkedPostingChecker {
    fun check(
        specification: LinkedPostingSpecification,
        answer: List<LinkedPostingAnswerStep>,
    ): LinkedPostingResult {
        // A repeated block ID is an error, never a second opportunity to earn points.
        val blocks = answer.distinctBy { it.id }
        val indices = when (specification.chronology) {
            StepChronology.FIXED -> specification.steps.map { step ->
                blocks.indexOfFirst { it.id == step.id }.takeIf { it >= 0 }
            }
            StepChronology.UNORDERED -> unorderedAssignment(specification, blocks)
        }
        val results = specification.steps.mapIndexed { index, step ->
            val block = indices[index]?.let { blocks[it] }
            LinkedPostingStepResult(step.id, block?.id, PostingChecker.check(step.posting, block?.rows.orEmpty()))
        }
        val feedback = buildSet {
            if (blocks.size != answer.size) add("duplicate_step")
            if (indices.any { it == null }) add("missing_step")
            if (indices.filterNotNull().size < blocks.size) add("extra_step")
        }
        return LinkedPostingResult(
            stepResults = results,
            earnedPoints = results.sumOf { it.posting.earnedPoints },
            maxPoints = results.sumOf { it.posting.maxPoints },
            isCorrect = feedback.isEmpty() && results.all { it.posting.isCorrect },
            feedbackCodes = feedback,
        )
    }

    private fun unorderedAssignment(
        specification: LinkedPostingSpecification,
        answer: List<LinkedPostingAnswerStep>,
    ): List<Int?> {
        // Dummy columns preserve missing steps; each real column can be used only once.
        val weights = Array(specification.steps.size) { row ->
            IntArray(answer.size + specification.steps.size) { column ->
                if (column < answer.size) {
                    PostingChecker.check(specification.steps[row].posting, answer[column].rows).earnedPoints
                } else 0
            }
        }
        return MaximumAssignment(weights).solve().map { it.takeIf { column -> column < answer.size } }
    }
}
