package org.ichderbuchhalter.core.linkedposting

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import org.ichderbuchhalter.core.posting.MaximumAssignment
import org.ichderbuchhalter.core.posting.PostingChecker

/** Scores document steps and their submitted dependencies without moving rows between blocks. */
object LinkedPostingChecker {
    fun check(
        specification: LinkedPostingSpecification,
        answer: List<LinkedPostingAnswerStep>,
    ): LinkedPostingResult {
        // A repeated block ID is an error, never a second opportunity to earn points.
        val blocks = answer.distinctBy { it.id }
        val followThrough = specification.followThrough == LinkedPostingFollowThrough.SUBMITTED_DEPENDENCIES
        val checked = if (specification.chronology == StepChronology.UNORDERED &&
            followThrough && specification.steps.any { it.dependencies.isNotEmpty() }) {
            DependentStepAssignment(specification.steps, blocks).solve()
        } else checkAssignedSteps(specification, blocks, followThrough)
        val results = checked.map { it.result }
        val feedback = buildSet {
            if (blocks.size != answer.size) add("duplicate_step")
            if (results.any { it.answerStepId == null }) add("missing_step")
            if (results.count { it.answerStepId != null } < blocks.size) add("extra_step")
        }
        return LinkedPostingResult(
            stepResults = results,
            earnedPoints = results.sumOf { it.posting.earnedPoints },
            maxPoints = results.sumOf { it.posting.maxPoints },
            isCorrect = feedback.isEmpty() && results.all { it.posting.isCorrect },
            feedbackCodes = feedback,
        )
    }

    private fun checkAssignedSteps(
        specification: LinkedPostingSpecification,
        blocks: List<LinkedPostingAnswerStep>,
        followThrough: Boolean,
    ): List<CheckedLinkedStep> {
        val indices = when (specification.chronology) {
            StepChronology.FIXED -> specification.steps.map { step ->
                blocks.indexOfFirst { it.id == step.id }.takeIf { it >= 0 }
            }
            StepChronology.UNORDERED -> unorderedAssignment(specification, blocks)
        }
        val amounts = mutableMapOf<String, List<BigDecimal?>>()
        return specification.steps.mapIndexed { index, step ->
            val block = indices[index]?.let { blocks[it] }
            LinkedPostingStepChecker.check(step, block, amounts, followThrough).also {
                amounts[step.id] = it.matchedAmounts
            }
        }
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
