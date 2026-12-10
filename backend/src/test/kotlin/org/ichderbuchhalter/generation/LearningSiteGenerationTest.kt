package org.ichderbuchhalter.generation

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class LearningSiteGenerationTest {
    @ParameterizedTest
    @CsvSource("uk, Синтетичний курс, Синтетичний розділ", "de, Synthetischer Kurs, Synthetischer Abschnitt")
    fun markdownContentsProducesAnOrderedLocalizedCourse(
        language: String, title: String, section: String,
    ) {
        val page = GeneratedSite.html("/courses/de/$language/contents/index.html")
        val links = GeneratedSite.links(page)
        val first = "/courses/de/$language/second/theory/"
        val last = "/courses/de/$language/first/theory/"

        assertThat(page.getString("html.@lang")).isEqualTo(language)
        assertThat(page.getString("**.find { it.name() == 'h1' }.text()")).isEqualTo(title)
        assertThat(page.getString("html.body.text()")).contains(section)
        assertThat(links).contains(first, last)
        assertThat(links.indexOf(first)).isLessThan(links.indexOf(last))
        assertThat(links).noneMatch { it.contains("/draft/") }
    }

    @Test
    fun sharedTheoryTemplateReceivesMarkdownWithoutAuthoringMetadataOrPracticeDefinitions() {
        val path = "/courses/de/uk/first/theory/index.html"
        val page = GeneratedSite.html(path)

        assertThat(page.getString("**.find { it.name() == 'h1' }.text()"))
            .isEqualTo("Тема <em>один</em>")
        assertThat(page.getList<String>("**.findAll { it.name() == 'strong' }.collect { it.text() }"))
            .contains("Важлива думка")
        assertThat(page.getList<String>("**.findAll { it.name() == 'td' }.collect { it.text() }"))
            .contains("Навчальний актив", "100.00")
        assertThat(page.getList<String>("**.findAll { it.name() == 'img' }.@src")).doesNotContain("x")
        assertThat(GeneratedSite.source(path))
            .doesNotContain("статус: перевірено", "тип: проведення", "еталон:")
        assertThat(GeneratedSite.links(page)).contains(
            "/courses/de/uk/contents/", "/courses/de/uk/first/practice/",
            "/courses/de/de/first/theory/",
        )
    }

    @Test
    fun practiceContainsPostingMountsAndTheWholeNumberedAccountDirectory() {
        val page = GeneratedSite.html("/courses/de/uk/first/practice/index.html")
        val models = page.getString("**.find { it.name() == 'script' && it.@id == 'practice-models' }.text()")
        val exercises = Json.parseToJsonElement(models).jsonArray
        val model = exercises.single().jsonObject
        val accounts = model.getValue("accounts").jsonObject.getValue("accounts").jsonArray
        val codes = accounts.map {
            it.jsonObject.getValue("codes").jsonObject.getValue("TEST-DE").jsonPrimitive.content
        }

        assertThat(page.getList<String>(
            "**.findAll { it.attributes().containsKey('data-posting-editor') }.collect { it.name() }",
        ))
            .containsExactly("div")
        assertThat(page.getString("html.body.text()")).contains("Переказ між навчальними рахунками")
        assertThat(model.getValue("plan_id").jsonPrimitive.content).isEqualTo("TEST-DE")
        assertThat(codes).containsExactlyInAnyOrder("1010", "2020", "3030")
        assertThat(page.getList<String>("**.findAll { it.name() == 'script' }.@src"))
            .contains("/js/trainer.js")
        assertThat(GeneratedSite.links(page)).contains("/courses/de/uk/first/theory/")
    }

    @Test
    fun productionArtifactsContainNeitherDraftsNorMarkdownSources() {
        assertThat(GeneratedSite.source("/courses/de/uk/contents/index.html"))
            .doesNotContain("UNRELEASED-DRAFT")
        listOf(
            "/courses/de/uk/draft/theory/index.html",
            "/courses/de/uk/draft/practice/index.html",
            "/content/de/lessons/first/theory.uk.md",
            "/content/de/lessons/first/practice.uk.md",
            "/courses/de/uk/first.uk.md",
        ).forEach { path -> assertThat(GeneratedSite.resource(path)).describedAs(path).isNull() }
    }
}
