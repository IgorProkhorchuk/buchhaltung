package org.ichderbuchhalter.core.linkedposting

import com.ionspin.kotlin.bignum.decimal.BigDecimal

/** Exact whole-block assignment when a step's score depends on earlier assignments. */
internal class DependentStepAssignment(
    private val steps: List<LinkedPostingStep>,
    private val blocks: List<LinkedPostingAnswerStep>,
) {
    private val used = BooleanArray(blocks.size)
    private val current = mutableListOf<CheckedLinkedStep>()
    private val amounts = mutableMapOf<String, List<BigDecimal?>>()
    private val remaining = IntArray(steps.size + 1).also { bounds ->
        for (index in steps.indices.reversed()) {
            bounds[index] = bounds[index + 1] + steps[index].posting.references.first().size * 2
        }
    }
    private var best = emptyList<CheckedLinkedStep>()
    private var bestScore = -1

    fun solve(): List<CheckedLinkedStep> {
        search(0, 0)
        return best
    }

    private fun search(index: Int, score: Int) {
        if (score + remaining[index] <= bestScore) return
        if (index == steps.size) {
            bestScore = score
            best = current.toList()
            return
        }
        // Reference order, then answer order, then missing: tied best assignments stay deterministic.
        blocks.indices.filterNot { used[it] }.forEach { candidate ->
            used[candidate] = true
            visit(index, score, blocks[candidate])
            used[candidate] = false
        }
        visit(index, score, null)
    }

    private fun visit(index: Int, score: Int, block: LinkedPostingAnswerStep?) {
        val step = steps[index]
        val checked = LinkedPostingStepChecker.check(step, block, amounts, followThrough = true)
        current.add(checked)
        amounts[step.id] = checked.matchedAmounts
        search(index + 1, score + checked.result.posting.earnedPoints)
        amounts.remove(step.id)
        current.removeAt(current.lastIndex)
    }
}
