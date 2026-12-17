package org.ichderbuchhalter.trainer

import org.ichderbuchhalter.core.fullcycle.*
import org.ichderbuchhalter.core.posting.PostingRow as CoreRow
import org.ichderbuchhalter.core.posting.PostingSide

internal class CycleMoney(var raw: String = "")
internal class CycleBalanceDraft(var side: PostingSide) { val amount = CycleMoney() }
internal class CycleClosingDraft(side: PostingSide) {
    val debit = CycleMoney()
    val credit = CycleMoney()
    val balance = CycleBalanceDraft(side)
}
internal class FullCycleDraft {
    val opening = mutableMapOf<String, CycleBalanceDraft>()
    val operations = mutableMapOf<String, PostingDraft>()
    val closing = mutableMapOf<String, CycleClosingDraft>()
    val balance = mutableMapOf<String, CycleBalanceDraft>()
}

internal data class CycleEditorOperation(val id: String, val prompt: String, val model: EditorModel)
internal data class FullCycleModel(
    val base: EditorModel,
    val specification: FullCycleSpecification,
    val operations: List<CycleEditorOperation>,
) {
    fun account(id: String): EditorAccount = base.accounts.single { it.id == id }
    fun accountLabel(id: String): String = account(id).let { listOfNotNull(it.code, it.name).joinToString(" ") }

    companion object {
        fun from(data: dynamic): FullCycleModel {
            val source = data.exercise.specification
            val operations = (0 until (source.operations.length as Int)).map {
                val operation = source.operations[it]
                CycleEditorOperation(operation.id as String, operation.prompt[data.language] as String,
                    EditorModel.from(data, PostingDefinition.from(operation.posting)))
            }
            val accounts = data.accounts.accounts
            val sides = (0 until (accounts.length as Int)).associate {
                (accounts[it].id as String) to side(accounts[it].normal_side as String)
            }
            val closing = (0 until (source.closing_reference.length as Int)).map {
                val closingRow = source.closing_reference[it]
                FullCycleAccountClosing(closingRow.account_id as String, closingRow.debit_turnover as String,
                    closingRow.credit_turnover as String, row(closingRow.balance))
            }
            val required = source.must_close_account_ids
            return FullCycleModel(operations.first().model,
                FullCycleSpecification(rows(source.opening), operations.map { FullCycleOperation(it.id, it.model.specification) },
                    closing, rows(source.balance_reference), sides,
                    if (required == null) emptySet() else (0 until (required.length as Int)).map { required[it] as String }.toSet()),
                operations)
        }

        private fun rows(data: dynamic): List<CoreRow> = (0 until (data.length as Int)).map { row(data[it]) }
        private fun row(data: dynamic) = CoreRow(data.account_id as String, side(data.side as String), data.amount as String)
        private fun side(value: String): PostingSide = when (value) {
            "debit" -> PostingSide.DEBIT
            "credit" -> PostingSide.CREDIT
            else -> error("Unknown posting side")
        }
    }
}
