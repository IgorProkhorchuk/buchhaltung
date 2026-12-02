package org.ichderbuchhalter.generation

import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.nio.file.Path
import kotlin.io.path.readText

class SplitLessonGenerationTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun separateSourcesProduceTheSameLessonUrlsWithTheoryMetadataAndPracticeModels() {
        val fixture = SplitLessonFixture(directory)
        fixture.generate()

        listOf("de", "uk").forEach { language ->
            val theory = fixture.html("theory", language)
            val practice = fixture.html("practice", language)
            assertThat(theory.getString("**.find { it.name() == 'h1' }.text()"))
                .isEqualTo("Split lesson $language")
            assertThat(practice.getString("**.find { it.name() == 'h1' }.text()"))
                .isEqualTo("Split lesson $language")
            assertThat(fixture.page("theory", language).readText())
                .contains("THEORY-ONLY-$language", "/courses/de/$language/first/practice/")
                .doesNotContain("PRACTICE-ONLY", "еталон:")
            assertThat(fixture.page("practice", language).readText())
                .contains("PRACTICE-ONLY-$language", "/courses/de/$language/first/theory/")
                .doesNotContain("THEORY-ONLY")
            val model = fixture.model(language)
            assertThat(model.getValue("lesson_id").jsonPrimitive.content).isEqualTo("first")
            val exercise = model.getValue("exercise").jsonObject
            assertThat(exercise.getValue("id").jsonPrimitive.content).isEqualTo("first-ex1")
            assertThat(exercise.getValue("specification").jsonObject).containsKey("references")
        }
        assertThat(revision(fixture, "de")).isEqualTo(revision(fixture, "uk"))
    }

    @ParameterizedTest
    @ValueSource(strings = ["theory", "practice"])
    fun changingEitherSourceUpdatesTheSharedRevisionAcrossLanguages(kind: String) {
        val fixture = SplitLessonFixture(directory)
        fixture.generate()
        val previous = revision(fixture, "uk")
        fixture.change(kind, "uk") { it.replace("ONLY-uk", "ONLY-uk-revised") }

        fixture.generate()

        assertThat(revision(fixture, "uk")).isNotEqualTo(previous)
        assertThat(revision(fixture, "de")).isEqualTo(revision(fixture, "uk"))
    }

    private fun revision(fixture: SplitLessonFixture, language: String): String =
        fixture.model(language).getValue("exercise").jsonObject.getValue("revision").jsonPrimitive.content
}
