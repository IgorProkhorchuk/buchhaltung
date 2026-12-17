package org.ichderbuchhalter.trainer

import org.ichderbuchhalter.core.calculation.CalculationFieldResult

/** Turns core diagnostics and root identities into localized, author-overridable explanations. */
internal class CalculationFeedback(private val model: CalculationModel, private val help: ExerciseHelpView) {
    private val copy = calculationText(model.language)
    private val common = postingCheckText(model.language)
    private val messages = common.feedback + copy.feedback

    fun field(result: CalculationFieldResult): String {
        val source = result.followThroughSources.joinToString(", ") { model.labels.getValue(it) }
        return (listOf("${common.points}: ${result.earnedPoints} / 1.") + explain(result.feedbackCodes) +
            if (source.isEmpty()) emptyList() else listOf("${copy.source}: $source.")).joinToString(" ")
    }

    fun summary(checked: CheckedCalculation): List<String> {
        val posting = checked.result.posting
        val details = if (posting == null) emptyList() else listOf(
            "${copy.posting} — ${common.points}: ${posting.earnedPoints} / ${posting.maxPoints}.",
        ) + explain(posting.feedbackCodes)
        return explain(checked.result.feedbackCodes) + details
    }

    private fun explain(codes: Set<String>): List<String> = codes.map { help.message(it, messages.getValue(it)) }
}
