package org.ichderbuchhalter.content

import kotlinx.serialization.json.*

internal object ChoiceSpecificationData {
    fun reference(data: Map<String, Any?>): List<Boolean> = data.items("варіанти").map {
        val option = mapping(it)
        option.text("текст")
        when (option["правильно"]) {
            true, "так" -> true
            false, "ні" -> false
            else -> error("Позначте «правильно» як так або ні")
        }
    }

    fun from(data: Map<String, Any?>, language: String): JsonObject {
        val reference = reference(data)
        require(reference.isNotEmpty()) { "Тест не має варіантів" }
        require(reference.any { it }) { "Не позначено правильну відповідь" }
        return buildJsonObject {
            put("mode", "choice")
            put("selection", if (reference.count { it } == 1) "single" else "multiple")
            putJsonArray("options") {
                data.items("варіанти").forEachIndexed { index, value ->
                    addJsonObject {
                        put("id", optionId(index))
                        putJsonObject("label") { put(language, mapping(value).text("текст")) }
                    }
                }
            }
            put("reference", JsonArray(reference.indices.filter { reference[it] }.map { JsonPrimitive(optionId(it)) }))
            putJsonObject("scoring") { put("policy", "exact_set"); put("points", 1) }
        }
    }

    private fun optionId(index: Int): String = "option-${index + 1}"
}
