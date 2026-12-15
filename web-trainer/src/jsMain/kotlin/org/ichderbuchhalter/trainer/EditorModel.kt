package org.ichderbuchhalter.trainer

import org.ichderbuchhalter.core.posting.PostingSpecification

internal data class DraftKey(val track: String, val exercise: String, val version: String) {
    companion object {
        fun from(data: dynamic) = DraftKey(data.track_id as String, data.exercise.id as String,
            (data.exercise.revision as String?) ?: data.exercise.version.toString())
    }
}
internal data class PostingRow(var account: String = "", var amount: String = "")
internal class PostingDraft {
    val debit = mutableListOf(PostingRow())
    val credit = mutableListOf(PostingRow())
}

internal data class EditorAccount(val id: String, val code: String?, val name: String)
internal data class EditorModel(
    val key: DraftKey,
    val language: String,
    val accounts: List<EditorAccount>,
    val currency: String,
    val specification: PostingSpecification,
) {
    companion object {
        fun from(
            data: dynamic,
            specification: PostingSpecification = PostingDefinition.from(data.exercise.specification),
        ): EditorModel {
            val language = data.language as String
            val plan = data.plan_id as String
            val accounts = data.accounts.accounts
            return EditorModel(
                DraftKey.from(data),
                language,
                (0 until (accounts.length as Int)).map {
                    val account = accounts[it]
                    EditorAccount(account.id as String, account.codes[plan] as String?, account.names[language] as String)
                },
                when (data.track_id as String) {
                    "DE" -> "EUR"
                    "UA" -> "UAH"
                    else -> error("Unknown accounting track")
                },
                specification,
            )
        }
    }
}
