package org.ichderbuchhalter.trainer

import org.ichderbuchhalter.core.posting.DuplicatePolicy
import org.ichderbuchhalter.core.posting.PostingRow as CorePostingRow
import org.ichderbuchhalter.core.posting.PostingSide
import org.ichderbuchhalter.core.posting.PostingSpecification

/** Decodes the posting payload supplied by the content generator. */
internal object PostingDefinition {
    fun from(data: dynamic): PostingSpecification = PostingSpecification(
        allowedAccountIds = (0 until (data.allowed_account_ids.length as Int)).map {
            data.allowed_account_ids[it] as String
        }.toSet(),
        references = (0 until (data.references.length as Int)).map { reference ->
            val rows = data.references[reference].rows
            (0 until (rows.length as Int)).map { index ->
                val row = rows[index]
                CorePostingRow(row.account_id as String, side(row.side as String), row.amount as String)
            }
        },
        duplicatePolicy = when (data.duplicate_policy as String) {
            "reject" -> DuplicatePolicy.REJECT
            "aggregate" -> DuplicatePolicy.AGGREGATE
            else -> error("Unknown duplicate policy")
        },
        tolerance = (data.numeric_policy?.tolerance as String?) ?: "0.00",
    )

    private fun side(value: String): PostingSide = when (value) {
        "debit" -> PostingSide.DEBIT
        "credit" -> PostingSide.CREDIT
        else -> error("Unknown posting side")
    }
}
