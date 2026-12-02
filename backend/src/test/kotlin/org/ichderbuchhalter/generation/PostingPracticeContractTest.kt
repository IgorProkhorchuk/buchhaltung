package org.ichderbuchhalter.generation

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class PostingPracticeContractTest {
    @Test
    fun generatedPracticeIncludesTheCanonicalReferenceAndScoringRulesForLocalChecking() {
        val specification = model("uk").getValue("exercise").jsonObject["specification"]
        assertThat(specification).describedAs("Browser posting specification").isNotNull()
        val data = checkNotNull(specification).jsonObject
        val rows = data.getValue("references").jsonArray.single().jsonObject.getValue("rows").jsonArray

        assertThat(rows.map { row -> row.jsonObject.let {
            listOf(it.getValue("account_id").jsonPrimitive.content,
                it.getValue("side").jsonPrimitive.content, it.getValue("amount").jsonPrimitive.content)
        } }).containsExactly(
            listOf("synthetic-a", "debit", "600.00"), listOf("synthetic-b", "credit", "600.00"),
        )
        assertThat(data.getValue("allowed_account_ids").jsonArray.map { it.jsonPrimitive.content })
            .contains("synthetic-a", "synthetic-b")
        assertThat(data.getValue("duplicate_policy").jsonPrimitive.content).isEqualTo("reject")
        val scoring = data.getValue("scoring").jsonObject
        assertThat(scoring.getValue("policy").jsonPrimitive.content).isEqualTo("posting_components")
        assertThat(scoring.getValue("account_points").jsonPrimitive.content).isEqualTo("1")
        assertThat(scoring.getValue("amount_points").jsonPrimitive.content).isEqualTo("1")
    }

    @Test
    fun translatedPracticeKeepsTheSameReferenceAndRevision() {
        val ukrainian = model("uk").getValue("exercise").jsonObject
        val german = model("de").getValue("exercise").jsonObject
        assertThat(ukrainian["specification"]).describedAs("Shared scoring data").isNotNull()

        assertThat(german.getValue("specification")).isEqualTo(ukrainian.getValue("specification"))
        assertThat(german.getValue("id")).isEqualTo(ukrainian.getValue("id"))
        assertThat(german.getValue("revision")).isEqualTo(ukrainian.getValue("revision"))
    }

    private fun model(language: String): JsonObject {
        val page = GeneratedSite.html("/courses/de/$language/first/practice/index.html")
        val payload = page.getString("**.find { it.name() == 'script' && it.@id == 'practice-models' }.text()")
        return Json.parseToJsonElement(payload).jsonArray.single().jsonObject
    }
}
