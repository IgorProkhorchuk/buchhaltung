package org.ichderbuchhalter.theory

import io.quarkus.qute.Engine
import io.quarkus.qute.RawString
import io.quarkus.test.junit.QuarkusTest
import io.quarkus.test.junit.TestProfile
import io.restassured.path.xml.XmlPath
import jakarta.inject.Inject
import org.assertj.core.api.Assertions.assertThat
import org.ichderbuchhalter.course.LanguageLink
import org.junit.jupiter.api.Test

@QuarkusTest
@TestProfile(TheoryContentProfile::class)
class TheoryTemplateTest {
    @Inject
    lateinit var engine: Engine

    @Test
    fun sharedTemplatePreservesStructuredTheoryContent() {
        val page = html(render())

        assertThat(page.getString("**.find { it.name() == 'h1' }.text()"))
            .isEqualTo("A fictional topic")
        assertThat(page.getList<String>("**.findAll { it.name() == 'h2' }.collect { it.text() }"))
            .contains("Worked example")
        assertThat(page.getList<String>("**.findAll { it.name() == 'strong' }.collect { it.text() }"))
            .contains("Debit")
        assertThat(page.getList<String>("**.findAll { it.name() == 'th' }.collect { it.text() }"))
            .containsExactly("Debit", "Credit")
        assertThat(page.getList<String>("**.findAll { it.name() == 'td' }.collect { it.text() }"))
            .containsExactly("Account A", "Account B")
    }

    @Test
    fun metadataIsEscapedInsteadOfBeingInterpretedAsMarkup() {
        val rendered = render(mapOf("title" to "<img src=x onerror=alert(1)>"))

        assertThat(rendered).contains("&lt;img")
        assertThat(html(rendered).getList<String>("**.findAll { it.name() == 'img' }.@src"))
            .doesNotContain("x")
    }

    @Test
    fun navigationKeepsTheTopicAndDoesNotOfferUnimplementedPractice() {
        val page = html(render())
        val links = page.getList<String>("**.findAll { it.name() == 'a' }.@href")

        assertThat(page.getString("html.@lang")).isEqualTo("uk")
        assertThat(links).contains(
            "/courses/de?lang=uk#DE-M-fixture",
            "/courses/de/lessons/fixture-topic/theory?lang=de",
            "/courses/de/lessons/fixture-topic/theory?lang=uk",
        )
        assertThat(links).noneMatch { it.contains("/practice") }
    }

    private fun render(overrides: Map<String, Any> = emptyMap()): String {
        val template = engine.getTemplate("theory")
        assertThat(template).describedAs("A shared theory template must be available").isNotNull()
        val page = mapOf(
            "track" to "de",
            "language" to "uk",
            "title" to "A fictional topic",
            "courseTitle" to "Fixture course",
            "moduleTitle" to "Fixture module",
            "estimatedMinutes" to 8,
            "contentsUrl" to "/courses/de?lang=uk#DE-M-fixture",
            "practiceUrl" to null,
            "preview" to false,
            "courseLanguages" to listOf(
                LanguageLink("de", "Deutsch", "/courses/de/lessons/fixture-topic/theory?lang=de", false),
                LanguageLink("uk", "Українська", "/courses/de/lessons/fixture-topic/theory?lang=uk", true),
            ),
            "theoryHtml" to RawString(
                "<h2>Worked example</h2><p>Choose <strong>Debit</strong>.</p>" +
                    "<table><thead><tr><th>Debit</th><th>Credit</th></tr></thead>" +
                    "<tbody><tr><td>Account A</td><td>Account B</td></tr></tbody></table>",
            ),
        ) + overrides
        return template.data("page", page).setLocale("uk").render()
    }

    private fun html(source: String): XmlPath = XmlPath(XmlPath.CompatibilityMode.HTML, source)
}
