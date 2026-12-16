package org.ichderbuchhalter.trainer

import org.ichderbuchhalter.core.money.MoneyInput
import org.ichderbuchhalter.core.money.MoneyInputResult
import org.ichderbuchhalter.core.posting.PostingChecker
import org.ichderbuchhalter.core.posting.PostingResult
import org.ichderbuchhalter.core.posting.PostingRow as CorePostingRow
import org.ichderbuchhalter.core.posting.PostingSide

internal data class CheckedPosting(val result: PostingResult, val invalidRows: List<PostingRow>)
internal data class PostingInput(
    val rows: List<CorePostingRow>,
    val invalidRows: List<PostingRow>,
    val feedbackCodes: Set<String>,
)

/** Adapts the raw draft to the core without changing the learner's input. */
internal class PostingSubmission(private val model: EditorModel) {
    private val accountIds = model.accounts.mapNotNull { account -> account.code?.let { it to account.id } }.toMap()

    fun check(draft: PostingDraft): CheckedPosting {
        val input = prepare(draft)
        val result = PostingChecker.check(model.specification, input.rows)
        return CheckedPosting(result.copy(feedbackCodes = result.feedbackCodes + input.feedbackCodes), input.invalidRows)
    }

    fun prepare(draft: PostingDraft): PostingInput {
        val invalidRows = mutableListOf<PostingRow>()
        val codes = mutableSetOf<String>()
        val rows = draft.debit.map { row(it, PostingSide.DEBIT, invalidRows, codes) } +
            draft.credit.map { row(it, PostingSide.CREDIT, invalidRows, codes) }
        return PostingInput(rows, invalidRows, codes)
    }

    private fun row(
        value: PostingRow,
        side: PostingSide,
        invalidRows: MutableList<PostingRow>,
        codes: MutableSet<String>,
    ): CorePostingRow {
        val amount = when (val parsed = MoneyInput.parse(value.amount, model.currency)) {
            is MoneyInputResult.Complete -> parsed.canonical
            MoneyInputResult.Incomplete -> {
                if (value.account.isNotBlank() || value.amount.isNotBlank()) codes += "incomplete"
                null
            }
            MoneyInputResult.Invalid -> {
                invalidRows += value
                codes += "invalid_amount"
                null
            }
        }
        val code = value.account.trim().takeIf { it.isNotEmpty() }
        // ':' is excluded from canonical account IDs, so unknown numbers can never match an ID.
        val accountId = code?.let { accountIds[it] ?: "unknown:$it" }
        return CorePostingRow(accountId, side, amount)
    }
}
