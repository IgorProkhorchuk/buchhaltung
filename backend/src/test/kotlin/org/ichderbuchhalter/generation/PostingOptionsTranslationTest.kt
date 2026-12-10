package org.ichderbuchhalter.generation

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.nio.file.Path
import kotlin.io.path.readText

class PostingOptionsTranslationTest {
    @TempDir
    lateinit var directory: Path

    @ParameterizedTest
    @ValueSource(strings = ["alternative", "duplicate-policy", "tolerance", "missing-alternative"])
    fun translationsCannotPublishDifferentReferencesOrCheckingRules(field: String) {
        val fixture = PostingOptionsFixture(directory)
        fixture.lesson.generate()
        val pages = listOf("de", "uk").associateWith { fixture.lesson.page("practice", it).readText() }
        val archive = fixture.revisions.archiveFiles(fixture.lesson.source)
        fixture.author(listOf(PostingOptionsFixture.alternative), "дублікати: aggregate\nдопуск: \"0.01\"")
        fixture.lesson.change("practice", "uk") { source ->
            when (field) {
                "alternative" -> source.replace("700.00", "800.00")
                "duplicate-policy" -> source.replace("дублікати: aggregate", "дублікати: reject")
                "tolerance" -> source.replace("допуск: \"0.01\"", "допуск: \"0.00\"")
                else -> source.substringBefore("альтернативні_еталони:") + "дублікати: aggregate\nдопуск: \"0.01\"\n```\n"
            }
        }

        assertThatThrownBy { fixture.lesson.generate() }
            .isInstanceOf(IllegalArgumentException::class.java).hasMessageContaining("first")

        pages.forEach { (language, previous) -> assertThat(fixture.lesson.page("practice", language).readText()).isEqualTo(previous) }
        assertThat(fixture.revisions.archiveFiles(fixture.lesson.source)).isEqualTo(archive)
        assertThat(fixture.revisions.archiveFiles(fixture.lesson.output)).isEqualTo(archive)
    }
}
