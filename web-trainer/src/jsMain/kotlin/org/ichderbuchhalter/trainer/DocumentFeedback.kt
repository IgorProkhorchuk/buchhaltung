package org.ichderbuchhalter.trainer

import org.ichderbuchhalter.core.document.DocumentQuestionResult
import org.ichderbuchhalter.core.document.DocumentResult

internal class DocumentFeedback(language: String, private val help: ExerciseHelpView) {
    private val choice = choiceText(language)
    private val common = postingCheckText(language)
    val postingLabel: String = when (language) { "de" -> "Buchungssatz"; "en" -> "Journal entry"; else -> "Проведення" }

    fun question(result: DocumentQuestionResult): String {
        val messages = result.feedbackCodes.map { code ->
            help.message(code, when (code) {
                "incomplete" -> choice.incomplete
                "wrong_answer" -> choice.incorrect
                else -> error("Unknown document question feedback: $code")
            })
        }
        return (listOf("${common.points}: ${result.earnedPoints} / 1.") + messages).joinToString(" ")
    }

    fun summary(result: DocumentResult): List<String> = listOf(
        "$postingLabel — ${common.points}: ${result.posting.earnedPoints} / ${result.posting.maxPoints}.",
    ) + result.posting.feedbackCodes.map { help.message(it, common.feedback.getValue(it)) }
}
