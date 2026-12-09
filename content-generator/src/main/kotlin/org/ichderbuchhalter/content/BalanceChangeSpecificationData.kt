package org.ichderbuchhalter.content

import kotlinx.serialization.json.*

internal object BalanceChangeSpecificationData {
    private val knownTypes = setOf("asset_exchange", "liability_exchange", "increase_both", "decrease_both")

    fun from(data: Map<String, Any?>): JsonObject {
        val types = data.items("типи_змін").map {
            require(it is String && it in knownTypes) { "Невідомий тип зміни балансу: $it" }
            it
        }
        require(types.isNotEmpty() && types.distinct().size == types.size) { "Потрібні унікальні типи зміни балансу" }
        val reference = mapping(data["еталон"])
        val type = reference.text("change_type")
        require(type in types) { "Еталон містить невідомий тип зміни балансу: $type" }
        val delta = if ("delta" in reference) reference.text("delta") else null
        require(delta == null || delta.matches(Regex("-?[0-9]+\\.[0-9]{2}"))) {
            "Зміна підсумку має бути десятковим рядком на кшталт \"-700.00\""
        }
        return buildJsonObject {
            put("change_type_ids", JsonArray(types.map(::JsonPrimitive)))
            put("check_delta", delta != null)
            putJsonObject("reference") {
                put("change_type", type)
                if (delta != null) put("delta", delta)
            }
            putJsonObject("scoring") { put("policy", "per_field"); put("points", 1) }
        }
    }
}
