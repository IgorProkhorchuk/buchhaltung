package org.ichderbuchhalter.content

import kotlinx.serialization.json.*
import java.math.BigDecimal

/** Validates posting authoring and produces the shared contract consumed by the trainer. */
internal class PostingSpecificationData(private val accounts: AccountCatalogue) {
    fun from(data: Map<String, Any?>): JsonObject = buildJsonObject {
        put("allowed_account_ids", JsonArray(accounts.accountIds.map(::JsonPrimitive)))
        put("duplicate_policy", duplicatePolicy(data))
        put("references", references(data))
        if ("допуск" in data) put("numeric_policy", numericPolicy(data))
        putJsonObject("scoring") {
            put("policy", "posting_components")
            put("account_points", 1)
            put("amount_points", 1)
        }
    }

    private fun duplicatePolicy(data: Map<String, Any?>): String {
        if ("дублікати" !in data) return "reject"
        val policy = data.text("дублікати")
        require(policy in setOf("reject", "aggregate")) { "дублікати: потрібне reject або aggregate" }
        return policy
    }

    private fun numericPolicy(data: Map<String, Any?>): JsonObject {
        val tolerance = data.text("допуск")
        require(tolerance in setOf("0.00", "0.01")) { "допуск: потрібен рядок \"0.00\" або \"0.01\"" }
        return buildJsonObject {
            put("rounding", "half_up")
            put("scale", 2)
            put("round_at", "final")
            put("tolerance", tolerance)
        }
    }

    private fun references(data: Map<String, Any?>): JsonArray {
        val primary = referenceRows(mapping(data["еталон"]))
        val alternatives = if ("альтернативні_еталони" in data) data.items("альтернативні_еталони") else emptyList()
        val rows = listOf(primary) + alternatives.mapIndexed { index, value ->
            try {
                referenceRows(mapping(value)).also {
                    require(it.size == primary.size) { "Кількість рядків має збігатися з основним еталоном" }
                }
            } catch (error: Exception) {
                throw IllegalArgumentException("альтернативні_еталони[${index + 1}]: ${error.message}", error)
            }
        }
        return JsonArray(rows.map { buildJsonObject { put("rows", it) } })
    }

    private fun referenceRows(reference: Map<String, Any?>): JsonArray {
        val debit = sideRows(reference, "дебет", "debit")
        val credit = sideRows(reference, "кредит", "credit")
        val debitTotal = total(debit)
        val creditTotal = total(credit)
        require(debitTotal.compareTo(creditTotal) == 0) {
            "Суми еталона не збігаються: дебет $debitTotal, кредит $creditTotal"
        }
        return JsonArray(debit + credit)
    }

    private fun sideRows(reference: Map<String, Any?>, key: String, side: String): JsonArray {
        val codes = mutableSetOf<String>()
        val rows = reference.items(key)
        require(rows.isNotEmpty()) { "Еталон «$key» не має рядків" }
        return JsonArray(rows.map { value ->
            val row = mapping(value)
            val code = row.text("рахунок")
            require(code.matches(Regex("[0-9]+"))) { "Номер рахунку має бути цифровим рядком у лапках" }
            require(codes.add(code)) { "Рахунок $code повторюється на стороні $key" }
            accounts.requireCode(code)
            val amount = row.text("сума")
            require(amount.matches(Regex("[0-9]+\\.[0-9]{2}"))) { "Сума має бути рядком на кшталт \"600.00\"" }
            require(BigDecimal(amount) > BigDecimal.ZERO) { "Сума проведення має бути додатною" }
            buildJsonObject {
                put("account_id", accounts.accountId(code))
                put("side", side)
                put("amount", amount)
            }
        })
    }

    private fun total(rows: JsonArray): BigDecimal =
        rows.sumOf { BigDecimal(it.jsonObject.getValue("amount").jsonPrimitive.content) }
}
