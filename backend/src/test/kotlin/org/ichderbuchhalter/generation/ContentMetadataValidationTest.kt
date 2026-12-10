package org.ichderbuchhalter.generation

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import java.nio.file.Path
import kotlin.io.path.readText

class ContentMetadataValidationTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun verifiedMetadataAllowsTheoryAndPracticePublicationInBothLanguages() {
        val fixture = MetadataLessonFixture(directory)

        fixture.lesson.generate()

        listOf("de", "uk").forEach { language ->
            assertThat(fixture.lesson.page("theory", language)).exists()
            assertThat(fixture.lesson.page("practice", language)).exists()
        }
    }

    @ParameterizedTest
    @ValueSource(strings = ["lesson", "exercise"])
    fun missingMetadataReportsItsSourceInsteadOfPublishing(target: String) {
        val fixture = MetadataLessonFixture(directory)
        fixture.change(target) { "" }

        assertThatThrownBy { fixture.lesson.generate() }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining(fixture.path(target).toString())
            .hasMessageContaining("метадані")
        assertThat(fixture.lesson.page("practice")).doesNotExist()
    }

    @ParameterizedTest
    @CsvSource(
        "lesson, tax_year", "exercise, tax_year",
        "lesson, sources", "exercise, sources",
        "lesson, last_verified_date", "exercise, last_verified_date",
        "lesson, review_status", "exercise, review_status",
        "lesson, translation_review_status", "exercise, translation_review_status",
    )
    fun incompleteVerifiedMetadataReportsTheFieldAndPreservesThePreviousSite(target: String, field: String) {
        val fixture = MetadataLessonFixture(directory)
        fixture.lesson.generate()
        val previous = fixture.lesson.page("practice").readText()
        fixture.change(target) { block ->
            // Null deliberately keeps the YAML structure valid while removing the required value.
            when (field) {
                "sources" -> block.replace("sources:\n    - id: hgb-238\n      url: https://www.gesetze-im-internet.de/hgb/__238.html", "sources: []")
                "translation_review_status" -> block.substringBefore("  translation_review_status:")
                else -> block.replace(Regex("(?m)^(  $field:).*$"), "$1 null")
            }
        }

        assertThatThrownBy { fixture.lesson.generate() }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining(fixture.path(target).toString())
            .hasMessageContaining(field)
        assertThat(fixture.lesson.page("practice").readText()).isEqualTo(previous)
    }

    @ParameterizedTest
    @CsvSource(
        "lesson, tax_year, 2026.5", "exercise, tax_year, 2026.5",
        "lesson, effective_date, 2026-02-30", "exercise, effective_date, 2026-02-30",
        "lesson, last_verified_date, 01.12.2026", "exercise, last_verified_date, 01.12.2026",
        "lesson, last_verified_date, 2026-02-30", "exercise, last_verified_date, 2026-02-30",
    )
    fun invalidYearOrDateIsRejectedWithTheSourceAndField(target: String, field: String, value: String) {
        val fixture = MetadataLessonFixture(directory)
        fixture.change(target) { it.replace(Regex("(?m)^(  $field:).*$"), "$1 $value") }

        assertThatThrownBy { fixture.lesson.generate() }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining(fixture.path(target).toString())
            .hasMessageContaining(field)
    }

    @ParameterizedTest
    @ValueSource(strings = ["lesson", "exercise"])
    fun aNullEffectiveDateRequiresAnExplanationInEveryCourseLanguage(target: String) {
        val fixture = MetadataLessonFixture(directory)
        fixture.change(target) { it.replace("effective_date: 2026-01-01", "effective_date: null") }

        assertThatThrownBy { fixture.lesson.generate() }
            .hasMessageContaining(fixture.path(target).toString())
            .hasMessageContaining("effective_date_not_applicable_reason")
    }

    @ParameterizedTest
    @ValueSource(strings = ["lesson", "exercise"])
    fun aNullEffectiveDateWithLocalizedReasonsCanBePublished(target: String) {
        val fixture = MetadataLessonFixture(directory)
        fixture.change(target) { it.replace("effective_date: 2026-01-01", """
            effective_date: null
              effective_date_not_applicable_reason:
                de: Grundlagen ohne einzelnen Stichtag.
                uk: Основи без окремої дати чинності.
        """.trimIndent()) }

        fixture.lesson.generate()

        assertThat(fixture.lesson.page("theory")).exists()
        assertThat(fixture.lesson.page("practice")).exists()
    }

    @ParameterizedTest
    @CsvSource("lesson, absent", "exercise, absent", "lesson, blank", "exercise, blank")
    fun anEffectiveDateExplanationMustCoverEachRequiredLanguage(target: String, reason: String) {
        val fixture = MetadataLessonFixture(directory)
        fixture.change(target) {
            val de = if (reason == "blank") "\n    de: '   '" else ""
            it.replace("effective_date: 2026-01-01",
                "effective_date: null\n  effective_date_not_applicable_reason:\n    uk: Базовий урок.$de")
        }

        assertThatThrownBy { fixture.lesson.generate() }
            .hasMessageContaining(fixture.path(target).toString())
            .hasMessageContaining("effective_date_not_applicable_reason")
            .hasMessageContaining("de")
    }

    @ParameterizedTest
    @CsvSource("lesson, duplicate", "exercise, duplicate", "lesson, invalid-url", "exercise, invalid-url")
    fun sourcesRequireUniqueIdsAndAnAbsoluteWebUrl(target: String, defect: String) {
        val fixture = MetadataLessonFixture(directory)
        fixture.change(target) {
            if (defect == "duplicate") it.replace("  review_status:",
                "    - id: hgb-238\n      url: https://www.gesetze-im-internet.de/hgb/__239.html\n  review_status:")
            else it.replace("https://www.gesetze-im-internet.de/hgb/__238.html", "relative/source")
        }

        assertThatThrownBy { fixture.lesson.generate() }
            .hasMessageContaining(fixture.path(target).toString())
            .hasMessageContaining("sources")
    }
}
