package org.ichderbuchhalter.generation

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.io.path.writeText

class DocumentPublicationValidationTest {
    @TempDir
    lateinit var directory: Path

    @ParameterizedTest
    @CsvSource(
        "missing-document, document", "blank-document-id, id", "unknown-template, template",
        "missing-notice, notice", "blank-notice, notice", "non-educational-notice, notice", "raw-document-html, document",
        "missing-fields, fields", "empty-fields, fields", "duplicate-field, date", "blank-field-id, id",
        "missing-field-label, label", "blank-field-label, label", "missing-field-value, value",
        "blank-field-value, value", "numeric-field-value, value", "missing-questions, questions",
        "empty-questions, questions", "duplicate-question, method", "blank-question-id, id",
        "missing-question-label, label", "blank-question-label, label", "empty-options, options",
        "duplicate-option, bank", "blank-option-id, id", "missing-option-label, label", "blank-option-label, label",
        "missing-reference, reference", "empty-reference, reference", "unknown-reference, absent-option", "duplicate-reference, reference",
        "missing-field-links, document_field_ids", "empty-field-links, document_field_ids",
        "unknown-field-link, absent-field", "duplicate-field-link, document_field_ids",
        "missing-posting, posting", "unbalanced-posting, posting", "unknown-posting-account, 9090",
        "negative-posting-amount, posting", "unknown-scoring, scoring", "weighted-questions, question_points",
    )
    fun invalidDocumentReportsItsSourceAndLeavesThePreviousPublicationAndArchivesUntouched(case: String, detail: String) {
        val fixture = DocumentContentFixture(directory)
        fixture.lesson.generate()
        val publication = fixture.publication()
        val archive = fixture.revisions.archiveFiles(fixture.lesson.source)
        assertThat(archive).isNotEmpty()
        fixture.author { InvalidDocumentExamples.source(it, case) }

        assertThatThrownBy { fixture.lesson.generate() }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("first/practice.").hasMessageContaining("Вправа 1").hasMessageContaining(detail)

        assertThat(fixture.publication()).isEqualTo(publication)
        assertThat(fixture.revisions.archiveFiles(fixture.lesson.source)).isEqualTo(archive)
        assertThat(fixture.revisions.archiveFiles(fixture.lesson.output)).isEqualTo(archive)
    }

    @ParameterizedTest
    @ValueSource(strings = ["missing", "draft"])
    fun documentPostingCannotBePublishedWithoutAReviewedAccountCatalogue(state: String) {
        val fixture = DocumentContentFixture(directory)
        fixture.lesson.generate()
        val publication = fixture.publication()
        val archive = fixture.revisions.archiveFiles(fixture.lesson.source)
        fixture.author()
        val accounts = fixture.lesson.source.resolve("de/accounts.json")
        if (state == "missing") Files.delete(accounts)
        else accounts.writeText(accounts.readText().replace("\"review_status\": \"verified\"", "\"review_status\": \"draft\""))

        assertThatThrownBy { fixture.lesson.generate() }
            .isInstanceOf(IllegalArgumentException::class.java).hasMessageContaining("accounts.json")

        assertThat(fixture.publication()).isEqualTo(publication)
        assertThat(fixture.revisions.archiveFiles(fixture.lesson.source)).isEqualTo(archive)
        assertThat(fixture.revisions.archiveFiles(fixture.lesson.output)).isEqualTo(archive)
    }
}
