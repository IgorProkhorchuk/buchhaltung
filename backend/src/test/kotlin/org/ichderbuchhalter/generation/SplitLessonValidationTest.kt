package org.ichderbuchhalter.generation

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.readText

class SplitLessonValidationTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun missingPracticeReportsTheRequiredCompanionFile() {
        val fixture = SplitLessonFixture(directory)
        val missing = fixture.file("practice", "uk")
        Files.delete(missing)

        assertThatThrownBy { fixture.generate() }.hasMessageContaining(missing.toString())
    }

    @Test
    fun invalidReferenceReportsThePracticeSourceAndLeavesThePreviousSiteIntact() {
        val fixture = SplitLessonFixture(directory)
        fixture.generate()
        assertThat(fixture.page("practice")).exists()
        val previous = fixture.page("practice").readText()
        listOf("de", "uk").forEach { language ->
            fixture.change("practice", language) { it.replaceFirst("600.00", "500.00") }
        }

        assertThatThrownBy { fixture.generate() }
            .hasMessageContaining("practice.")
            .hasMessageContaining("Вправа 1")
            .hasMessageContaining("Суми еталона не збігаються")
        assertThat(fixture.page("practice").readText()).isEqualTo(previous)
    }
}
