package org.ichderbuchhalter.generation

import kotlinx.serialization.json.*
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.io.path.writeText

class FullCyclePublicationValidationTest {
    @TempDir
    lateinit var directory: Path

    @ParameterizedTest
    @CsvSource(
        "missing-opening, opening", "empty-opening, opening", "unbalanced-opening, opening",
        "duplicate-opening, synthetic-a", "unknown-account, unknown-account", "invalid-side, opening",
        "negative-amount, opening", "unquoted-amount, opening", "excess-precision, opening",
        "empty-operations, operations", "duplicate-operation, out", "blank-operation-id, id",
        "missing-posting, posting", "unbalanced-posting, out", "unknown-posting-account, 9090",
        "missing-closing-account, closing_reference", "duplicate-closing-account, synthetic-a",
        "wrong-turnover, closing_reference", "wrong-closing-side, closing_reference",
        "wrong-closing-amount, closing_reference", "mismatched-closing-account, closing_reference",
        "wrong-zero-side, closing_reference", "wrong-final-balance, balance_reference",
        "balanced-wrong-final, balance_reference",
        "missing-final-account, balance_reference", "duplicate-final-account, balance_reference",
        "unknown-follow-through, follow_through", "missing-follow-through, follow_through",
        "unknown-scoring, scoring", "unclosed-required-account, synthetic-b",
        "unknown-required-account, unknown-account",
    )
    fun invalidCycleReportsItsSourceAndLeavesThePreviousSiteAndArchivesUntouched(case: String, detail: String) {
        val fixture = FullCycleContentFixture(directory)
        fixture.lesson.generate()
        val publication = fixture.publication()
        val archive = fixture.revisions.archiveFiles(fixture.lesson.source)
        assertThat(archive).isNotEmpty()
        fixture.author(invalidSpecification(case))

        assertThatThrownBy { fixture.lesson.generate() }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("first/practice.").hasMessageContaining("Вправа 1")
            .hasMessageContaining(detail)

        assertThat(fixture.publication()).isEqualTo(publication)
        assertThat(fixture.revisions.archiveFiles(fixture.lesson.source)).isEqualTo(archive)
        assertThat(fixture.revisions.archiveFiles(fixture.lesson.output)).isEqualTo(archive)
    }

    @Test
    fun fullCycleCannotBePublishedWithAnUnreviewedAccountCatalogue() {
        val fixture = FullCycleContentFixture(directory)
        fixture.lesson.generate()
        val publication = fixture.publication()
        val archive = fixture.revisions.archiveFiles(fixture.lesson.source)
        fixture.author()
        val accounts = fixture.lesson.source.resolve("de/accounts.json")
        accounts.writeText(accounts.readText().replace("\"review_status\": \"verified\"", "\"review_status\": \"draft\""))

        assertThatThrownBy { fixture.lesson.generate() }
            .isInstanceOf(IllegalArgumentException::class.java).hasMessageContaining("accounts.json")

        assertThat(fixture.publication()).isEqualTo(publication)
        assertThat(fixture.revisions.archiveFiles(fixture.lesson.source)).isEqualTo(archive)
        assertThat(fixture.revisions.archiveFiles(fixture.lesson.output)).isEqualTo(archive)
    }

    private fun invalidSpecification(case: String): JsonObject {
        val source = FullCycleContentFixture.sourceSpecification
        return when (case) {
            "missing-opening" -> JsonObject(source - "opening")
            "empty-opening" -> field("opening", JsonArray(emptyList()))
            "unbalanced-opening" -> first("opening", "amount", JsonPrimitive("999.00"))
            "duplicate-opening" -> duplicate("opening")
            "unknown-account" -> first("opening", "account_id", JsonPrimitive("unknown-account"))
            "invalid-side" -> first("opening", "side", JsonPrimitive("left"))
            "negative-amount" -> first("opening", "amount", JsonPrimitive("-1000.00"))
            "unquoted-amount" -> first("opening", "amount", JsonPrimitive(1000))
            "excess-precision" -> first("opening", "amount", JsonPrimitive("1000.001"))
            "empty-operations" -> field("operations", JsonArray(emptyList()))
            "duplicate-operation" -> duplicate("operations")
            "blank-operation-id" -> first("operations", "id", JsonPrimitive(""))
            "missing-posting" -> {
                val operations = source.getValue("operations").jsonArray.toMutableList()
                operations[0] = JsonObject(operations[0].jsonObject - "posting")
                field("operations", JsonArray(operations))
            }
            "unbalanced-posting", "unknown-posting-account" -> {
                val operation = FullCycleContentFixture.operation("out", "2020", "1010", "200.00").toString()
                val invalid = if (case == "unbalanced-posting") operation.replaceFirst("200.00", "199.00")
                    else operation.replace("2020", "9090")
                field("operations", JsonArray(listOf(Json.parseToJsonElement(invalid), source.getValue("operations").jsonArray[1])))
            }
            "missing-closing-account" -> field("closing_reference", JsonArray(source.getValue("closing_reference").jsonArray.dropLast(1)))
            "duplicate-closing-account" -> duplicate("closing_reference")
            "wrong-turnover" -> first("closing_reference", "debit_turnover", JsonPrimitive("1100.00"))
            "wrong-closing-side" -> closingBalance("side", "credit")
            "wrong-closing-amount" -> closingBalance("amount", "800.00")
            "mismatched-closing-account" -> closingBalance("account_id", "synthetic-b")
            "wrong-zero-side" -> {
                val closed = FullCycleContentFixture.closedCycle()
                val rows = closed.getValue("closing_reference").jsonArray.toMutableList()
                val row = rows[1].jsonObject
                rows[1] = JsonObject(row + ("balance" to JsonObject(row.getValue("balance").jsonObject + ("side" to JsonPrimitive("credit")))))
                JsonObject(closed + ("closing_reference" to JsonArray(rows)))
            }
            "wrong-final-balance" -> first("balance_reference", "amount", JsonPrimitive("800.00"))
            "balanced-wrong-final" -> field("balance_reference", JsonArray(listOf(
                FullCycleContentFixture.line("synthetic-a", "debit", "100.00"),
                FullCycleContentFixture.line("synthetic-b", "debit", "900.00"),
                FullCycleContentFixture.line("synthetic-c", "credit", "1000.00"),
            )))
            "missing-final-account" -> field("balance_reference", JsonArray(source.getValue("balance_reference").jsonArray.dropLast(1)))
            "duplicate-final-account" -> duplicate("balance_reference")
            "unknown-follow-through" -> field("follow_through", JsonPrimitive("automatic"))
            "missing-follow-through" -> JsonObject(source - "follow_through")
            "unknown-scoring" -> field("scoring", JsonObject(source.getValue("scoring").jsonObject + ("policy" to JsonPrimitive("sum_children"))))
            "unclosed-required-account" -> field("must_close_account_ids", JsonArray(listOf(JsonPrimitive("synthetic-b"))))
            "unknown-required-account" -> field("must_close_account_ids", JsonArray(listOf(JsonPrimitive("unknown-account"))))
            else -> error("Unknown test defect: $case")
        }
    }

    private fun field(key: String, value: JsonElement) = FullCycleContentFixture.withField(key, value)

    private fun first(field: String, key: String, value: JsonElement): JsonObject {
        val rows = FullCycleContentFixture.sourceSpecification.getValue(field).jsonArray.toMutableList()
        rows[0] = JsonObject(rows[0].jsonObject + (key to value))
        return field(field, JsonArray(rows))
    }

    private fun duplicate(field: String): JsonObject {
        val rows = FullCycleContentFixture.sourceSpecification.getValue(field).jsonArray
        return field(field, JsonArray(rows + rows[0]))
    }

    private fun closingBalance(key: String, value: String): JsonObject {
        val balance = FullCycleContentFixture.sourceSpecification.getValue("closing_reference").jsonArray[0]
            .jsonObject.getValue("balance").jsonObject
        return first("closing_reference", "balance", JsonObject(balance + (key to JsonPrimitive(value))))
    }
}
