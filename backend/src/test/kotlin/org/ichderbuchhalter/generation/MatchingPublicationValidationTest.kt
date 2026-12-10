package org.ichderbuchhalter.generation

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.nio.file.Path
import kotlin.io.path.readText

class MatchingPublicationValidationTest {
    @TempDir
    lateinit var directory: Path

    @ParameterizedTest
    @ValueSource(strings = ["missing-policy", "invalid-policy", "missing-pair", "unknown-right", "forbidden-reuse"])
    fun invalidMatchingReportsItsSourceAndLeavesThePreviousSiteIntact(mutation: String) {
        val fixture = MatchingContentFixture(directory)
        fixture.author()
        fixture.lesson.generate()
        val page = fixture.lesson.page("practice")
        val previous = page.readText()
        fixture.change { source ->
            when (mutation) {
                "missing-policy" -> source.replace("повторювати_праві: ні\n", "")
                "invalid-policy" -> source.replace("повторювати_праві: ні", "повторювати_праві: інколи")
                "missing-pair" -> source.replace("  b: y\n", "")
                "unknown-right" -> source.replace("  b: y", "  b: unknown")
                else -> source.replace("  b: y", "  b: x")
            }
        }

        assertThatThrownBy { fixture.lesson.generate() }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("first/practice.").hasMessageContaining("Вправа 1")
        assertThat(page.readText()).isEqualTo(previous)
    }
}
