package org.ichderbuchhalter.generation

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.io.path.writeText

class CalculationPublicationValidationTest {
    @TempDir
    lateinit var directory: Path

    @ParameterizedTest
    @CsvSource(
        "missing-fields, fields", "empty-fields, fields", "duplicate-field, discount", "blank-id, id",
        "blank-label, label", "unknown-kind, input_kind", "missing-formula, formula", "missing-reference, reference",
        "numeric-reference, reference", "money-precision, reference", "reference-mismatch, discount",
        "tolerance-hides-reference-error, discount", "decimal-without-scale, scale", "negative-scale, scale",
        "fractional-scale, scale", "decimal-precision, reference", "numeric-parameter, base", "invalid-parameter, base",
        "unknown-parameter, absent", "unknown-answer, absent", "self-reference, discount", "forward-reference, payable",
        "cycle, payable", "ambiguous-node, formula", "numeric-constant, constant", "invalid-constant, constant",
        "foreign-step, formula", "script, eval", "extra-expression-property, formula", "wrong-arity, args",
        "missing-rounding, rounding", "wrong-rounding, rounding", "missing-division-scale, scale",
        "zero-division-scale, scale", "divide-by-zero, divide", "missing-follow-through, follow_through",
        "unknown-follow-through, follow_through", "unknown-scoring, scoring", "weighted-scoring, points",
        "invalid-tolerance, tolerance", "numeric-tolerance, tolerance", "unknown-policy-rounding, rounding",
        "unknown-round-at, round_at", "unbalanced-posting, posting", "unknown-posting-account, 9090",
    )
    fun invalidCalculationReportsItsSourceAndPreservesThePublishedSiteAndArchives(case: String, detail: String) {
        val fixture = CalculationContentFixture(directory)
        fixture.lesson.generate()
        val published = fixture.publication()
        val archived = fixture.revisions.archiveFiles(fixture.lesson.source)
        assertThat(archived).isNotEmpty()
        fixture.author(InvalidCalculationExamples.source(case))

        assertThatThrownBy { fixture.lesson.generate() }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("first/practice.").hasMessageContaining("Вправа 1").hasMessageContaining(detail)

        assertThat(fixture.publication()).isEqualTo(published)
        assertThat(fixture.revisions.archiveFiles(fixture.lesson.source)).isEqualTo(archived)
        assertThat(fixture.revisions.archiveFiles(fixture.lesson.output)).isEqualTo(archived)
    }

    @ParameterizedTest
    @CsvSource("draft, accounts.json", "missing, accounts.json")
    fun optionalPostingCannotPublishWithoutAReviewedAccountCatalogue(state: String, detail: String) {
        val fixture = CalculationContentFixture(directory)
        fixture.lesson.generate()
        val published = fixture.publication()
        val archived = fixture.revisions.archiveFiles(fixture.lesson.source)
        fixture.author(CalculationContentFixture.with("posting", CalculationContentFixture.posting))
        val accounts = fixture.lesson.source.resolve("de/accounts.json")
        if (state == "missing") java.nio.file.Files.delete(accounts)
        else accounts.writeText(accounts.readText().replace("\"review_status\": \"verified\"", "\"review_status\": \"draft\""))

        assertThatThrownBy { fixture.lesson.generate() }
            .isInstanceOf(IllegalArgumentException::class.java).hasMessageContaining(detail)

        assertThat(fixture.publication()).isEqualTo(published)
        assertThat(fixture.revisions.archiveFiles(fixture.lesson.source)).isEqualTo(archived)
        assertThat(fixture.revisions.archiveFiles(fixture.lesson.output)).isEqualTo(archived)
    }
}
