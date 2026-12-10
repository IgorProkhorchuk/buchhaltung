package org.ichderbuchhalter.generation

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.nio.file.Path
import kotlin.io.path.readText

class BalanceChangePublicationValidationTest {
    @TempDir
    lateinit var directory: Path

    @ParameterizedTest
    @CsvSource("unknown, -700.00", "decrease_both, abc", "decrease_both, -700.001")
    fun invalidReferenceReportsThePracticeSourceAndLeavesThePreviousSiteIntact(type: String, delta: String) {
        val fixture = BalanceChangeContentFixture(directory)
        fixture.author()
        fixture.lesson.generate()
        val page = fixture.lesson.page("practice")
        val previous = page.readText()
        fixture.author(type, delta)

        assertThatThrownBy { fixture.lesson.generate() }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("first/practice.")
            .hasMessageContaining("Вправа 1")
        assertThat(page.readText()).isEqualTo(previous)
    }
}
