package org.ichderbuchhalter.content

import kotlinx.serialization.json.*

/** Converts validated authoring data into the shared posting contract consumed by the trainer. */
internal class PostingSpecificationData(private val accounts: AccountCatalogue) {
    fun from(data: Map<String, Any?>): JsonObject = buildJsonObject {
        put("allowed_account_ids", JsonArray(accounts.accountIds.map(::JsonPrimitive)))
        put("duplicate_policy", "reject")
        putJsonArray("references") {
            addJsonObject {
                put("rows", referenceRows(mapping(data["еталон"])))
            }
        }
        putJsonObject("scoring") {
            put("policy", "posting_components")
            put("account_points", 1)
            put("amount_points", 1)
        }
    }

    private fun referenceRows(reference: Map<String, Any?>): JsonArray = buildJsonArray {
        listOf("дебет" to "debit", "кредит" to "credit").forEach { (key, side) ->
            reference.items(key).forEach { value ->
                val row = mapping(value)
                addJsonObject {
                    put("account_id", accounts.accountId(row.text("рахунок")))
                    put("side", side)
                    put("amount", row.text("сума"))
                }
            }
        }
    }
}
