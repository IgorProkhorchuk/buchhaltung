package org.ichderbuchhalter.generation

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.nio.file.Path
import kotlin.io.path.readText

class PostingOptionsContractTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun existingAuthoringWithoutOptionsKeepsOneReferenceRejectsDuplicatesAndRequiresExactAmounts() {
        val fixture = PostingOptionsFixture(directory)
        fixture.lesson.generate()

        val specification = fixture.specification()
        assertThat(rows(specification)).containsExactly(
            listOf(listOf("synthetic-a", "debit", "600.00"), listOf("synthetic-b", "credit", "600.00")),
        )
        assertThat(specification.getValue("duplicate_policy").jsonPrimitive.content).isEqualTo("reject")
        val tolerance = specification["numeric_policy"]?.jsonObject?.get("tolerance")?.jsonPrimitive?.content
        assertThat(tolerance ?: "0.00").isEqualTo("0.00")
    }

    @Test
    fun primaryAndAlternativeReferencesReachTheTrainerInAuthorOrderWithCanonicalAccountIds() {
        val fixture = PostingOptionsFixture(directory)
        fixture.author(listOf(PostingOptionsFixture.alternative, PostingOptionsFixture.primary.replace("600.00", "800.00")))

        fixture.lesson.generate()

        assertThat(rows(fixture.specification())).containsExactly(
            listOf(listOf("synthetic-a", "debit", "600.00"), listOf("synthetic-b", "credit", "600.00")),
            listOf(listOf("synthetic-c", "debit", "700.00"), listOf("synthetic-b", "credit", "700.00")),
            listOf(listOf("synthetic-a", "debit", "800.00"), listOf("synthetic-b", "credit", "800.00")),
        )
        assertThat(fixture.specification("de")).isEqualTo(fixture.specification("uk"))
        val scoring = fixture.specification().getValue("scoring").jsonObject
        assertThat(scoring.getValue("policy").jsonPrimitive.content).isEqualTo("posting_components")
        assertThat(scoring.getValue("account_points").jsonPrimitive.content).isEqualTo("1")
        assertThat(scoring.getValue("amount_points").jsonPrimitive.content).isEqualTo("1")
    }

    @ParameterizedTest
    @ValueSource(strings = ["reject", "aggregate"])
    fun explicitDuplicatePolicyReachesTheTrainerWithoutChangingTheReference(policy: String) {
        val fixture = PostingOptionsFixture(directory)
        fixture.author(options = "дублікати: $policy")

        fixture.lesson.generate()

        assertThat(fixture.specification().getValue("duplicate_policy").jsonPrimitive.content).isEqualTo(policy)
        assertThat(rows(fixture.specification())).hasSize(1)
        assertThat(fixture.specification("de")).isEqualTo(fixture.specification("uk"))
    }

    @ParameterizedTest
    @ValueSource(strings = ["0.00", "0.01"])
    fun explicitToleranceReachesTheNumericPolicyAsAnExactDecimalString(tolerance: String) {
        val fixture = PostingOptionsFixture(directory)
        fixture.author(options = "допуск: \"$tolerance\"")
        fixture.change { it.replace("PRACTICE-ONLY-", "Amount tolerance $tolerance. PRACTICE-ONLY-") }

        fixture.lesson.generate()

        val policy = fixture.specification()["numeric_policy"]
        assertThat(policy).describedAs("Explicit authored tolerance must reach the existing trainer decoder").isNotNull()
        val amount = checkNotNull(policy).jsonObject.getValue("tolerance").jsonPrimitive
        assertThat(amount.isString).isTrue()
        assertThat(amount.content).isEqualTo(tolerance)
        assertThat(policy.jsonObject.getValue("rounding").jsonPrimitive.content).isEqualTo("half_up")
        assertThat(policy.jsonObject.getValue("scale").jsonPrimitive.content).isEqualTo("2")
        assertThat(policy.jsonObject.getValue("round_at").jsonPrimitive.content).isEqualTo("final")
        assertThat(fixture.specification("de")).isEqualTo(fixture.specification("uk"))
    }

    @Test
    fun changedOptionsAreArchivedInANewRevisionWhileTheOldScoringRulesRemainUnchanged() {
        val fixture = PostingOptionsFixture(directory)
        fixture.lesson.generate()
        val oldRevision = fixture.revisions.revision()
        val oldFile = fixture.revisions.archive(fixture.lesson.source, oldRevision).readText()
        fixture.author(listOf(PostingOptionsFixture.alternative), "дублікати: aggregate\nдопуск: \"0.01\"")
        fixture.change { it.replace("PRACTICE-ONLY-", "Amount tolerance 0.01. PRACTICE-ONLY-") }

        fixture.lesson.generate()

        val specification = fixture.specification()
        assertThat(specification.getValue("references").jsonArray).hasSize(2)
        assertThat(specification.getValue("duplicate_policy").jsonPrimitive.content).isEqualTo("aggregate")
        assertThat(specification.getValue("numeric_policy").jsonObject.getValue("tolerance").jsonPrimitive.content)
            .isEqualTo("0.01")
        val newRevision = fixture.revisions.revision()
        assertThat(newRevision).isNotEqualTo(oldRevision)
        listOf(fixture.lesson.source, fixture.lesson.output).forEach { root ->
            assertThat(fixture.revisions.archive(root, oldRevision).readText()).isEqualTo(oldFile)
            val archived = fixture.revisions.snapshot(root, newRevision).getValue("exercise").jsonObject
            assertThat(archived.getValue("specification")).isEqualTo(specification)
        }
    }

    private fun rows(specification: JsonObject): List<List<List<String>>> =
        specification.getValue("references").jsonArray.map { reference ->
            reference.jsonObject.getValue("rows").jsonArray.map { row ->
                listOf("account_id", "side", "amount").map { row.jsonObject.getValue(it).jsonPrimitive.content }
            }
        }
}
