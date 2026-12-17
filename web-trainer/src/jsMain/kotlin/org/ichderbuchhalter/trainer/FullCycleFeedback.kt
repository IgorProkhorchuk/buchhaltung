package org.ichderbuchhalter.trainer

import org.ichderbuchhalter.core.fullcycle.*

internal data class CycleStageResult(val earned: Int, val maximum: Int, val correct: Boolean, val messages: List<String>)

/** Localized presentation of the core's scores and provenance; no account arithmetic is performed here. */
internal class FullCycleFeedback(private val model: FullCycleModel, private val help: ExerciseHelpView) {
    private val copy = fullCycleText(model.base.language)
    private val common = trainerText(model.base.language)
    private val posting = postingCheckText(model.base.language)
    private val messages = posting.feedback + copy.feedback

    fun stages(checked: CheckedFullCycle): List<CycleStageResult> {
        val result = checked.result
        val codes = listOf("opening", "operation", "closing", "balance").mapIndexed { index, key ->
            checked.stageCodes[index] + result.feedbackCodes.filter { it.endsWith("_$key") } +
                if (index == 2 && "account_not_closed" in result.feedbackCodes) setOf("account_not_closed") else emptySet()
        }
        return listOf(
            balances(result.openingResults, codes[0]),
            operations(checked, codes[1]),
            closing(result.closingResults, codes[2]),
            balances(result.balanceResults, codes[3]),
        )
    }

    fun summary(checked: CheckedFullCycle): List<String> = explain(checked.result.feedbackCodes)

    private fun balances(rows: List<FullCycleBalanceResult>, codes: Set<String>): CycleStageResult = stage(
        rows.map { it.score }, rows.map { detail(it.accountId, common.amount, it.score) }, codes,
    )

    private fun closing(rows: List<FullCycleClosingResult>, codes: Set<String>): CycleStageResult {
        val components = rows.flatMap { listOf(it.debitTurnover, it.creditTurnover, it.balance) }
        val details = rows.flatMap { row -> listOf(detail(row.accountId, copy.debitTurnover, row.debitTurnover),
            detail(row.accountId, copy.creditTurnover, row.creditTurnover), detail(row.accountId, copy.balance, row.balance)) }
        return stage(components, details, codes)
    }

    private fun operations(checked: CheckedFullCycle, codes: Set<String>): CycleStageResult {
        val rows = checked.result.operationResults
        val details = rows.map { row ->
            val label = model.operations.single { it.id == row.id }.prompt
            val feedback = row.posting.feedbackCodes + checked.postingInputs.getValue(row.id).feedbackCodes
            "$label — ${posting.points}: ${row.posting.earnedPoints} / ${row.posting.maxPoints}. ${explain(feedback).joinToString(" ")}".trim()
        }
        return CycleStageResult(rows.sumOf { it.posting.earnedPoints }, rows.sumOf { it.posting.maxPoints },
            codes.isEmpty() && rows.all { it.posting.isCorrect }, details + explain(codes))
    }

    private fun stage(scores: List<FullCycleComponentResult>, details: List<String>, codes: Set<String>): CycleStageResult =
        CycleStageResult(scores.sumOf { it.earnedPoints }, scores.size,
            codes.isEmpty() && scores.all { it.earnedPoints == 1 && (it.feedbackCodes - "follow_through").isEmpty() },
            details + explain(codes))

    private fun detail(id: String, field: String, score: FullCycleComponentResult): String {
        val provenance = score.followThroughSources.joinToString("; ") { source ->
            val stage = when (source.stage) {
                FullCycleStage.OPENING -> copy.stages[0]
                FullCycleStage.OPERATION -> copy.stages[1]
                FullCycleStage.CLOSING -> copy.stages[2]
            }
            val label = if (source.stage == FullCycleStage.OPERATION) model.operations.single { it.id == source.id }.prompt
                else model.accountLabel(source.id)
            "$stage: $label"
        }
        return listOf("${model.accountLabel(id)} — $field: ${score.earnedPoints} / 1.",
            explain(score.feedbackCodes).joinToString(" "),
            if (provenance.isEmpty()) "" else "${copy.source}: $provenance.").filter { it.isNotEmpty() }.joinToString(" ")
    }

    private fun explain(codes: Set<String>): List<String> = codes.map { help.message(it, messages.getValue(it)) }
}
