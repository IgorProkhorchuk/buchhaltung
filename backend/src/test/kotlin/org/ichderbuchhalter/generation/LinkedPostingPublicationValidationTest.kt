package org.ichderbuchhalter.generation

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.nio.file.Path
import kotlin.io.path.readText

class LinkedPostingPublicationValidationTest {
    @TempDir
    lateinit var directory: Path

    @ParameterizedTest
    @CsvSource(
        "unknown-chronology, chronology", "missing-chronology, chronology",
        "unknown-follow-through, follow_through", "missing-follow-through, follow_through",
        "no-steps, steps", "one-step, steps", "duplicate-id, cash-out", "empty-id, id",
        "missing-posting, posting", "unknown-account, 9090", "unbalanced, bank-in",
        "invalid-duplicate-policy, дублікати", "invalid-tolerance, допуск",
    )
    fun invalidLinkedContentReportsItsSourceWithoutChangingThePublishedSiteOrArchive(case: String, detail: String) {
        val fixture = LinkedPostingContentFixture(directory)
        // Establish a real, currently supported publication before attempting the new content.
        fixture.lesson.generate()
        val previous = publication(fixture)
        val archive = fixture.revisions.archiveFiles(fixture.lesson.source)
        assertThat(archive).isNotEmpty()
        fixture.author()
        mutate(fixture, case)

        assertThatThrownBy { fixture.lesson.generate() }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("first/practice.").hasMessageContaining("Вправа 1")
            .hasMessageContaining(detail)

        assertThat(publication(fixture)).isEqualTo(previous)
        assertThat(fixture.revisions.archiveFiles(fixture.lesson.source)).isEqualTo(archive)
        assertThat(fixture.revisions.archiveFiles(fixture.lesson.output)).isEqualTo(archive)
    }

    @Test
    fun translationsCannotPublishDifferentChronologyRules() {
        assertTranslationRejected("chronology") { it.replace("chronology: fixed", "chronology: unordered") }
    }

    @Test
    fun translationsCannotPublishDifferentStepIdentities() {
        assertTranslationRejected("bank-in") { it.replace("id: bank-in", "id: other-document") }
    }

    @Test
    fun translationsCannotPublishDifferentNestedAmountsEvenWhenBothStepsRemainBalanced() {
        assertTranslationRejected("2000.00") { it.replace("2000.00", "1900.00") }
    }

    private fun assertTranslationRejected(detail: String, change: (String) -> String) {
        val fixture = LinkedPostingContentFixture(directory)
        fixture.lesson.generate()
        val previous = publication(fixture)
        val archive = fixture.revisions.archiveFiles(fixture.lesson.source)
        fixture.author()
        fixture.lesson.change("practice", "uk", change)

        assertThatThrownBy { fixture.lesson.generate() }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("first").hasMessageContaining("переклад")
            .describedAs("Translation mismatch must identify the differing contract data: $detail")

        assertThat(publication(fixture)).isEqualTo(previous)
        assertThat(fixture.revisions.archiveFiles(fixture.lesson.source)).isEqualTo(archive)
        assertThat(fixture.revisions.archiveFiles(fixture.lesson.output)).isEqualTo(archive)
    }

    private fun publication(fixture: LinkedPostingContentFixture): Map<String, String> =
        listOf("de", "uk").flatMap { language ->
            listOf("theory", "practice").map { kind -> "$language/$kind" to fixture.lesson.page(kind, language).readText() }
        }.toMap()

    private fun mutate(fixture: LinkedPostingContentFixture, case: String) {
        when (case) {
            "no-steps" -> fixture.author(steps = "[]")
            "one-step" -> fixture.author(steps = LinkedPostingContentFixture.firstStep)
            "unknown-account" -> fixture.change { it.replace("\"1010\"", "\"9090\"") }
            "unbalanced" -> fixture.author(steps = LinkedPostingContentFixture.firstStep + "\n" +
                LinkedPostingContentFixture.secondStep.replaceFirst("2000.00", "1900.00"))
            "invalid-duplicate-policy", "invalid-tolerance" -> {
                val option = if (case == "invalid-tolerance") "допуск: \"0.02\"" else "дублікати: silently-ignore"
                fixture.author(steps = LinkedPostingContentFixture.firstStep + "\n    $option\n" +
                    LinkedPostingContentFixture.secondStep)
            }
            else -> fixture.change { source ->
                when (case) {
                    "unknown-chronology" -> source.replace("chronology: fixed", "chronology: random")
                    "missing-chronology" -> source.replace("chronology: fixed\n", "")
                    "unknown-follow-through" -> source.replace("follow_through: none", "follow_through: automatic")
                    "missing-follow-through" -> source.replace("follow_through: none\n", "")
                    "duplicate-id" -> source.replace("id: bank-in", "id: cash-out")
                    "empty-id" -> source.replace("id: bank-in", "id: \"\"")
                    "missing-posting" -> source.replaceFirst("posting:", "omitted-posting:")
                    else -> error("Unknown test mutation: $case")
                }
            }
        }
    }
}
