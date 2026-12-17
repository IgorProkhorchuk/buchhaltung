package org.ichderbuchhalter.core.fullcycle

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import org.ichderbuchhalter.core.posting.*

/** Keeps Type 3 scoring separate from the actual submitted account movements used by the ledger. */
internal class FullCyclePosting(operation: FullCycleOperation, answer: FullCycleOperationAnswer?) {
    private val reference = operation.posting.references[0]
    private val sanitized = answer?.rows.orEmpty().map { row ->
        if (row.amount != null && FullCycleAmounts.read(row.amount) == null) row.copy(amount = null) else row
    }
    private val evaluated = PostingChecker.evaluate(operation.posting, sanitized)
    private val prepared = PreparedPosting.from(sanitized, operation.posting.duplicatePolicy)
    private val unavailable = unavailableCells(operation)
    private val source = FullCycleSource(FullCycleStage.OPERATION, operation.id)
    val result = FullCycleOperationResult(operation.id, evaluated.result.copy(
        feedbackCodes = evaluated.result.feedbackCodes +
            if (sanitized != answer?.rows.orEmpty()) setOf("invalid_amount") else emptySet(),
    ))

    fun turnover(id: String, side: PostingSide): CycleAmount {
        if (id to side in unavailable) return CycleAmount(null)
        val actual = prepared.rows.filter { it.accountId == id && it.side == side }
            .fold(BigDecimal.ZERO) { total, row -> total + checkNotNull(row.amount) }
        val canonical = reference.filter { it.accountId == id && it.side == side }
            .fold(BigDecimal.ZERO) { total, row -> total + BigDecimal.parseString(checkNotNull(row.amount)) }
        return CycleAmount(actual, if (actual.compareTo(canonical) == 0) emptySet() else setOf(source))
    }

    private fun unavailableCells(operation: FullCycleOperation): Set<Pair<String?, PostingSide>> = buildSet {
        val selected = operation.posting.references[evaluated.result.selectedReferenceIndex]
        selected.forEachIndexed { index, row ->
            if (evaluated.matchedAmounts[index] == null) add(row.accountId to row.side)
        }
        prepared.rows.forEach { row ->
            if (row.amount == null) add(row.accountId to row.side)
            if (row.accountId !in operation.posting.allowedAccountIds) {
                addAll(selected.map { it.accountId to it.side })
            }
        }
    }
}
