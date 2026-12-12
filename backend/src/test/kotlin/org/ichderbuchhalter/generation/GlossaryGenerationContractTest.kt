package org.ichderbuchhalter.generation

import kotlinx.serialization.json.*
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class GlossaryGenerationContractTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun theoryAndPracticeResolveTermLinksAndSupplyTheOriginalTermTranslationsAndWarning() {
        val fixture = GlossaryContentFixture(directory)

        fixture.lesson.generate()

        listOf("de", "uk").forEach { language ->
            listOf("theory", "practice").forEach { kind ->
                val html = fixture.lesson.html(kind, language)
                val href = html.getString("**.find { it.name() == 'a' && it.text() == 'TERM-$language' }.@href")
                val termId = html.getString("**.find { it.name() == 'a' && it.text() == 'TERM-$language' }.@'data-glossary-term'")
                assertThat(href).isEqualTo("#glossary-de-transit")
                assertThat(termId).isEqualTo("de-transit")
                val model = fixture.model(kind, language)
                assertThat(model.getValue("track_id").jsonPrimitive.content).isEqualTo("DE")
                val term = model.getValue("terms").jsonArray.single().jsonObject
                assertThat(term.getValue("id").jsonPrimitive.content).isEqualTo(termId)
                assertThat(term.getValue("original_language").jsonPrimitive.content).isEqualTo("de")
                assertThat(term.getValue("original_term").jsonPrimitive.content).isEqualTo("Geldtransit")
                assertThat(term.getValue("names").jsonObject.keys).containsExactlyInAnyOrder("de", "uk")
                val prefix = if (language == "de") "DE" else "UK"
                listOf("definitions" to "DEFINITION", "examples" to "EXAMPLE", "difference_explanation" to "DIFFERENCE")
                    .forEach { (key, suffix) ->
                        assertThat(term.getValue(key).jsonObject.getValue(language).jsonPrimitive.content)
                            .isEqualTo("$prefix-$suffix")
                    }
                assertThat(term.getValue("no_exact_equivalent").jsonPrimitive.boolean).isTrue()
            }
        }
    }

    @Test
    fun aTermWithAnExactEquivalentDoesNotRequireADifferenceExplanation() {
        val fixture = GlossaryContentFixture(directory)
        fixture.changeTerm { JsonObject(it - "difference_explanation" + ("no_exact_equivalent" to JsonPrimitive(false))) }

        fixture.lesson.generate()

        val term = fixture.model("theory", "uk").getValue("terms").jsonArray.single().jsonObject
        assertThat(term.getValue("no_exact_equivalent").jsonPrimitive.boolean).isFalse()
        assertThat(term).doesNotContainKey("difference_explanation")
    }

    @Test
    fun aDraftGlossaryIsAvailableInTheExplicitEditorialPreviewOfADraftLesson() {
        val fixture = GlossaryContentFixture(directory)
        fixture.changeGlossary { JsonObject(it + ("review_status" to JsonPrimitive("draft"))) }
        listOf("de", "uk").forEach { language ->
            listOf("theory", "practice").forEach { kind ->
                fixture.lesson.change(kind, language) { it.replace("статус: перевірено", "статус: чернетка") }
            }
        }

        fixture.lesson.generate(preview = true)

        assertThat(fixture.lesson.page("theory")).doesNotExist()
        assertThat(fixture.model("theory", "uk", preview = true).getValue("terms").jsonArray).hasSize(1)
        assertThat(fixture.model("practice", "de", preview = true).getValue("terms").jsonArray).hasSize(1)
    }

    @Test
    fun glossaryTextCannotCloseTheDataScriptOrInjectExecutableHtmlIntoThePage() {
        val fixture = GlossaryContentFixture(directory)
        val literal = "</script><img src=x onerror='window.glossaryInjected=true'>"
        fixture.changeTerm { term ->
            val definitions = JsonObject(term.getValue("definitions").jsonObject + ("uk" to JsonPrimitive(literal)))
            JsonObject(term + ("definitions" to definitions))
        }

        fixture.lesson.generate()

        listOf("theory", "practice").forEach { kind ->
            val term = fixture.model(kind, "uk").getValue("terms").jsonArray.single().jsonObject
            assertThat(term.getValue("definitions").jsonObject.getValue("uk").jsonPrimitive.content).isEqualTo(literal)
            assertThat(fixture.lesson.html(kind).getList<String>("**.findAll { it.name() == 'img' }.@src"))
                .doesNotContain("x")
        }
    }
}
