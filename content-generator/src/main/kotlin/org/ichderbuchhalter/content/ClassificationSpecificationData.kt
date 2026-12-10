package org.ichderbuchhalter.content

import kotlinx.serialization.json.*

/** Classification authoring currently identifies items through the account catalogue. */
internal object ClassificationSpecificationData {
    fun from(data: Map<String, Any?>, accounts: JsonObject?, language: String): JsonObject {
        val items = data.items("елементи").map {
            require(it is String && it.isNotBlank()) { "Елемент має бути непорожнім ID рахунку" }
            it
        }
        val categories = mapping(data["категорії"])
        val reference = mapping(data["еталон"])
        require(items.isNotEmpty() && items.distinct().size == items.size) { "Потрібні унікальні елементи класифікації" }
        require(categories.isNotEmpty()) { "Потрібні категорії класифікації" }
        require(reference.keys == items.toSet()) { "Еталон має містити кожен елемент рівно один раз" }
        require(reference.values.all { it in categories.keys }) { "Еталон містить невідому категорію" }
        val names = accounts?.getValue("accounts")?.jsonArray.orEmpty().associate {
            val account = it.jsonObject
            account.getValue("id").jsonPrimitive.content to account.getValue("names").jsonObject
        }
        return buildJsonObject {
            put("mode", "classification")
            put("item_ids", JsonArray(items.map(::JsonPrimitive)))
            putJsonArray("items") {
                items.forEach { id ->
                    require(id in names) { "Невідомий елемент класифікації $id у довіднику рахунків" }
                    addJsonObject {
                        put("id", id)
                        put("label", names.getValue(id))
                    }
                }
            }
            putJsonArray("categories") {
                categories.keys.forEach { id ->
                    addJsonObject {
                        put("id", id)
                        putJsonObject("label") { put(language, categories.text(id)) }
                    }
                }
            }
            putJsonObject("reference") { items.forEach { put(it, reference.text(it)) } }
            putJsonObject("scoring") { put("policy", "per_item"); put("points", 1) }
        }
    }
}
