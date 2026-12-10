package org.ichderbuchhalter.generation

import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.nio.file.Path

class PostingOptionsValidationTest {
    @TempDir
    lateinit var directory: Path

    @ParameterizedTest
    @ValueSource(strings = [
        "unbalanced", "unknown-account", "empty-debit", "empty-credit", "duplicate-account",
        "zero-amount", "negative-amount", "malformed-amount", "numeric-amount", "different-row-count",
    ])
    fun invalidAlternativesAreRejectedBeforeChangingTheSiteOrArchive(defect: String) {
        val fixture = PostingOptionsFixture(directory)
        val reference = PostingOptionsFixture.alternative
        val invalid = when (defect) {
            "unbalanced" -> reference.replaceFirst("700.00", "699.99")
            "unknown-account" -> reference.replace("3030", "9090")
            "empty-debit" -> "дебет: []\nкредит:" + reference.substringAfter("кредит:")
            "empty-credit" -> reference.substringBefore("кредит:") + "кредит: []"
            "duplicate-account" -> reference.replace("сума: \"700.00\"", "сума: \"350.00\"")
                .replace("кредит:", "  - рахунок: \"3030\"\n    сума: \"350.00\"\nкредит:")
                .replaceAfterLast("сума:", " \"700.00\"")
            "zero-amount" -> reference.replace("700.00", "0.00")
            "negative-amount" -> reference.replace("700.00", "-700.00")
            "malformed-amount" -> reference.replace("700.00", "700,00")
            "numeric-amount" -> reference.replace("\"700.00\"", "700.00")
            else -> reference.replace("сума: \"700.00\"", "сума: \"350.00\"")
                .replace("кредит:", "  - рахунок: \"1010\"\n    сума: \"350.00\"\nкредит:")
                .replaceAfterLast("сума:", " \"700.00\"")
        }

        fixture.assertRejectedWithoutChangingPublication("альтернативні_еталони") {
            val primary = if (defect == "duplicate-account") """
                дебет:
                  - рахунок: "1010"
                    сума: "300.00"
                  - рахунок: "3030"
                    сума: "300.00"
                кредит:
                  - рахунок: "2020"
                    сума: "600.00"
            """.trimIndent() else PostingOptionsFixture.primary
            fixture.author(listOf(invalid), "дублікати: aggregate\nдопуск: \"0.01\"", primary)
        }
    }

    @ParameterizedTest
    @ValueSource(strings = ["{}", "null", "not-a-list", "[null]", "[not-a-posting]"])
    fun alternativesMustBeAListRatherThanAnIgnoredMalformedValue(value: String) {
        val fixture = PostingOptionsFixture(directory)

        fixture.assertRejectedWithoutChangingPublication("альтернативні_еталони") {
            fixture.author(options = "альтернативні_еталони: $value")
        }
    }

    @ParameterizedTest
    @ValueSource(strings = ["merge", "null", "true", "42"])
    fun invalidDuplicatePoliciesAreRejectedInsteadOfSilentlyUsingReject(value: String) {
        val fixture = PostingOptionsFixture(directory)

        fixture.assertRejectedWithoutChangingPublication("дублікати") {
            fixture.author(options = "дублікати: $value")
        }
    }

    @ParameterizedTest
    @ValueSource(strings = ["\"-0.01\"", "\"0.001\"", "\"0,01\"", "\"abc\"", "0.01", "null", "\"0.02\""])
    fun toleranceMustBeACanonicalStringAllowedByTheMoneyContract(value: String) {
        val fixture = PostingOptionsFixture(directory)

        fixture.assertRejectedWithoutChangingPublication("допуск") {
            fixture.author(options = "допуск: $value")
        }
    }
}
