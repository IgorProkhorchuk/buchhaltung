package org.ichderbuchhalter.content

import kotlinx.serialization.json.*

internal object MatchingSpecificationData {
    fun from(data: Map<String, Any?>, language: String): JsonObject {
        val left = mapping(data["ліві"])
        val right = mapping(data["праві"])
        require(left.isNotEmpty() && right.isNotEmpty()) { "Потрібні ліві та праві елементи зіставлення" }
        val reuseRight = when (data["повторювати_праві"]) {
            true, "так" -> true
            false, "ні" -> false
            else -> error("Позначте «повторювати_праві» як так або ні")
        }
        val reference = mapping(data["еталон"])
        require(reference.keys == left.keys) { "Еталон має містити кожен лівий елемент рівно один раз" }
        require(reference.values.all { it in right.keys }) { "Еталон містить невідомий правий елемент" }
        require(reuseRight || reference.values.distinct().size == reference.size) {
            "Еталон повторює правий елемент попри заборону повторів"
        }
        return buildJsonObject {
            put("mode", "matching")
            put("reuse_right", reuseRight)
            put("left", options(left, language))
            put("right", options(right, language))
            putJsonObject("reference") { left.keys.forEach { put(it, reference.text(it)) } }
            putJsonObject("scoring") { put("policy", "per_item"); put("points", 1) }
        }
    }

    private fun options(values: Map<String, Any?>, language: String): JsonArray = buildJsonArray {
        values.keys.forEach { id ->
            require(id.matches(Regex("[A-Za-z0-9]+(?:-[A-Za-z0-9]+)*"))) { "Некоректний ID елемента: $id" }
            addJsonObject {
                put("id", id)
                putJsonObject("label") { put(language, values.text(id)) }
            }
        }
    }
}
