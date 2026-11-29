package org.ichderbuchhalter.trainer

internal data class DraftKey(val track: String, val exercise: String, val version: String)
internal data class PostingRow(var account: String = "", var amount: String = "")
internal class PostingDraft {
    val debit = mutableListOf(PostingRow())
    val credit = mutableListOf(PostingRow())
}

internal data class EditorAccount(val code: String?, val name: String)
internal data class EditorModel(
    val key: DraftKey,
    val language: String,
    val accounts: List<EditorAccount>,
) {
    companion object {
        fun from(data: dynamic): EditorModel {
            val language = data.language as String
            val plan = data.plan_id as String
            val accounts = data.accounts.accounts
            return EditorModel(
                DraftKey(data.track_id as String, data.exercise.id as String,
                    (data.exercise.revision as String?) ?: data.exercise.version.toString()),
                language,
                (0 until (accounts.length as Int)).map {
                    val account = accounts[it]
                    EditorAccount(account.codes[plan] as String?, account.names[language] as String)
                },
            )
        }
    }
}
