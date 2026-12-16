package org.ichderbuchhalter.content

import kotlinx.serialization.json.*
import java.math.BigDecimal

/** Reads nonnegative balances and turnovers; balances may be zero, unlike posting amounts. */
internal class FullCycleBalancesData(private val accounts: AccountCatalogue) {
    fun balances(data: Map<String, Any?>, key: String): JsonArray = section(key) {
        val rows = data.items(key)
        require(rows.isNotEmpty()) { "Потрібні залишки рахунків" }
        unique(rows.map { balance(mapping(it)) })
    }

    fun closing(data: Map<String, Any?>): JsonArray = section("closing_reference") {
        unique(data.items("closing_reference").map { value ->
            val row = mapping(value)
            val id = account(row)
            val balance = balance(mapping(row["balance"]))
            require(balance.getValue("account_id").jsonPrimitive.content == id) { "$id: balance містить інший рахунок" }
            buildJsonObject {
                put("account_id", id)
                put("debit_turnover", amount(row, "debit_turnover"))
                put("credit_turnover", amount(row, "credit_turnover"))
                put("balance", balance)
            }
        })
    }

    private fun balance(row: Map<String, Any?>): JsonObject {
        val id = account(row)
        val side = row.text("side")
        require(side in setOf("debit", "credit")) { "$id: side має бути debit або credit" }
        val amount = amount(row, "amount")
        require(BigDecimal(amount).signum() != 0 || side == accounts.normalSide(id)) {
            "$id: нульовий залишок потребує нормальної сторони рахунку"
        }
        return buildJsonObject {
            put("account_id", id)
            put("side", side)
            put("amount", amount)
        }
    }

    private fun account(row: Map<String, Any?>): String = row.text("account_id").also { accounts.requireId(it) }

    private fun amount(row: Map<String, Any?>, key: String): String = row.text(key).also {
        require(it.matches(Regex("[0-9]+\\.[0-9]{2}"))) { "$key: потрібна невід’ємна сума рядком із двома знаками після крапки" }
    }

    private fun unique(rows: List<JsonObject>): JsonArray {
        val ids = mutableSetOf<String>()
        rows.forEach {
            val id = it.getValue("account_id").jsonPrimitive.content
            require(ids.add(id)) { "Рахунок $id повторюється" }
        }
        return JsonArray(rows)
    }

    private fun section(key: String, action: () -> JsonArray): JsonArray = try {
        action()
    } catch (error: Exception) {
        throw IllegalArgumentException("$key: ${error.message}", error)
    }
}
