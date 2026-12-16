package org.ichderbuchhalter.content

import kotlinx.serialization.json.*
import java.math.BigDecimal

/** Reconstructs the author's primary ledger exactly, without evaluating learner answers. */
internal class FullCycleLedgerValidation(private val accounts: AccountCatalogue) {
    fun validate(opening: JsonArray, operations: JsonArray, closing: JsonArray, balance: JsonArray, mustClose: List<String>) {
        val initial = byAccount(opening)
        require(initial.values.sumOf(::signed).signum() == 0) { "opening: дебет і кредит не збігаються" }
        val rows = operations.flatMap { operation ->
            operation.jsonObject.getValue("posting").jsonObject.getValue("references").jsonArray[0]
                .jsonObject.getValue("rows").jsonArray.map { it.jsonObject }
        }.groupBy { it.getValue("account_id").jsonPrimitive.content }
        val ids = initial.keys + rows.keys
        val closingById = byAccount(closing)
        val finalById = byAccount(balance)
        require(closingById.keys == ids) { "closing_reference: потрібні всі й лише рахунки початкових залишків та операцій" }
        require(finalById.keys == ids) { "balance_reference: потрібні всі й лише рахунки закриття" }
        ids.forEach { id ->
            validateAccount(id, initial[id], rows[id].orEmpty(), closingById.getValue(id), finalById.getValue(id))
        }
        mustClose.forEach { id ->
            require(id in closingById) { "must_close_account_ids: рахунок $id не використано в задачі" }
            require(decimal(closingById.getValue(id).getValue("balance").jsonObject, "amount").signum() == 0) {
                "must_close_account_ids: рахунок $id має бути закритий"
            }
        }
    }

    private fun validateAccount(id: String, opening: JsonObject?, rows: List<JsonObject>, closing: JsonObject, final: JsonObject) {
        val debit = turnover(rows, "debit")
        val credit = turnover(rows, "credit")
        require(decimal(closing, "debit_turnover").compareTo(debit) == 0 &&
            decimal(closing, "credit_turnover").compareTo(credit) == 0) {
            "closing_reference: обороти $id не відповідають операціям (без початкового залишку)"
        }
        val net = (opening?.let(::signed) ?: BigDecimal.ZERO) + debit - credit
        val side = when (net.signum()) {
            1 -> "debit"
            -1 -> "credit"
            else -> accounts.normalSide(id)
        }
        require(matches(closing.getValue("balance").jsonObject, side, net.abs())) {
            "closing_reference: залишок $id не відповідає відкриттю та оборотам"
        }
        require(matches(final, side, net.abs())) { "balance_reference: залишок $id не відповідає закриттю" }
    }

    private fun byAccount(rows: JsonArray): Map<String, JsonObject> = rows.map { it.jsonObject }
        .associateBy { it.getValue("account_id").jsonPrimitive.content }

    private fun signed(row: JsonObject): BigDecimal = decimal(row, "amount").let {
        if (row.getValue("side").jsonPrimitive.content == "debit") it else -it
    }

    private fun turnover(rows: List<JsonObject>, side: String): BigDecimal =
        rows.filter { it.getValue("side").jsonPrimitive.content == side }.sumOf { decimal(it, "amount") }

    private fun matches(row: JsonObject, side: String, amount: BigDecimal): Boolean =
        row.getValue("side").jsonPrimitive.content == side && decimal(row, "amount").compareTo(amount) == 0

    private fun decimal(row: JsonObject, key: String): BigDecimal = BigDecimal(row.getValue(key).jsonPrimitive.content)
}
