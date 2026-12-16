package org.ichderbuchhalter.content

import kotlinx.serialization.json.*

/** Composes the Type 5 authoring contract from balances and the existing posting format. */
internal class FullCycleSpecificationData(private val accounts: AccountCatalogue, private val postings: PostingSpecificationData) {
    private val balances = FullCycleBalancesData(accounts)

    fun from(data: Map<String, Any?>, language: String): JsonObject {
        val opening = balances.balances(data, "opening")
        val operations = operations(data, language)
        val closing = balances.closing(data)
        val balance = balances.balances(data, "balance_reference")
        val followThrough = data.text("follow_through")
        require(followThrough == "ledger_from_submitted_postings") {
            "follow_through: потрібне ledger_from_submitted_postings"
        }
        val scoring = scoring(data)
        val mustClose = mustClose(data)
        FullCycleLedgerValidation(accounts).validate(opening, operations, closing, balance, mustClose)
        return buildJsonObject {
            put("opening", opening)
            put("operations", operations)
            put("closing_reference", closing)
            put("balance_reference", balance)
            put("follow_through", followThrough)
            put("scoring", scoring)
            if ("must_close_account_ids" in data) put("must_close_account_ids", JsonArray(mustClose.map(::JsonPrimitive)))
        }
    }

    private fun operations(data: Map<String, Any?>, language: String): JsonArray {
        val rows = data.items("operations")
        require(rows.isNotEmpty()) { "operations: потрібна щонайменше одна операція" }
        val ids = mutableSetOf<String>()
        return JsonArray(rows.mapIndexed { index, value ->
            try {
                val operation = mapping(value)
                val id = operation.text("id")
                require(ids.add(id)) { "Повторний id «$id»" }
                require(operation["posting"] is Map<*, *>) { "$id: posting потребує опису проведення" }
                val posting = try {
                    postings.from(mapping(operation["posting"]))
                } catch (error: Exception) {
                    throw IllegalArgumentException("$id: posting: ${error.message}", error)
                }
                buildJsonObject {
                    put("id", id)
                    putJsonObject("prompt") { put(language, operation.text("prompt")) }
                    put("posting", posting)
                }
            } catch (error: Exception) {
                throw IllegalArgumentException("operations[${index + 1}]: ${error.message}", error)
            }
        })
    }

    private fun scoring(data: Map<String, Any?>): JsonObject {
        val source = mapping(data["scoring"])
        require(source.text("policy") == "cycle_components") { "scoring: потрібне cycle_components" }
        return buildJsonObject {
            put("policy", "cycle_components")
            listOf("opening_balance_points", "turnover_points", "closing_balance_points", "final_balance_points").forEach { key ->
                require(source[key] == 1) { "scoring: $key має дорівнювати 1" }
                put(key, 1)
            }
        }
    }

    private fun mustClose(data: Map<String, Any?>): List<String> {
        if ("must_close_account_ids" !in data) return emptyList()
        val ids = data.items("must_close_account_ids").map {
            require(it is String && it.isNotBlank()) { "must_close_account_ids: потрібен ID рахунку" }
            accounts.requireId(it)
            it
        }
        require(ids.distinct().size == ids.size) { "must_close_account_ids: рахунки повторюються" }
        return ids
    }

    companion object {
        fun reference(data: Map<String, Any?>): List<Any?> = listOf(
            data["opening"], data["closing_reference"], data["balance_reference"], data["follow_through"], data["scoring"],
            data.getOrDefault("must_close_account_ids", emptyList<Any?>()),
            data.items("operations").map { mapping(it) - "prompt" },
        )
    }
}
