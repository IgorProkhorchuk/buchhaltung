package org.ichderbuchhalter.content

import kotlinx.serialization.json.*

internal object TrainingDocumentData {
    fun from(data: Map<String, Any?>, language: String): JsonObject {
        require(data.keys == setOf("id", "template", "notice", "fields")) {
            "document: потрібні лише id, template, notice та fields"
        }
        val template = data.text("template")
        require(template in setOf("bank_statement", "invoice", "cash_receipt", "cash_payment")) {
            "document.template: невідомий шаблон «$template»"
        }
        require(data.text("notice") == notices[language]) { "notice: потрібне стандартне позначення навчального документа" }
        val ids = mutableSetOf<String>()
        val fields = data.items("fields")
        require(fields.isNotEmpty()) { "fields: потрібен щонайменше один реквізит" }
        return buildJsonObject {
            put("id", data.text("id"))
            put("template", template)
            putJsonObject("notice") { put(language, data.text("notice")) }
            put("fields", JsonArray(fields.map { value ->
                val field = mapping(value)
                val id = field.text("id")
                require(ids.add(id)) { "fields: повторний id «$id»" }
                buildJsonObject {
                    put("id", id)
                    putJsonObject("label") { put(language, field.text("label")) }
                    putJsonObject("value") { put(language, field.text("value")) }
                }
            }))
        }
    }

    private val notices = mapOf(
        "de" to "Musterbeleg – nicht für die reale Buchführung",
        "uk" to "Навчальний документ — не для реального обліку",
        "en" to "Training document — not for real accounting",
    )
}
