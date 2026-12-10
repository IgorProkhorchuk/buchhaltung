package org.ichderbuchhalter.generation

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.nio.file.Path
import kotlin.io.path.readText

class ContentMetadataPublicationTest {
    @TempDir
    lateinit var directory: Path

    @ParameterizedTest
    @CsvSource(
        "lesson, draft", "exercise, draft",
        "lesson, in_review", "exercise, in_review",
        "lesson, deprecated", "exercise, deprecated",
    )
    fun unverifiedMetadataKeepsTheWholeLessonOutOfPublicationButAllowsPreview(target: String, status: String) {
        val fixture = MetadataLessonFixture(directory)
        fixture.lesson.generate()
        fixture.change(target) { it.replace("review_status: verified", "review_status: $status") }

        fixture.lesson.generate(preview = true)

        assertPreviewOnly(fixture)
    }

    @ParameterizedTest
    @CsvSource(
        "lesson, de, draft", "exercise, de, draft",
        "lesson, uk, in_review", "exercise, uk, in_review",
    )
    fun oneUnreviewedTranslationPreventsPublicationInEveryLanguage(target: String, language: String, status: String) {
        val fixture = MetadataLessonFixture(directory)
        fixture.change(target) { it.replace("$language: verified", "$language: $status") }

        fixture.lesson.generate(preview = true)

        assertPreviewOnly(fixture)
    }

    @Test
    fun editorialDraftsWithoutMetadataRemainVisibleOnlyInPreview() {
        val fixture = MetadataLessonFixture(directory)
        listOf("de", "uk").forEach { language ->
            listOf("lesson", "exercise").forEach { target -> fixture.change(target, language) { "" } }
            listOf("theory", "practice").forEach { kind ->
                fixture.lesson.change(kind, language) { it.replace("статус: перевірено", "статус: чернетка") }
            }
        }

        fixture.lesson.generate(preview = true)

        assertPreviewOnly(fixture)
    }

    private fun assertPreviewOnly(fixture: MetadataLessonFixture) {
        listOf("de", "uk").forEach { language ->
            listOf("theory", "practice").forEach { kind ->
                assertThat(fixture.lesson.page(kind, language)).doesNotExist()
                assertThat(fixture.lesson.page(kind, language, preview = true)).exists()
            }
            assertThat(fixture.lesson.output.resolve("courses/de/$language/contents/index.html").readText())
                .doesNotContain("/$language/first/")
        }
    }
}
