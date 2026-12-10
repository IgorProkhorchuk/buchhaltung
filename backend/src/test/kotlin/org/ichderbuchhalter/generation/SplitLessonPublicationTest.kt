package org.ichderbuchhalter.generation

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.nio.file.Path
import kotlin.io.path.readText

class SplitLessonPublicationTest {
    @TempDir
    lateinit var directory: Path

    @ParameterizedTest
    @CsvSource("theory, uk", "theory, de", "practice, uk", "practice, de")
    fun anUnreviewedPartKeepsBothPagesOutOfPublicationInEveryLanguage(kind: String, language: String) {
        val fixture = SplitLessonFixture(directory)
        fixture.generate()
        assertThat(fixture.page("practice")).exists()
        fixture.change(kind, language) { it.replace("статус: перевірено", "статус: чернетка") }

        fixture.generate(preview = true)

        listOf("uk", "de").forEach { translation ->
            listOf("theory", "practice").forEach { page ->
                assertThat(fixture.page(page, translation)).doesNotExist()
                assertThat(fixture.page(page, translation, preview = true)).exists()
            }
            assertThat(fixture.output.resolve("courses/de/$translation/contents/index.html").readText())
                .doesNotContain("/$translation/first/")
        }
    }
}
